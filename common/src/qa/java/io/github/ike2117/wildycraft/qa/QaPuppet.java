package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.Writer;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/**
 * One game process of a multiplayer run, driven by qa/multiplayer.py. It answers one JSON request per line on a
 * loopback port, which it writes to {@code puppet-port} in the game directory, and handles each on the game thread at
 * the end of a tick. Whatever {@link #snapshot} reports goes to {@code events.jsonl} at the end of every tick in which
 * it changed. No client classes here: the dedicated server loads this too.
 */
abstract class QaPuppet {
    private static final int BACKLOG = 4;
    private static final double NANOS_PER_SECOND = 1e9;

    private final ConcurrentLinkedQueue<FutureTask<JsonElement>> requests = new ConcurrentLinkedQueue<>();
    private final List<Step> steps = new ArrayList<>();
    private final Writer events;
    private long ticks;
    private String last = "";

    private record Step(long tick, JsonObject request) {
    }

    QaPuppet() throws IOException {
        events = Files.newBufferedWriter(Path.of("events.jsonl"), StandardCharsets.UTF_8);
        ServerSocket socket = new ServerSocket(0, BACKLOG, InetAddress.getByName("127.0.0.1"));
        daemon("Wildycraft QA puppet", () -> accept(socket));
        Path file = Path.of("puppet-port.tmp");
        Files.writeString(file, Integer.toString(socket.getLocalPort()));
        Files.move(file, Path.of("puppet-port"));
    }

    /** Carries out one request on the game thread. */
    abstract JsonElement handle(String op, JsonObject request) throws Exception;

    /** The state to log, without the time. */
    abstract JsonObject snapshot() throws Exception;

    /**
     * The state with the time at which it was so, in seconds, however long the request waited or the answer takes. All games run on
     * one computer, whose monotonic clock they share.
     */
    final JsonObject timedSnapshot() throws Exception {
        JsonObject state = snapshot();
        state.addProperty("clock", System.nanoTime() / NANOS_PER_SECOND);
        return state;
    }

    final void onTick() {
        ticks++;
        FutureTask<JsonElement> request;
        for (int left = requests.size(); left > 0 && (request = requests.poll()) != null; left--) {
            request.run();
        }
        for (Step step : List.copyOf(steps)) {
            if (step.tick <= ticks) {
                steps.remove(step);
                perform(step.request);
            }
        }
        try {
            JsonObject state = snapshot();
            String text = state.toString();
            if (!text.equals(last)) {
                last = text;
                log("state", state);
            }
        } catch (Exception e) {
            problem("snapshot", e);
        }
    }

    /** Carries out a request that nobody waits for; its outcome goes to the log. */
    final void perform(JsonObject request) {
        try {
            JsonObject done = new JsonObject();
            done.add("request", request);
            done.add("result", run(request));
            log("step", done);
        } catch (Exception e) {
            problem(request.toString(), e);
        }
    }

    final void log(String type, JsonObject data) {
        JsonObject record = new JsonObject();
        record.addProperty("type", type);
        record.addProperty("ms", System.currentTimeMillis());
        record.addProperty("tick", ticks);
        record.add("data", data);
        try {
            events.write(record + "\n");
            events.flush();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void problem(String what, Exception e) {
        e.printStackTrace();
        JsonObject data = new JsonObject();
        data.addProperty("what", what);
        data.addProperty("error", e.toString());
        log("problem", data);
    }

    /** "seq" plans later requests by their "at" tick, counted from now, so that timing does not depend on the socket. */
    private JsonElement run(JsonObject request) throws Exception {
        String op = request.get("op").getAsString();
        if (!op.equals("seq")) {
            return handle(op, request);
        }
        for (JsonElement step : request.getAsJsonArray("steps")) {
            JsonObject later = step.getAsJsonObject();
            steps.add(new Step(ticks + later.get("at").getAsInt(), later));
        }
        return new JsonArray();
    }

    private void accept(ServerSocket socket) {
        while (true) {
            try {
                Socket client = socket.accept();
                daemon("Wildycraft QA puppet connection", () -> serve(client));
            } catch (IOException e) {
                e.printStackTrace();
                return;
            }
        }
    }

    private void serve(Socket client) {
        try (client; BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
                PrintWriter out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                out.println(answer(JsonParser.parseString(line).getAsJsonObject()));
            }
        } catch (IOException ignored) {
            // The runner is done with this connection.
        }
    }

    private JsonObject answer(JsonObject request) {
        JsonObject answer = new JsonObject();
        FutureTask<JsonElement> task = new FutureTask<>(() -> run(request));
        requests.add(task);
        try {
            answer.add("result", task.get(60, TimeUnit.SECONDS));
        } catch (Exception e) {
            answer.addProperty("error", String.valueOf(e.getCause() == null ? e : e.getCause()));
        }
        return answer;
    }

    private static void daemon(String name, Runnable action) {
        Thread thread = new Thread(action, name);
        thread.setDaemon(true);
        thread.start();
    }
}
