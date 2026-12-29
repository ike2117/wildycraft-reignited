package io.github.ike2117.wildycraft.equipment;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ConfigFiles;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The settings file {@code config/wildycraft/scythe.json}. It is read once, as the scythe is registered, because the
 * damage is part of the item: a change needs a restart. Each side reads its own file, the server's decides the damage,
 * and a client's only what its tooltip says. A file with errors in it is never overwritten.
 */
public final class ScytheSettings {
    public static final int DEFAULT_ATTACK_DAMAGE = 90;
    /** The most that vanilla's attack damage attribute holds. */
    public static final int MAX_ATTACK_DAMAGE = 2048;
    private static final long MAX_FILE_BYTES = 1 << 16;
    private static final String ATTACK_DAMAGE = "attackDamage";

    private ScytheSettings() {
    }

    public static Path file() {
        return Platform.getConfigFolder().resolve(WildycraftMod.MOD_ID).resolve("scythe.json");
    }

    /** The scythe's attack damage from the file, which is written with the default first if there is none. */
    static int attackDamage() {
        Path path = file();
        if (!Files.exists(path)) {
            write(path);
        }
        return read(path);
    }

    /** The attack damage a file asks for, or the default (after logging why) if it has none that can be used. */
    public static int read(Path path) {
        return read(path, WildycraftMod.LOGGER::error);
    }

    /** The same, telling {@code problems} instead of the log why the file cannot be used. */
    public static int read(Path path, Consumer<String> problems) {
        if (!Files.exists(path)) {
            return DEFAULT_ATTACK_DAMAGE;
        }
        try {
            if (Files.size(path) > MAX_FILE_BYTES) {
                problems.accept(path + " is larger than " + MAX_FILE_BYTES + " bytes; not reading it");
                return DEFAULT_ATTACK_DAMAGE;
            }
            JsonElement root = JsonParser.parseString(Files.readString(path));
            if (root.isJsonObject()) {
                return attackDamage(path, root.getAsJsonObject().get(ATTACK_DAMAGE), problems);
            }
            problems.accept(path + " does not hold a JSON object");
        } catch (JsonParseException e) {
            // A typo in the file: where it is helps, a stack trace does not.
            String reason = String.valueOf(e.getMessage()).lines().findFirst().orElse("");
            problems.accept("Could not read " + path + ": " + reason);
        } catch (IOException e) {
            problems.accept("Could not read " + path + ": " + e);
        }
        return DEFAULT_ATTACK_DAMAGE;
    }

    private static int attackDamage(Path path, JsonElement value, Consumer<String> problems) {
        if (value == null) {
            return DEFAULT_ATTACK_DAMAGE;
        }
        if (isAttackDamage(value)) {
            return value.getAsBigDecimal().intValue();
        }
        problems.accept("\"" + ATTACK_DAMAGE + "\" in " + path + " is not a whole number from 1 to " + MAX_ATTACK_DAMAGE
                + "; using " + DEFAULT_ATTACK_DAMAGE);
        return DEFAULT_ATTACK_DAMAGE;
    }

    private static boolean isAttackDamage(JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            return false;
        }
        // Out of range as a double already, which also keeps numbers such as 1e999999 from the exact check.
        double rough = value.getAsDouble();
        if (!(rough >= 1.0 && rough <= MAX_ATTACK_DAMAGE)) {
            return false;
        }
        BigDecimal number = value.getAsBigDecimal();
        return number.compareTo(BigDecimal.ONE) >= 0 && number.compareTo(BigDecimal.valueOf(MAX_ATTACK_DAMAGE)) <= 0
                && number.stripTrailingZeros().scale() <= 0;
    }

    /** Saves {@code attackDamage} to the settings file without overwriting corrupt files. Returns false if rejected or failed. */
    public static boolean save(int attackDamage) {
        return save(file(), attackDamage, WildycraftMod.LOGGER::error);
    }

    /**
     * Saves {@code attackDamage} to {@code path}, keeping its other content. False, telling {@code problems} why and
     * changing nothing, if the damage is out of range or the file there has errors in it by now.
     */
    public static boolean save(Path path, int attackDamage, Consumer<String> problems) {
        if (attackDamage < 1 || attackDamage > MAX_ATTACK_DAMAGE) {
            problems.accept("Refusing to save out-of-range " + ATTACK_DAMAGE + " (" + attackDamage + ") to " + path);
            return false;
        }
        JsonObject root = ConfigFiles.readObjectOrNew(path, MAX_FILE_BYTES, problems);
        if (root == null) {
            return false;
        }
        JsonElement current = root.get(ATTACK_DAMAGE);
        if (current != null && !isAttackDamage(current)) {
            problems.accept("Refusing to overwrite the invalid \"" + ATTACK_DAMAGE + "\" in " + path);
            return false;
        }
        root.addProperty(ATTACK_DAMAGE, attackDamage);
        return ConfigFiles.writeAtomic(path, root + "\n", MAX_FILE_BYTES, problems);
    }

    private static void write(Path path) {
        JsonObject root = new JsonObject();
        root.addProperty(ATTACK_DAMAGE, DEFAULT_ATTACK_DAMAGE);
        try {
            Files.createDirectories(Objects.requireNonNull(path.getParent()));
            Files.writeString(path, root + "\n");
        } catch (IOException e) {
            WildycraftMod.LOGGER.error("Could not save {}", path, e);
        }
    }
}
