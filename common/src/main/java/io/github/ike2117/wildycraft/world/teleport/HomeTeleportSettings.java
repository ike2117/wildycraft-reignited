package io.github.ike2117.wildycraft.world.teleport;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The settings file {@code config/wildycraft/home_teleport.json}, read once as the game starts. Only the server's counts.
 * A file with errors in it is never overwritten.
 */
public final class HomeTeleportSettings {
    private static final long MAX_FILE_BYTES = 1 << 16;
    private static final String BARRED = "barredDimensions";

    private HomeTeleportSettings() {
    }

    public static Path file() {
        return Platform.getConfigFolder().resolve(WildycraftMod.MOD_ID).resolve("home_teleport.json");
    }

    /** The ids of the dimensions that the file bars. The file is written, with none in it, if there is none. */
    static Set<String> barredDimensions() {
        Path path = file();
        if (!Files.exists(path)) {
            write(path);
        }
        return read(path, WildycraftMod.LOGGER::error);
    }

    /** The dimensions a file bars, telling {@code problems} of whatever in it cannot be used. */
    public static Set<String> read(Path path, Consumer<String> problems) {
        if (!Files.exists(path)) {
            return Set.of();
        }
        try {
            if (Files.size(path) > MAX_FILE_BYTES) {
                problems.accept(path + " is larger than " + MAX_FILE_BYTES + " bytes; not reading it");
                return Set.of();
            }
            JsonElement root = JsonParser.parseString(Files.readString(path));
            if (root.isJsonObject()) {
                return dimensions(path, root.getAsJsonObject().get(BARRED), problems);
            }
            problems.accept(path + " does not hold a JSON object");
        } catch (JsonParseException e) {
            // A typo in the file: where it is helps, the rest of the message does not.
            problems.accept("Could not read " + path + ": " + String.valueOf(e.getMessage()).lines().findFirst().orElse(""));
        } catch (IOException e) {
            problems.accept("Could not read " + path + ": " + e);
        }
        return Set.of();
    }

    private static Set<String> dimensions(Path path, JsonElement list, Consumer<String> problems) {
        if (list == null) {
            return Set.of();
        }
        if (!list.isJsonArray()) {
            problems.accept("\"" + BARRED + "\" in " + path + " is not a list");
            return Set.of();
        }
        Set<String> ids = new LinkedHashSet<>();
        for (JsonElement entry : list.getAsJsonArray()) {
            boolean text = entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString();
            String id = text ? ServerCompat.normalizedId(entry.getAsString()) : null;
            if (id == null) {
                problems.accept("\"" + BARRED + "\" in " + path + " has " + entry + ", which is no dimension id; leaving it out");
            } else {
                ids.add(id);
            }
        }
        return Set.copyOf(ids);
    }

    private static void write(Path path) {
        JsonObject root = new JsonObject();
        root.add(BARRED, new JsonArray());
        try {
            Files.createDirectories(Objects.requireNonNull(path.getParent()));
            Files.writeString(path, root + "\n");
        } catch (IOException e) {
            WildycraftMod.LOGGER.error("Could not save {}", path, e);
        }
    }
}
