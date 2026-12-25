package io.github.ike2117.wildycraft.equipment;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The settings file {@code config/wildycraft/equipment.json}. Like {@link ScytheSettings}, it is read once, as the armor
 * is registered, because the bonus is part of the items: a change needs a restart. Each side reads its own file, the
 * server's decides the damage, and a client's only what its tooltips say. A file with errors in it is never overwritten.
 */
public final class EquipmentSettings {
    public static final double DEFAULT_ARMOR_DAMAGE_SCALE = 1.0;
    public static final double MIN_ARMOR_DAMAGE_SCALE = 0.0;
    public static final double MAX_ARMOR_DAMAGE_SCALE = 10.0;
    private static final long MAX_FILE_BYTES = 1 << 16;
    private static final String ARMOR_DAMAGE_SCALE = "armorDamageScale";

    private EquipmentSettings() {
    }

    public static Path file() {
        return Platform.getConfigFolder().resolve(WildycraftMod.MOD_ID).resolve("equipment.json");
    }

    /** What the armor's melee damage is multiplied by, from the file, which is written with the default if there is none. */
    static double armorDamageScale() {
        Path path = file();
        if (!Files.exists(path)) {
            write(path);
        }
        return read(path);
    }

    /** The scale a file asks for, or the default (after logging why) if it has none that can be used. */
    public static double read(Path path) {
        return read(path, WildycraftMod.LOGGER::error);
    }

    /** The same, telling {@code problems} instead of the log why the file cannot be used. */
    public static double read(Path path, Consumer<String> problems) {
        if (!Files.exists(path)) {
            return DEFAULT_ARMOR_DAMAGE_SCALE;
        }
        try {
            if (Files.size(path) > MAX_FILE_BYTES) {
                problems.accept(path + " is larger than " + MAX_FILE_BYTES + " bytes; not reading it");
                return DEFAULT_ARMOR_DAMAGE_SCALE;
            }
            JsonElement root = JsonParser.parseString(Files.readString(path));
            if (root.isJsonObject()) {
                return scale(path, root.getAsJsonObject().get(ARMOR_DAMAGE_SCALE), problems);
            }
            problems.accept(path + " does not hold a JSON object");
        } catch (JsonParseException e) {
            // A typo in the file: where it is helps, the rest of the message does not.
            problems.accept("Could not read " + path + ": " + String.valueOf(e.getMessage()).lines().findFirst().orElse(""));
        } catch (IOException e) {
            problems.accept("Could not read " + path + ": " + e);
        }
        return DEFAULT_ARMOR_DAMAGE_SCALE;
    }

    private static double scale(Path path, JsonElement value, Consumer<String> problems) {
        if (value == null) {
            return DEFAULT_ARMOR_DAMAGE_SCALE;
        }
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            // A number too large for a double is infinite here, so out of range.
            double scale = value.getAsDouble();
            if (scale >= MIN_ARMOR_DAMAGE_SCALE && scale <= MAX_ARMOR_DAMAGE_SCALE) {
                return scale;
            }
        }
        problems.accept("\"" + ARMOR_DAMAGE_SCALE + "\" in " + path + " is not a number from " + MIN_ARMOR_DAMAGE_SCALE
                + " to " + MAX_ARMOR_DAMAGE_SCALE + "; using " + DEFAULT_ARMOR_DAMAGE_SCALE);
        return DEFAULT_ARMOR_DAMAGE_SCALE;
    }

    private static void write(Path path) {
        JsonObject root = new JsonObject();
        root.addProperty(ARMOR_DAMAGE_SCALE, DEFAULT_ARMOR_DAMAGE_SCALE);
        try {
            Files.createDirectories(Objects.requireNonNull(path.getParent()));
            Files.writeString(path, root + "\n");
        } catch (IOException e) {
            WildycraftMod.LOGGER.error("Could not save {}", path, e);
        }
    }
}
