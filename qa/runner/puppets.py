"""The processes of a multiplayer run: a loopback dedicated server, real clients and a delay proxy between them."""
from __future__ import annotations

import heapq
import json
import os
import re
import socket
import subprocess
import sys
import threading
import time

from . import client, display, logscan, procs

START_TIMEOUT = 240.0
SERVER_PROPERTIES = {
    "server-ip": "127.0.0.1", "online-mode": "false", "enforce-secure-profile": "false", "level-type": "minecraft:flat",
    "generator-settings": '{"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1},'
                          '{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}]}',
    "level-seed": "42", "generate-structures": "false", "view-distance": "4", "simulation-distance": "4",
    "max-players": "4", "spawn-protection": "0", "difficulty": "normal", "gamemode": "survival", "pvp": "true",
    "allow-flight": "true", "max-tick-time": "-1", "pause-when-empty-seconds": "-1", "sync-chunk-writes": "false",
    "motd": "Wildycraft QA",
}
_LOG_PROBLEM = re.compile(r"/(WARN|ERROR|FATAL)\]")


class PuppetError(Exception):
    pass


def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


class Puppet:
    """One game process that runs QaPuppetServer or QaPuppetClient."""

    def __init__(self, name, target, spec_path, folder, env=None, args=(), server=False):
        self.name, self.dir, self.log = name, folder, folder / "console.log"
        self._socket = self._file = None
        self._events_read, self.events = 0, []
        argv, spec_env = client.load_spec(spec_path, target)
        # Serial stops a whole client for half a second at a time. If news comes in just then, not even the network thread can tell
        # when, and what the client shows of it is late for good.
        argv = ["-XX:+UseG1GC" if arg == "-XX:+UseSerialGC" else arg for arg in argv]
        argv[1:1] = ["-Dwildycraft.qa.spec=multiplayer",
                     "-Dwildycraft.qa.runtime=%s" % ("QaPuppetServer" if server else "QaPuppetClient"),
                     "-Dwildycraft.qa.side=%s" % ("server" if server else "client")]
        with open(self.log, "wb") as out:
            self.proc = procs.start(argv + list(args), cwd=folder, env={**(env or os.environ), **spec_env},
                                    stdout=out, stderr=subprocess.STDOUT)

    def wait_ready(self):
        port_file, deadline = self.dir / "puppet-port", time.monotonic() + START_TIMEOUT
        while not port_file.exists():
            if self.proc.poll() is not None:
                raise PuppetError("%s exited with %s; see %s" % (self.name, self.proc.returncode, self.log))
            if time.monotonic() > deadline:
                raise PuppetError("%s did not start; see %s" % (self.name, self.log))
            time.sleep(0.2)
        self._socket = socket.create_connection(("127.0.0.1", int(port_file.read_text())), timeout=70)
        self._socket.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
        self._file = self._socket.makefile("rw", encoding="utf-8")

    def ask(self, op, **request):
        self._file.write(json.dumps({"op": op, **request}) + "\n")
        self._file.flush()
        line = self._file.readline()
        if not line:
            raise PuppetError("%s closed the connection on %s; see %s" % (self.name, op, self.log))
        answer = json.loads(line)
        if "error" in answer:
            raise PuppetError("%s: %s %s: %s" % (self.name, op, request, answer["error"]))
        return answer["result"]

    def cmd(self, *commands):
        return [self.ask("cmd", c=c) for c in commands]

    def wait(self, what, check, timeout=15.0):
        """Polls the state until check(state) holds, and returns that state."""
        deadline = time.monotonic() + timeout
        while True:
            state = self.ask("state")
            if check(state):
                return state
            if time.monotonic() > deadline:
                raise PuppetError("%s: timed out waiting for %s; state %s" % (self.name, what, json.dumps(state)[:900]))

    def new_events(self):
        """Everything logged since the last call."""
        with open(self.dir / "events.jsonl", encoding="utf-8") as f:
            f.seek(self._events_read)
            lines = f.readlines()
            if lines and not lines[-1].endswith("\n"):
                lines.pop()
        self._events_read += sum(len(line.encode()) for line in lines)
        found = [json.loads(line) for line in lines]
        self.events += found
        return found

    def problems(self, client_side):
        """Issues in the console by the rules of ./qa/run, minus the client-only atlas check on a server."""
        issues = logscan.scan_file(self.log)
        if not client_side:
            issues = [i for i in issues if not i.startswith("no blocks atlas")]
        issues += ["crash report " + p.name for p in (self.dir / "crash-reports").glob("*")]
        issues += [str(e["data"]) for e in self.events if e["type"] == "problem"]
        return issues

    def warnings(self):
        with open(self.log, encoding="utf-8", errors="replace") as f:
            return [line.rstrip() for line in f if _LOG_PROBLEM.search(line)]

    def stop(self):
        if self.proc.poll() is None:
            try:
                self.ask("stop")
                self.proc.wait(timeout=30)
            except (PuppetError, OSError, ValueError, AttributeError, subprocess.TimeoutExpired):
                pass
        try:
            return procs.stop(self.proc)
        finally:
            self._disconnect()

    def _disconnect(self):
        for connection in (self._file, self._socket):
            if connection is not None:
                try:
                    connection.close()
                except OSError:  # Closing the file flushes what a dead process never read.
                    pass
        self._file = self._socket = None


class DelayProxy:
    """Forwards TCP connections to a local port and holds every byte back for `delay` seconds each way."""

    def __init__(self, port, delay):
        self.target, self.delay = port, delay
        self._listener = socket.create_server(("127.0.0.1", 0))
        self.port = self._listener.getsockname()[1]
        threading.Thread(target=self._accept, daemon=True).start()

    def _accept(self):
        while True:
            try:
                near, _ = self._listener.accept()
            except OSError:
                return
            far = socket.create_connection(("127.0.0.1", self.target))
            for a, b in ((near, far), (far, near)):
                a.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
                threading.Thread(target=self._pump, args=(a, b), daemon=True).start()

    def _pump(self, source, sink):
        held, ready, order = [], threading.Condition(), 0

        def send():
            while True:
                with ready:
                    while not held:
                        ready.wait()
                    due, _, data = heapq.heappop(held)
                time.sleep(max(0.0, due - time.monotonic()))
                try:
                    if not data:
                        sink.shutdown(socket.SHUT_WR)
                        return
                    sink.sendall(data)
                except OSError:
                    return
        threading.Thread(target=send, daemon=True).start()
        while True:
            try:
                data = source.recv(65536)
            except OSError:
                data = b""
            order += 1
            with ready:
                heapq.heappush(held, (time.monotonic() + self.delay, order, data))
                ready.notify()
            if not data:
                return

    def close(self):
        self._listener.close()


class Session:
    """A server and its clients in fresh folders; leaving the block stops every process it started."""

    def __init__(self, target, spec_dir, folder, names):
        self.target, self.folder, self.names = target, folder, names
        self.spec = spec_dir / (target.replace(":", "-") + ".json")
        self.server_spec = spec_dir / (target.replace(":", "-") + "-server.json")
        self.port, self.server, self.clients = free_port(), None, {}
        self._displays, self._proxies = [], []

    def __enter__(self):
        try:
            self._start()
        except BaseException:
            self.__exit__()
            raise
        return self

    def _start(self):
        home = self.folder / "server"
        home.mkdir(parents=True)
        (home / "eula.txt").write_text("eula=true\n")
        client.write_scythe_settings(home)
        properties = {**SERVER_PROPERTIES, "server-port": self.port}
        (home / "server.properties").write_text("".join("%s=%s\n" % kv for kv in properties.items()))
        self.server = Puppet("server", self.target, self.server_spec, home, args=["nogui"], server=True)
        for name in self.names:
            home = self.folder / name
            home.mkdir()
            client.write_options(home, True)
            screen = display.Xvfb(display.find_xvfb(), self.folder / ("xvfb-%s.log" % name))
            screen.__enter__()
            self._displays.append(screen)
            self.clients[name] = Puppet(name, self.target, self.spec, home, env=display.client_env(os.environ, screen.display),
                                        args=["--username", name])
        self.server.wait_ready()
        for puppet in self.clients.values():
            puppet.wait_ready()
            puppet.wait("the title screen", lambda s: s["screen"].startswith("TitleScreen"), START_TIMEOUT)

    def proxy(self, delay):
        self._proxies.append(DelayProxy(self.port, delay))
        return self._proxies[-1].port

    def join(self, name, port=None):
        puppet = self.clients[name]
        puppet.ask("connect", port=port or self.port)
        puppet.wait("joining", lambda s: name in s.get("players", {}) and not s["loading"]
                    and s["screen"].split(" ")[0] in ("none", "DeathScreen"), 60)

    def __exit__(self, *exc):
        if sys.exc_info()[0] is KeyboardInterrupt or exc and exc[0] is KeyboardInterrupt:
            procs.stop_all()  # At once: asking each game to save and quit can take longer than the caller waits.
        for puppet in [*self.clients.values(), self.server]:
            if puppet is not None:
                puppet.stop()
        for proxy in self._proxies:
            proxy.close()
        for screen in self._displays:
            screen.__exit__()
        return False
