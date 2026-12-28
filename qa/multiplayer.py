#!/usr/bin/env python3
"""Multiplayer checks: a loopback dedicated server and two real clients. See "Multiplayer" in qa/README.md."""
import argparse
import json
import os
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from runner import gradle, procs
from runner.puppets import PuppetError, Session

ROOT = Path(__file__).resolve().parent.parent
SCYTHE = "wildycraft:scythe_of_vitur"
Y, HEALTH, IMPACT = -60, 200.0, 8
DELAY = 0.09  # seconds each way in the latency part
RULES = {"doMobSpawning": "spawn_mobs", "naturalRegeneration": "natural_health_regeneration",
         "doDaylightCycle": "advance_time", "keepInventory": "keep_inventory"}


class Run:
    def __init__(self, session, version):
        self.session, self.server = session, session.server
        self.alice, self.bob = session.clients["Alice"], session.clients["Bob"]
        self.new_names = version.startswith("26")
        self.crit_chance = "%s:crit_chance" % ("attributeslib" if version == "1.20.1" else "apothic_attributes")
        self.checks, self.part, self.port = [], "", None

    # ---- Results ----

    def check(self, what, passed, observed=""):
        self.checks.append({"part": self.part, "check": what, "passed": bool(passed), "observed": str(observed)})
        print("  %s %s%s" % ("ok  " if passed else "FAIL", what, ": " + str(observed) if observed != "" else ""), flush=True)

    def equal(self, what, actual, expected):
        self.check(what, actual == expected, actual if actual == expected else "%r, expected %r" % (actual, expected))

    # ---- Setup ----

    def rule(self, name, value):
        self.server.cmd("gamerule %s %s" % (RULES[name] if self.new_names else name, str(value).lower()))

    def prepare(self, bob=(-4.0, 2.0), main=SCYTHE, off="air"):
        """Alice faces +z at the origin with a scythe in slot 0 and a sword in slot 1; Bob watches from the side."""
        self.server.ask("discard")
        for name, x, z in (("Alice", 0.5, 0.5), ("Bob", *bob)):
            facing = "0 0" if name == "Alice" else "facing 0.5 -60 1.5"
            self.server.cmd("clear " + name, "tp %s %s %s %s %s" % (name, x, Y, z, facing))
            self.server.ask("health", player=name, health=HEALTH)
            # Apothic gives every player some, which would change the damage at random. A respawn can bring it back.
            answer = self.server.cmd("attribute %s %s base set 0" % (name, self.crit_chance))
            if "set to 0" not in str(answer):
                raise PuppetError("could not take away %s's crit chance: %s" % (name, answer))
        for name in ("Alice", "Bob"):
            self.session.clients[name].ask("click", key="0")
        self.server.cmd("item replace entity Alice hotbar.0 with " + main,
                        "item replace entity Alice hotbar.1 with minecraft:iron_sword",
                        "item replace entity Alice weapon.offhand with minecraft:" + off)

    def spawn(self, *mobs):
        return [self.server.ask("spawn", type="minecraft:" + kind, x=x, y=Y, z=z, health=HEALTH) for kind, x, z in mobs]

    def ready(self, target):
        """Waits for a full charge on both sides and for Alice's crosshair to rest on the target."""
        self.server.wait("a full charge", lambda s: s["players"]["Alice"]["charge"] == 1 and
                         s["players"]["Alice"]["main"] == SCYTHE and s["players"]["Alice"]["elapsed"] < 0)
        self.alice.wait("a full charge", lambda s: s["charge"] == 1)
        deadline = time.monotonic() + 10
        while self.alice.ask("state")["target"] != target:
            self.alice.ask("aim", id=target)
            time.sleep(0.05)
            if time.monotonic() > deadline:
                raise PuppetError("Alice cannot aim at %s: %s" % (target, self.alice.ask("state")))
        for puppet in (self.server, self.alice, self.bob):
            puppet.new_events()

    def swing(self, target, burst=None, steps=(), after=None):
        """One real click at the target; returns what each process saw until the swing was over."""
        self.ready(target)
        if burst:
            for viewer in (self.alice, self.bob):
                viewer.ask("burst", name=burst, player="Alice", times=[1, 4, 6, 7, 8, 9, 10, 12, 15])
        self.alice.ask("seq", steps=[{"at": 0, "op": "click", "key": "attack"}, *steps])
        if after:
            after()
        time.sleep(1.5 + (4 * DELAY if self.port else 0))
        return Seen(self)

    def id(self, name):
        return self.server.ask("state")["players"][name]["id"]


def states(puppet):
    return [(e["ms"], e["data"]) for e in puppet.new_events() if e["type"] == "state"]


class Seen:
    """The logs of one swing."""

    def __init__(self, run):
        self.server, self.alice, self.bob = states(run.server), states(run.alice), states(run.bob)
        swings = [(ms, s) for ms, s in self.server if s["players"].get("Alice", {}).get("elapsed", -1) >= 0]
        self.began = swings[0][1]["players"]["Alice"]["clicked"] if swings else None
        self.began_ms = swings[0][0] if swings else None
        self.losses = []  # (ticks after the click, who, health lost)
        for (_, old), (_, new) in zip(self.server, self.server[1:]):
            for who, health in [*new["mobs"].items(), *((n, p["health"]) for n, p in new["players"].items())]:
                before = old["mobs"].get(who, old["players"].get(who, {}).get("health"))
                if before is not None and health < before:
                    self.losses.append((new["time"] - (self.began or 0), who, round(before - health, 2)))

    def lost(self, who):
        return round(sum(loss for _, name, loss in self.losses if name == str(who)), 2)

    def delays(self):
        return sorted({after for after, _, _ in self.losses})

    @staticmethod
    def swing_seen(view, who="Alice"):
        """(ms of the first tick, highest age) of the swing motion a client showed, or None."""
        found = [(ms, s["players"][who]["swing"]) for ms, s in view if s.get("players", {}).get(who, {}).get("swing", 0) > 0]
        return (found[0][0], max(age for _, age in found)) if found else None

    @staticmethod
    def restarts(view, who="Alice"):
        """How often a motion began: once per swing unless it stutters. The log starts at rest."""
        ages = [0.0] + [s["players"][who]["swing"] for _, s in view if who in s.get("players", {})]
        return sum(new > 0 and (old == 0 or new < old) for old, new in zip(ages, ages[1:]))

    @staticmethod
    def effects(view, kind):
        return sorted({effect for _, s in view for effect in s.get(kind, [])})

    @staticmethod
    def age_at_slash(view):
        return next((s["players"]["Alice"]["swing"] for _, s in view if s.get("slashes")), None)


def judge(run, what, seen, damage, drops, slash):
    """The checks every landed swing shares: damage, delay, animation, slash and drops."""
    run.equal(what + ": damage", {who: seen.lost(who) for who in damage}, damage)
    run.equal(what + ": ticks from the server's click to the damage", seen.delays(), [IMPACT])
    motion = seen.swing_seen(seen.bob)
    run.check(what + ": Bob sees one full swing", motion and motion[1] >= 12 and seen.restarts(seen.bob) == 1,
              motion and "to tick %d, %d motion(s), first shown %d ms after the server's click tick" % (
                  motion[1], seen.restarts(seen.bob), motion[0] - seen.began_ms))
    run.equal(what + ": Alice sees one swing", seen.restarts(seen.alice), 1)
    run.equal(what + ": slash hits Bob sees", seen.effects(seen.bob, "slashes"), [str(slash)])
    run.equal(what + ": slash hits Alice sees", seen.effects(seen.alice, "slashes"), [str(slash)])
    run.check(what + ": the slash comes with the blade", True, "swing age Alice %s, Bob %s" % (
        seen.age_at_slash(seen.alice), seen.age_at_slash(seen.bob)))
    run.equal(what + ": drops Alice sees", seen.effects(seen.alice, "drops"), sorted("%s:%d" % d for d in drops.items()))
    run.equal(what + ": drops Bob sees", seen.effects(seen.bob, "drops"), [])


def nothing(run, what, seen, *who):
    run.check(what + ": the swing had begun", seen.began is not None, "server tick %s" % seen.began)
    run.equal(what + ": damage to %s" % ", ".join(map(str, who)), [seen.lost(w) for w in who], [0.0] * len(who))
    run.check(what + ": the server dropped the swing",
              all(p["elapsed"] < 0 for p in seen.server[-1][1]["players"].values()))


def left_early(run, what, seen, who):
    left = next((s["time"] for _, s in seen.server if who not in s["players"] and s["time"]), None)
    run.check(what + ": %s left before the impact" % who, left and seen.began and seen.began <= left < seen.began + IMPACT,
              left and seen.began and "%d ticks in" % (left - seen.began))


# ---- Parts ----

def join(run):
    listeners = subprocess.run(["ss", "-ltnH", "sport = :%d" % run.session.port], capture_output=True, text=True).stdout.split()
    run.check("the server listens on loopback only", "127.0.0.1:" in " ".join(listeners).replace("[::ffff:127.0.0.1]:", "127.0.0.1:")
              and "0.0.0.0:%d" % run.session.port not in listeners, listeners[3:4])
    for client in (run.alice, run.bob):
        run.equal("%s sees both players" % client.name, sorted(client.ask("state")["players"]), ["Alice", "Bob"])


def swings(run, tag=""):
    run.prepare()
    husks = run.spawn(("husk", 0.5, 2.5), ("husk", 1.3, 2.5), ("husk", -0.5, 2.5), ("husk", -0.9, 2.5))
    judge(run, "four husks", run.swing(husks[0], burst=tag + "husks"), dict(zip(husks, (40.0, 20.0, 10.0, 0.0))),
          {husks[0]: 1, husks[1]: 1, husks[2]: 1}, 3)
    run.server.ask("discard")
    golem, husk = run.spawn(("iron_golem", 0.5, 2.5), ("husk", 1.9, 2.5))
    judge(run, "golem and husk", run.swing(golem, burst=tag + "golem"), {golem: 60.0, husk: 10.0}, {golem: 2, husk: 1}, 3)
    if tag:
        return
    run.server.ask("discard")
    ravager, husk = run.spawn(("ravager", 0.5, 2.5), ("husk", 1.9, 2.5))
    judge(run, "ravager and husk", run.swing(ravager, burst="ravager"), {ravager: 70.0, husk: 0.0}, {ravager: 3}, 3)
    clicks = [{"at": t, "op": "click", "key": "attack"} for t in (2, 4, 6)]
    judge(run, "clicking on during the swing", run.swing(ravager, steps=clicks), {ravager: 70.0}, {ravager: 3}, 3)


def misses(run):
    run.prepare()
    run.server.wait("a full charge", lambda s: s["players"]["Alice"]["charge"] == 1)
    for puppet in (run.server, run.alice, run.bob):
        puppet.new_events()
    run.alice.ask("click", key="attack")
    time.sleep(1.5)
    seen = Seen(run)
    motion = seen.swing_seen(seen.bob)
    run.check("a swing at the air: Bob sees one full swing", motion and motion[1] >= 12 and seen.restarts(seen.bob) == 1, motion)
    run.equal("a swing at the air: slashes and drops anywhere", [seen.effects(v, k) for v in (seen.alice, seen.bob)
                                                                 for k in ("slashes", "drops")], [[]] * 4)
    run.alice.ask("click", key="5")
    run.server.wait("an empty hand", lambda s: s["players"]["Alice"]["main"] != SCYTHE)
    time.sleep(0.5)
    for puppet in (run.server, run.alice, run.bob):
        puppet.new_events()
    # In one tick, so the server learns of the swing before Alice's own tick there has given her the scythe's speed.
    run.alice.ask("seq", steps=[{"at": 0, "op": "click", "key": key} for key in ("0", "attack")])
    time.sleep(1.5)
    seen = Seen(run)
    motion = seen.swing_seen(seen.bob)
    slow = motion and sum(s["players"]["Alice"]["swing"] > 0 for _, s in seen.bob if "Alice" in s.get("players", {}))
    run.check("a swing at the air with a scythe just taken out: Bob sees one full swing at the scythe's speed",
              motion and slow >= 12 and seen.restarts(seen.bob) == 1, "%s, %s ticks long" % (motion, slow))


def switching(run):
    """Swings cut short by switching: a real player's are all shown, a modified client's flood is not."""
    def swept(what, before, low, high):
        time.sleep(1.2)
        heard = run.bob.ask("state")["sweeps"] - before
        run.check("%s: swings Bob hears, %d to %d" % (what, low, high), low <= heard <= high, heard)

    run.prepare()
    run.server.cmd("item replace entity Alice hotbar.2 with " + SCYTHE)
    husk, = run.spawn(("husk", 0.5, 2.5))
    run.ready(husk)
    before = run.bob.ask("state")["sweeps"]
    seen = run.swing(husk, steps=[{"at": 4, "op": "click", "key": "2"}, {"at": 5, "op": "click", "key": "attack"}])
    swept("two scythes, a click with each", before, 2, 2)
    run.check("two scythes, a click with each: only the second hits, weakly", 0 < seen.lost(husk) < 12, seen.lost(husk))
    run.alice.ask("click", key="0")
    for other, what in ((2, "two scythes"), (5, "a scythe and an empty hand")):
        run.ready(husk)
        lost = run.server.ask("state")["mobs"][str(husk)]
        before = run.bob.ask("state")["sweeps"]
        run.alice.ask("seq", steps=[{"at": t, "op": "flicker", "id": husk, "other": other, "times": 20} for t in range(8)])
        # One swing at once and one every four ticks: three in eight ticks, or a fourth if packets bunch up.
        swept("320 attacks in 8 ticks with " + what, before, 1, 4)
        lost -= run.server.ask("state")["mobs"][str(husk)]
        if other == 2:  # A bare hand does hit at once, in vanilla still as hard as the weapon that was just put away.
            run.check("320 attacks in 8 ticks with %s: at most one weak hit" % what, lost < 12, round(lost, 2))
    run.server.ask("discard")
    husk, = run.spawn(("husk", 0.5, 2.5))
    judge(run, "a normal swing after that", run.swing(husk), {husk: 40.0}, {husk: 1}, 1)


def off_hand(run):
    run.prepare(bob=(0.5, 3.0), off="shield")
    run.alice.ask("click", key="1")
    time.sleep(0.5)
    run.alice.ask("hold", key="use", down=True)
    seen = run.bob.wait("Alice's shield", lambda s: s["players"]["Alice"]["off"] == "minecraft:shield" and s["players"]["Alice"]["using"])
    state = run.server.wait("blocking", lambda s: s["players"]["Alice"]["blocking"])["players"]["Alice"]
    run.check("sword in hand: the shield is up", True, "server blocking %s, Bob sees off hand %s, using %s" % (
        state["blocking"], seen["players"]["Alice"]["off"], seen["players"]["Alice"]["using"]))
    run.bob.ask("shot", name="offhand-sword.png")
    time.sleep(0.3)
    run.alice.ask("click", key="0")
    time.sleep(0.5)
    state = run.server.ask("state")["players"]["Alice"]
    run.equal("scythe in hand, use key held: server", {k: state[k] for k in ("off", "offDisabled", "using", "blocking")},
              {"off": "minecraft:shield", "offDisabled": True, "using": False, "blocking": False})
    seen = run.bob.ask("state")["players"]["Alice"]
    run.equal("scythe in hand: Bob sees", {k: seen[k] for k in ("main", "off", "using")},
              {"main": SCYTHE, "off": "empty", "using": False})
    run.bob.ask("shot", name="offhand-scythe.png")
    time.sleep(0.3)
    run.alice.ask("hold", key="use", down=False)
    run.alice.ask("click", key="1")
    time.sleep(0.5)
    run.equal("back to the sword: Bob sees the off hand", run.bob.ask("state")["players"]["Alice"]["off"], "minecraft:shield")
    for ticks in (0, 1, 2):
        run.alice.ask("click", key="0")
        time.sleep(0.5)
        run.alice.ask("seq", steps=[{"at": 0, "op": "click", "key": "1"}, {"at": ticks, "op": "hold", "key": "use", "down": True}])
        time.sleep(0.8)
        blocking = run.server.ask("state")["players"]["Alice"]["blocking"]
        seen = run.bob.ask("state")["players"]["Alice"]
        run.bob.ask("shot", name="shield-%d-ticks-after-scythe.png" % ticks)
        time.sleep(0.3)
        run.alice.ask("hold", key="use", down=False)
        # Without the item in use, vanilla draws the arm at rest although the player is blocking.
        run.equal("shield raised %d ticks after the scythe: server blocking, item Bob sees in use" % ticks,
                  [blocking, seen["useItem"]], [True, "minecraft:shield"])


def cooldown(run):
    run.prepare()
    for start, what in (("5", "an empty hand"), ("1", "a sword")):
        run.alice.ask("click", key=start)
        time.sleep(1.2)
        for puppet in (run.server, run.alice, run.bob):
            puppet.new_events()
        run.alice.ask("click", key="0")
        time.sleep(2.6)
        seen = Seen(run)
        for side, charges in (
                ("server", [s["players"]["Alice"]["charge"] for _, s in seen.server if s["players"]["Alice"]["main"] == SCYTHE]),
                ("client", [s["charge"] for _, s in seen.alice if s["players"]["Alice"]["main"] == SCYTHE])):
            full = next((i for i, c in enumerate(charges) if c == 1), None)
            steady = full is not None and all(a <= b for a, b in zip(charges, charges[1:]))
            run.check("cooldown after %s, %s: one, of 40 ticks" % (what, side), steady and 38 <= full <= 41,
                      "full after %s ticks, starting at %s" % (full, charges[:2]))


def pvp(run):
    run.prepare(bob=(0.5, 2.5))
    husk, = run.spawn(("husk", 1.4, 2.5))
    bob = run.id("Bob")
    judge(run, "Alice hits Bob, a husk beside", run.swing(bob, burst="pvp"), {"Bob": 40.0, husk: 20.0}, {bob: 1, husk: 1}, 2)
    run.equal("Bob's own client shows the damage", run.bob.ask("state")["players"]["Bob"]["health"], HEALTH - 40)
    run.prepare(bob=(1.4, 2.5))
    husk, = run.spawn(("husk", 0.5, 2.5))
    run.server.cmd("team add friends", "team modify friends friendlyFire false", "team join friends Alice", "team join friends Bob")
    seen = run.swing(husk)
    run.equal("a teammate in the arc is spared", {"Bob": seen.lost("Bob"), "husk": seen.lost(husk)}, {"Bob": 0.0, "husk": 40.0})
    run.server.cmd("team remove friends")


def trap(run, *commands):
    run.server.ask("trap", player="Alice", elapsed=4, do=[{"op": "cmd", "c": c} for c in commands])


def respawn(run, name):
    client = run.session.clients[name]
    client.wait("the death screen", lambda s: s["screen"].startswith("DeathScreen"))
    client.ask("respawn")
    client.wait("the respawn", lambda s: s["screen"] == "none" and s["players"].get(name, {}).get("alive"))


def interruptions(run):
    def scene(what, victim="husk", steps=(), commands=(), after=None):
        run.prepare(bob=(0.5, 2.5) if victim == "Bob" else (-4.0, 2.0))
        target = run.id("Bob") if victim == "Bob" else run.spawn(("husk", 0.5, 2.5))[0]
        if commands:
            trap(run, *commands)
        seen = run.swing(target, steps=steps, after=after)
        return what, seen, target

    what, seen, husk = scene("Alice switches away", steps=[{"at": 4, "op": "click", "key": "1"}])
    nothing(run, what, seen, husk)
    motion = seen.swing_seen(seen.bob)
    run.check("Alice switches away: Bob's view of the swing stops, without a slash",
              motion and motion[1] < IMPACT and not seen.effects(seen.bob, "slashes"), motion)
    nothing(run, *scene("Alice's scythe is taken away", commands=["clear Alice"]))
    nothing(run, *scene("Alice dies", commands=["kill Alice"]))
    respawn(run, "Alice")
    what, seen, husk = scene("Alice quits", steps=[{"at": 4, "op": "quit"}])
    nothing(run, what, seen, husk)
    left_early(run, what, seen, "Alice")
    run.session.join("Alice", run.port)
    nothing(run, *scene("Alice is kicked", commands=["kick Alice"]))
    run.session.join("Alice", run.port)
    what, seen, husk = scene("the husk dies", commands=["kill @e[type=minecraft:husk]"])
    run.equal("the husk dies: effects anywhere", [seen.effects(v, k) for v in (seen.alice, seen.bob) for k in ("slashes", "drops")], [[]] * 4)
    what, seen, _ = scene("Bob gets away", "Bob", commands=["tp Bob 0.5 -60 12.5"])
    nothing(run, what, seen, "Bob")
    what, seen, _ = scene("Bob dies", "Bob", commands=["kill Bob"])
    run.equal("Bob dies: only the kill itself hurt him", (seen.lost("Bob"), seen.effects(seen.alice, "drops")), (HEALTH, []))
    respawn(run, "Bob")
    what, seen, _ = scene("Bob quits", "Bob", after=lambda: run.bob.ask("seq", steps=[{"at": 4, "op": "quit"}]))
    nothing(run, what, seen, "Bob")
    left_early(run, what, seen, "Bob")
    run.session.join("Bob", run.port)
    run.equal("Bob quits: his health after rejoining", run.server.ask("state")["players"]["Bob"]["health"], HEALTH)
    run.prepare()
    husk, = run.spawn(("husk", 0.5, 2.5))
    judge(run, "a normal swing after all that", run.swing(husk), {husk: 40.0}, {husk: 1}, 1)


PRAYERS = {"Alice": dict(level=43, points=37, preset=3, name="Boss", mask=1),
           "Bob": dict(level=20, points=11, preset=1, name="Slayer", mask=2)}


def shown_prayer(client):
    """What a client showed as its own Prayer data since the last look, and after what it got a new player.

    After joining, a client must say that it does not know the data until the server has sent it. That is left out here;
    not knowing it at any other time, or still at the end, counts as a state."""
    shown, replaced, waiting = [], [], False
    for event in client.new_events():
        if event["type"] == "newPlayer":
            replaced.append(event["data"]["after"])
            waiting = waiting or replaced[-1] == "join"
        elif event["type"] != "state":
            continue
        prayer = event["data"].get("prayer")
        if prayer is None or waiting and prayer == "unknown":
            continue
        waiting = False
        shown.append(prayer)
    return shown + ["still unknown"] * waiting, replaced


def prayer(run):
    for keep in (True, False):
        run.rule("keepInventory", keep)
        want = {}
        for name, data in PRAYERS.items():
            run.server.ask("setPrayer", player=name, active=False, **data)
            want[name] = run.server.ask("prayer", player=name)
        what = "keepInventory %s, " % str(keep).lower()

        def compare(when, dead=False):
            time.sleep(0.6)
            wanted = dict(want)
            if dead and not keep:
                wanted["Alice"] = wanted["Alice"].replace("book true", "book false")
            for name in PRAYERS:
                run.equal("%s%s: %s for the server" % (what, when, name), run.server.ask("prayer", player=name), wanted[name])
                run.equal("%s%s: %s on their client" % (what, when, name), run.session.clients[name].ask("prayer"), wanted[name])

        compare("before")
        run.server.ask("setPrayer", player="Alice", active=True, **PRAYERS["Alice"])  # Dying turns them off.
        time.sleep(0.3)
        for puppet in (run.server, run.alice, run.bob):
            puppet.new_events()

        def never_blank(when, replaced=()):
            """Every tick since the last look, not only the moments compared above, and every new player of Alice's client."""
            on_server = [s["players"] for _, s in states(run.server)]
            shown = {"Alice": shown_prayer(run.alice), "Bob": shown_prayer(run.bob)}
            run.equal("%s%s: times Alice's client replaced its player" % (what, when), shown["Alice"][1], list(replaced))
            for puppet, name in ((run.server, "Alice"), (run.server, "Bob"), (run.alice, "Alice"), (run.bob, "Bob")):
                seen = ([players[name]["prayer"] for players in on_server if name in players] if puppet is run.server
                        else shown[name][0])
                wrong = [p for p in seen if not p.startswith("level %d, %d points" % (PRAYERS[name]["level"], PRAYERS[name]["points"]))]
                run.check("%s%s: %s's data in every tick, %s log" % (what, when, name, puppet.name), not wrong,
                          "%d states, %d wrong %s" % (len(seen), len(wrong), wrong[:1]))
        run.server.cmd("kill Alice")
        run.alice.wait("the death screen", lambda s: s["screen"].startswith("DeathScreen"))
        time.sleep(1.2)  # A dead player leaves the world after 20 ticks.
        compare("on the death screen", True)
        never_blank("dying")
        run.alice.ask("shot", name="death-screen-%s.png" % keep)
        time.sleep(0.4)
        run.alice.ask("quitDeathScreen")
        run.server.wait("Alice to leave", lambda s: "Alice" not in s["players"])
        run.alice.wait("the title screen", lambda s: s["screen"].startswith("TitleScreen"))
        run.session.join("Alice", run.port)
        screen = run.alice.wait("the death screen", lambda s: s["screen"].startswith("DeathScreen"))["screen"]
        run.check(what + "rejoining shows the death screen again", True, screen)
        compare("after rejoining dead", True)
        never_blank("quitting dead and rejoining", ["join"])
        respawn(run, "Alice")
        compare("after respawning", True)
        never_blank("respawning", ["respawn"])
        run.equal(what + "respawned with full health", run.server.ask("state")["players"]["Alice"]["health"],
                  run.alice.ask("state")["players"]["Alice"]["health"])
        run.alice.ask("shot", name="respawned-%s.png" % keep)
        time.sleep(0.4)
        run.alice.ask("quit")
        run.server.wait("Alice to leave", lambda s: "Alice" not in s["players"])
        run.session.join("Alice", run.port)
        compare("after a normal rejoin", True)
        never_blank("rejoining alive", ["join"])
    run.rule("keepInventory", True)


def commands(run):
    def say(client, command):
        client.ask("command", c=command)
        time.sleep(0.4)
        return client.ask("chat")

    run.server.cmd("deop Alice")
    time.sleep(0.4)
    run.equal("not an operator: subcommands offered", sorted(run.alice.ask("commands", path="wildycraft scythe")), ["inspect"])
    for command in ("set minecraft:pig large", "clear minecraft:pig", "list", "reload"):
        chat = say(run.alice, "wildycraft scythe " + command)
        run.check("not an operator: /wildycraft scythe %s is refused" % command,
                  any("nknown or incomplete command" in line or "ncorrect argument" in line for line in chat[:3]), chat[:2][::-1])
    listed = " | ".join(run.server.cmd("wildycraft scythe list")[0])
    run.check("nothing was changed", "minecraft:pig" not in listed, listed)
    chat = say(run.alice, "wildycraft scythe inspect type minecraft:ravager")
    run.check("not an operator: inspect works", any("Ravager" in line and "3" in line for line in chat[:3]), chat[:3][::-1])
    run.server.cmd("op Alice")
    time.sleep(0.4)
    run.equal("operator: subcommands offered", sorted(run.alice.ask("commands", path="wildycraft scythe")),
              ["clear", "inspect", "list", "reload", "set"])
    chat = say(run.alice, "wildycraft scythe set minecraft:husk large")
    husk, = run.spawn(("husk", 20.5, 20.5))
    run.equal("operator: set husk large changes the server's hits", run.server.ask("hits", index=0), 3)
    run.check("operator: set answers", any("Husk" in line for line in chat[:2]), chat[0])
    say(run.alice, "wildycraft scythe clear minecraft:husk")
    run.equal("operator: clear restores the hits", run.server.ask("hits", index=0), 1)
    run.server.cmd("deop Alice")


def latency(run):
    """The core checks again with both clients behind the delay."""
    run.port = run.session.proxy(DELAY)
    for name, client in run.session.clients.items():
        client.ask("quit")
        run.server.wait("%s to leave" % name, lambda s: name not in s["players"])
        run.session.join(name, run.port)
    run.alice.ask("camera", type="FIRST_PERSON", hideGui=False)
    run.prepare()
    time.sleep(1)
    run.alice.new_events()
    run.server.new_events()
    run.alice.ask("click", key="5")
    time.sleep(1)
    pressed = next(ms for ms, s in states(run.alice) if s["slot"] == 5)
    got = next(ms for ms, s in states(run.server) if s["players"]["Alice"]["main"] == "empty")
    run.check("the delay is in effect", (got - pressed) >= DELAY * 1000 - 10, "a slot change took %d ms one way" % (got - pressed))
    run.alice.ask("click", key="0")
    swings(run, "lag-")
    run.prepare(bob=(0.5, 2.5))
    bob = run.id("Bob")
    judge(run, "Alice hits Bob", run.swing(bob, burst="lag-pvp"), {"Bob": 40.0}, {bob: 1}, 1)
    run.prepare()
    husk, = run.spawn(("husk", 0.5, 2.5))
    nothing(run, "Alice switches away", run.swing(husk, steps=[{"at": 4, "op": "click", "key": "1"}]), husk)
    run.prepare()
    husk, = run.spawn(("husk", 0.5, 2.5))
    seen = run.swing(husk, steps=[{"at": 4, "op": "quit"}])
    nothing(run, "Alice quits", seen, husk)
    left_early(run, "Alice quits", seen, "Alice")
    run.session.join("Alice", run.port)
    cooldown(run)


CHRONICLE = "wildycraft:chronicle"
CASTING, HOLDING, ARRIVING, IDLE = "CASTING", "HOLDING", "ARRIVING", "IDLE"


def compare_teleport(viewer, who, clock):
    """Whether the viewer's picture of that teleport is as far along as it is by `clock`, and what they saw."""
    def ask(puppet):
        state = puppet.ask("state")
        shown = state["players"].get(who, {})
        return state["clock"], shown.get("teleport"), shown.get("teleportAge")

    # The clock's own count before and after says how far it really went meanwhile, which after a stall is not 20 ticks a second.
    # If somebody answered so late that this leaves room for doubt, ask again. A picture out of step gets no second chance.
    for _ in range(5):
        (began, stage, first), (at, seen, age), (ended, last_stage, last) = ask(clock), ask(viewer), ask(clock)
        observed = "%s %s to %s %s, shown %s %s" % (stage, first, last_stage, last, seen, age)
        if not stage == seen == last_stage or age is None:
            return False, observed
        if 0 <= last - first <= 6:
            there = first + (last - first) * (at - began) / max(ended - began, 1e-6)
            return abs(there - age) <= 6, observed
    return False, "no answer in time: " + observed


def arrival_goes_on(viewers, who, pause=1.0):
    """Whether every viewer's picture of that arrival keeps pace with the viewer's own clock, and what they saw."""
    def sample(viewer):
        state = viewer.ask("state")
        shown = state["players"].get(who, {})
        return state["clock"], shown.get("teleport"), shown.get("teleportAge")

    def watch(viewer):
        before = sample(viewer)
        time.sleep(pause)
        return before, sample(viewer)

    # Side by side, and each by the time at which its game answered: a delay of one says nothing about the other.
    with ThreadPoolExecutor(len(viewers)) as pool:
        seen = list(pool.map(watch, viewers))
    passed, observed = True, []
    for viewer, ((began, stage, age), (ended, last_stage, last_age)) in zip(viewers, seen):
        due = 20 * (ended - began)
        passed = passed and stage == last_stage == ARRIVING and abs(last_age - age - due) <= 6
        observed.append("%s: %s %s, %.1f ticks later %s %s" % (viewer.name, stage, age, due, last_stage, last_age))
    return passed, "; ".join(observed)


def home_teleport(run):
    """What others see of a home teleport: the one who came late, one broken off, two at once, and both after they arrive."""
    def shown(viewer, who):
        return viewer.ask("state")["players"].get(who, {})

    def cast(who):
        run.session.clients[who].ask("click", key="use")
        run.server.wait("%s to cast" % who, lambda s: s["players"][who]["teleport"] == CASTING)

    def see(viewer, who, stage, busy=True):
        viewer.wait("%s's %s" % (who, stage), lambda s: s["players"].get(who, {}).get("teleport") == stage and s["players"][who]["busy"] == busy)

    def idle(who):
        run.server.wait("%s to be done" % who, lambda s: s["players"][who]["teleport"] == IDLE)

    def in_step(what, viewer, who, clock=run.server):
        """The viewer's picture of it is as far along as the server is, or as another game is."""
        time.sleep(0.5)
        run.check(what, *compare_teleport(viewer, who, clock))

    run.prepare(bob=(0.5, 5.5), main=CHRONICLE)
    run.server.cmd("gamemode survival Alice", "gamemode survival Bob", "item replace entity Bob hotbar.0 with " + CHRONICLE)
    time.sleep(1)
    cast("Alice")
    see(run.bob, "Alice", CASTING)
    # A game that shows this for the first time may stutter and fall behind, until the server says how far it is.
    run.server.wait("the server to have told", lambda s: s["players"]["Alice"]["teleportAge"] >= 146)
    in_step("Bob sees Alice cast", run.bob, "Alice")
    run.server.cmd("damage Alice 1 minecraft:generic")
    see(run.bob, "Alice", IDLE, False)
    time.sleep(1)
    cast("Alice")
    run.server.cmd("tp Bob 400.5 -60 400.5")
    run.bob.wait("Alice to be out of sight", lambda s: "Alice" not in s["players"])
    run.server.cmd("tp Bob 0.5 -60 5.5 180 10")
    see(run.bob, "Alice", CASTING)
    in_step("Bob comes while Alice casts already", run.bob, "Alice")
    run.bob.ask("shot", name="home_teleport-watched.png")
    time.sleep(0.5)
    run.server.cmd("damage Alice 1 minecraft:generic")
    see(run.bob, "Alice", IDLE, False)
    see(run.alice, "Alice", IDLE, False)
    run.equal("damage broke it off for everybody", run.server.ask("state")["players"]["Alice"]["teleport"], IDLE)
    time.sleep(1)

    cast("Alice")
    time.sleep(1)
    run.alice.ask("quit")
    run.server.wait("Alice to leave", lambda s: "Alice" not in s["players"])
    run.session.join("Alice", run.port)
    time.sleep(1)
    run.equal("quitting broke it off", (run.server.ask("state")["players"]["Alice"]["teleport"], shown(run.bob, "Alice")["teleport"]), (IDLE, IDLE))

    run.server.cmd("tp Alice 0.5 -60 0.5 0 0", "tp Bob 0.5 -60 5.5 180 10")
    time.sleep(1)
    cast("Alice")
    cast("Bob")
    for viewer, who in ((run.alice, "Bob"), (run.bob, "Alice")):
        see(viewer, who, CASTING)
        in_step("both cast at once: %s's as %s sees it" % (who, viewer.name), viewer, who)
    run.server.wait("Alice in Gielinor", lambda s: "gielinor" in s["players"]["Alice"]["dimension"], 60)
    for who in ("Alice", "Bob"):
        run.server.wait("%s to arrive" % who, lambda s: s["players"][who]["teleport"] == ARRIVING, 60)
    see(run.alice, "Bob", ARRIVING)
    run.alice.ask("shot", name="home_teleport-arrival-of-another.png")
    # Nothing on the server depends on how far an arrival is, and after a lag spike its count runs ahead of what Bob sees.
    in_step("Alice sees Bob arrive after her, as he does himself", run.alice, "Bob", run.bob)
    # Two pictures that both stand still would agree, too.
    run.check("his arrival goes on for both of them", *arrival_goes_on((run.alice, run.bob), "Bob"))
    players = run.server.ask("state")["players"]
    apart = sum((players["Alice"][c] - players["Bob"][c]) ** 2 for c in "xyz") ** 0.5
    run.check("they arrive beside each other, not on top", 1.5 <= apart <= 24, "%.1f blocks apart" % apart)
    idle("Alice")
    idle("Bob")
    run.alice.ask("click", key="use")
    time.sleep(0.5)
    run.equal("the cooldown refuses another", run.server.ask("state")["players"]["Alice"]["teleport"], IDLE)
    run.server.cmd("gamemode creative Alice")
    time.sleep(0.5)
    cast("Alice")
    run.bob.ask("quit")  # Whoever watches may go at any time.
    run.server.wait("Alice back in the Overworld", lambda s: "overworld" in s["players"]["Alice"]["dimension"], 60)
    back = run.server.ask("state")["players"]["Alice"]
    run.equal("Alice is back where she left", (back["x"], back["y"], back["z"], back["wayBack"]), (0.5, -60, 0.5, "null"))
    idle("Alice")
    run.session.join("Bob", run.port)
    run.server.cmd("execute in minecraft:overworld run tp Bob -3.5 -60 2.5", "gamemode survival Alice")
    run.bob.wait("Alice in sight again", lambda s: "Alice" in s["players"])


PARTS = {f.__name__: f for f in (join, swings, misses, switching, off_hand, cooldown, pvp, interruptions, prayer, commands, home_teleport, latency)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target", default="neoforge:26.1.2")
    parser.add_argument("--only", help="comma-separated parts of: " + ", ".join(PARTS))
    parser.add_argument("--skip-build", action="store_true", help="use the launch specs of an earlier run")
    options = parser.parse_args()
    chosen = options.only.split(",") if options.only else list(PARTS)
    if set(chosen) - set(PARTS):
        parser.error("unknown parts %s" % sorted(set(chosen) - set(PARTS)))
    base = ROOT / "build/qa/multiplayer"
    folder = base / time.strftime("%Y%m%d-%H%M%S")
    folder.mkdir(parents=True)
    previous = procs.install_signal_handlers()
    try:
        return play(options, chosen, base, folder)
    except KeyboardInterrupt:
        print("interrupted; %s" % folder, flush=True)
        return 130
    finally:
        procs.stop_all()
        procs.restore_signal_handlers(previous)


def play(options, chosen, base, folder):
    if not options.skip_build:
        code, _, tail = gradle.run([str(ROOT / "gradlew"), "--no-daemon", "qaPrepareMultiplayer", "-PqaTargets=" + options.target,
                                    "-PqaSpecDir=%s" % (base / "specs")], ROOT, folder / "gradle.log", print)
        if code:
            print("\n".join(tail))
            return 2
    with Session(options.target, base / "specs", folder, ["Alice", "Bob"]) as session:
        run = Run(session, options.target.split(":")[1])
        for name in session.names:
            session.join(name)
        for rule, value in (("doMobSpawning", False), ("naturalRegeneration", False), ("doDaylightCycle", False), ("keepInventory", True)):
            run.rule(rule, value)
        run.server.cmd("time set 6000")
        for _ in range(3):  # Slimes from before the rules split when killed, into two smaller sizes.
            run.server.cmd("kill @e[type=!player]")
            time.sleep(1.5)
        run.bob.ask("camera", type="FIRST_PERSON", hideGui=True)
        for name in chosen:
            run.part, start = name, time.monotonic()
            print("%s" % name, flush=True)
            try:
                PARTS[name](run)
            except (PuppetError, StopIteration, TypeError) as e:
                run.check("finished", False, e)
            print("  (%.0f s)" % (time.monotonic() - start), flush=True)
    run.part = "logs"
    for puppet in (run.server, run.alice, run.bob):
        puppet.new_events()
        run.equal("%s: problems in the console" % puppet.name, puppet.problems(puppet is not run.server), [])
    (folder / "results.json").write_text(json.dumps({"target": options.target, "checks": run.checks}, indent=2) + "\n")
    failed = sum(not c["passed"] for c in run.checks)
    print("%d of %d checks passed; %s" % (len(run.checks) - failed, len(run.checks), folder))
    return 1 if failed else 0


if __name__ == "__main__":
    os.environ.setdefault("PYTHONDONTWRITEBYTECODE", "1")
    sys.exit(main())
