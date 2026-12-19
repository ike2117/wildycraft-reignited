package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;

/** Writes {@code <output_dir>/results.jsonl}, one flushed JSON object per line, every record carrying the run token. */
final class QaReporter {
    private final String token;
    private final Writer out;

    QaReporter(QaSpec spec) throws IOException {
        this.token = spec.runToken();
        File file = new File(spec.outputDir(), "results.jsonl");
        this.out = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
    }

    void testStart(String id) {
        JsonObject json = record("TEST_START");
        json.addProperty("id", id);
        write(json);
    }

    void testResult(String id, boolean passed, String detail, long durationMs) {
        JsonObject json = record("TEST_RESULT");
        json.addProperty("id", id);
        json.addProperty("passed", passed);
        json.addProperty("detail", detail);
        json.addProperty("duration_ms", durationMs);
        write(json);
        System.out.println("[wildycraft-qa] " + (passed ? "PASS " : "FAIL ") + id + " (" + durationMs + " ms): " + detail);
    }

    void suiteComplete(boolean passed) {
        JsonObject json = record("SUITE_COMPLETE");
        json.addProperty("passed", passed);
        write(json);
    }

    void fatal(Throwable t) {
        StringWriter trace = new StringWriter();
        t.printStackTrace(new PrintWriter(trace));
        System.err.println("[wildycraft-qa] FATAL: " + trace);
        JsonObject json = record("FATAL");
        json.addProperty("detail", trace.toString());
        write(json);
    }

    private JsonObject record(String type) {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        json.addProperty("run_token", token);
        return json;
    }

    private synchronized void write(JsonObject json) {
        try {
            out.write(json.toString());
            out.write('\n');
            out.flush();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot write results.jsonl", e);
        }
    }

    synchronized void close() {
        try {
            out.close();
        } catch (IOException ignored) {
        }
    }
}
