package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The run spec written by ./qa/run for one target, named by {@code -Dwildycraft.qa.spec}, and the test manifest
 * (qa/tests.json) packaged with the runtime.
 */
record QaSpec(String target, String runToken, List<String> tests, File gameDir, File outputDir, boolean injectFailure,
              boolean realtime, Map<String, List<String>> manifest) {

    static QaSpec read() throws IOException {
        String path = System.getProperty("wildycraft.qa.spec");
        if (path == null) {
            throw new IOException("wildycraft.qa.spec is not set");
        }
        JsonObject json = JsonParser.parseString(Files.readString(new File(path).toPath(), StandardCharsets.UTF_8))
                .getAsJsonObject();
        List<String> tests = new ArrayList<>();
        for (JsonElement test : json.getAsJsonArray("tests")) {
            tests.add(test.getAsString());
        }
        File gameDir = new File(json.get("game_dir").getAsString());
        File outputDir = new File(json.get("output_dir").getAsString());
        if (!gameDir.isAbsolute() || !outputDir.isAbsolute()) {
            throw new IOException("game_dir and output_dir must be absolute");
        }
        return new QaSpec(json.get("target").getAsString(), json.get("run_token").getAsString(), List.copyOf(tests),
                gameDir, outputDir, json.has("inject_failure") && json.get("inject_failure").getAsBoolean(),
                json.has("realtime") && json.get("realtime").getAsBoolean(), readManifest());
    }

    /** Test id to expected screenshot names, in manifest order. */
    private static Map<String, List<String>> readManifest() throws IOException {
        try (InputStream in = QaSpec.class.getResourceAsStream("/wildycraft-qa/tests.json")) {
            if (in == null) {
                throw new IOException("wildycraft-qa/tests.json is missing from the QA runtime jar");
            }
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, List<String>> manifest = new LinkedHashMap<>();
            for (JsonElement element : json.getAsJsonArray("tests")) {
                JsonObject test = element.getAsJsonObject();
                List<String> shots = new ArrayList<>();
                JsonArray screenshots = test.getAsJsonArray("screenshots");
                if (screenshots != null) {
                    screenshots.forEach(shot -> shots.add(shot.getAsString()));
                }
                if (manifest.put(test.get("id").getAsString(), List.copyOf(shots)) != null) {
                    throw new IOException("Duplicate test id " + test.get("id"));
                }
            }
            return manifest;
        }
    }

    File screenshotDir() {
        return new File(outputDir, "screenshots");
    }

    /** Minecraft version of this target, such as 26.1.2. */
    String minecraftVersion() {
        return target.substring(target.indexOf(':') + 1);
    }

    String loader() {
        return target.substring(0, target.indexOf(':'));
    }
}
