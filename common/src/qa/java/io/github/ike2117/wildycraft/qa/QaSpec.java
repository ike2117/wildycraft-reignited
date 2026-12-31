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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The run spec written by ./qa/run for one target, named by {@code -Dwildycraft.qa.spec}, and the test manifest
 * (qa/tests.json) packaged with the runtime.
 *
 * @param pictures     whether the run takes the pictures that only a person can judge as well
 * @param pictureTests if non-null, only these test ids take those pictures; overrides {@code pictures}
 * @param exhaustive   whether full-size seed sweeps run (false in quick non-exhaustive runs)
 * @param leftOut      the names of those pictures that this run does without
 */
record QaSpec(String target, String runToken, List<String> tests, File gameDir, File outputDir, File screenshotDir,
              boolean injectFailure, boolean realtime, boolean pictures, Set<String> pictureTests, boolean exhaustive,
              Map<String, List<String>> manifest, Set<String> leftOut) {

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
        File screenshotDir = json.has("screenshot_dir") && !json.get("screenshot_dir").isJsonNull()
                ? new File(json.get("screenshot_dir").getAsString()) : new File(outputDir, "screenshots");
        if (!gameDir.isAbsolute() || !outputDir.isAbsolute() || !screenshotDir.isAbsolute()) {
            throw new IOException("game_dir, output_dir and screenshot_dir must be absolute");
        }
        boolean pictures = json.has("pictures") && json.get("pictures").getAsBoolean();
        Set<String> pictureTests = readPictureTests(json);
        boolean exhaustive = !json.has("exhaustive") || json.get("exhaustive").getAsBoolean();
        Set<String> leftOut = new HashSet<>();
        Predicate<String> takePictures = pictureTests != null ? pictureTests::contains : id -> pictures;
        return new QaSpec(json.get("target").getAsString(), json.get("run_token").getAsString(), List.copyOf(tests),
                gameDir, outputDir, screenshotDir,
                json.has("inject_failure") && json.get("inject_failure").getAsBoolean(),
                json.has("realtime") && json.get("realtime").getAsBoolean(),
                pictures, pictureTests, exhaustive, readManifest(takePictures, leftOut), leftOut);
    }

    private static Set<String> readPictureTests(JsonObject json) {
        if (!json.has("picture_tests") || json.get("picture_tests").isJsonNull()) {
            return null;
        }
        Set<String> ids = new HashSet<>();
        for (JsonElement element : json.getAsJsonArray("picture_tests")) {
            ids.add(element.getAsString());
        }
        return Set.copyOf(ids);
    }

    /** Test id to expected screenshot names, in manifest order. Those that this run does without go to {@code leftOut}. */
    private static Map<String, List<String>> readManifest(Predicate<String> takePictures, Set<String> leftOut) throws IOException {
        try (InputStream in = QaSpec.class.getResourceAsStream("/wildycraft-qa/tests.json")) {
            if (in == null) {
                throw new IOException("wildycraft-qa/tests.json is missing from the QA runtime jar");
            }
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, List<String>> manifest = new LinkedHashMap<>();
            String mods = System.getProperty("wildycraft.qa.other_woods", "none");
            boolean otherWoods = List.of("planks", "compat").contains(mods);
            for (JsonElement element : json.getAsJsonArray("tests")) {
                JsonObject test = element.getAsJsonObject();
                String id = test.get("id").getAsString();
                List<String> shots = new ArrayList<>(names(test, "screenshots"));
                (takePictures.test(id) ? shots : leftOut).addAll(names(test, "pictures"));
                if (otherWoods) {
                    shots.addAll(names(test, "other_woods_screenshots"));
                }
                if (mods.equals("waystones")) {
                    shots.addAll(names(test, "waystones_screenshots"));
                }
                if (manifest.put(id, List.copyOf(shots)) != null) {
                    throw new IOException("Duplicate test id " + id);
                }
            }
            return manifest;
        }
    }

    private static List<String> names(JsonObject test, String key) {
        List<String> names = new ArrayList<>();
        JsonArray listed = test.getAsJsonArray(key);
        if (listed != null) {
            listed.forEach(name -> names.add(name.getAsString()));
        }
        return names;
    }

    /** Whether pictures are enabled for {@code testId} in this run. */
    boolean picturesFor(String testId) {
        return pictureTests != null ? pictureTests.contains(testId) : pictures;
    }

    /** Minecraft version of this target, such as 26.1.2. */
    String minecraftVersion() {
        return target.substring(target.indexOf(':') + 1);
    }

    String loader() {
        return target.substring(0, target.indexOf(':'));
    }
}
