package io.github.ike2117.wildycraft.equipment;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The settings file {@code config/wildycraft/scythe_targets.json}, which sets the size of single mobs and the limits
 * for all others. One instance per server, used on its thread only. A file with errors in it is never overwritten.
 */
public final class ScytheTargetOverrides {
    public static final int MAX_OVERRIDES = 4096;
    private static final long MAX_FILE_BYTES = 1 << 20;
    private static final String FILE = "scythe_targets.json";
    private static final String BOSSES = "includeConventionBosses";
    private static final String THRESHOLDS = "thresholds";
    private static final String OVERRIDES = "overrides";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** What came of a change to the file. */
    public enum Change { SAVED, NOT_SET, FAILED }

    private final Path path;
    private ScytheTargetRules rules = ScytheTargetRules.DEFAULT;

    private ScytheTargetOverrides(Path path) {
        this.path = path;
    }

    /** For {@code MinecraftServerMixin}; everything else uses {@link #of}. */
    public static ScytheTargetOverrides create() {
        return new ScytheTargetOverrides(file());
    }

    public static Path file() {
        return Platform.getConfigFolder().resolve(WildycraftMod.MOD_ID).resolve(FILE);
    }

    /** Reads the file whenever a server starts. */
    public static void register() {
        LifecycleEvent.SERVER_STARTING.register(server -> of(server).reload());
    }

    public static ScytheTargetOverrides of(MinecraftServer server) {
        return ((ScytheOverrideHolder) server).wildycraft$getScytheOverrides();
    }

    public ScytheTargetRules rules() {
        return rules;
    }

    /** Reads the file again, or goes back to the defaults if there is none. False, changing nothing, if it is broken. */
    public boolean reload() {
        JsonObject root = read();
        if (root == null) {
            return false;
        }
        rules = parse(root);
        return true;
    }

    /** Sets the size of a mob and saves it. Edits made to the file since the last reload are kept, and take effect. */
    public Change set(EntityType<?> type, ScytheSize size) {
        JsonObject root = read();
        JsonObject overrides = root == null ? null : overrides(root);
        if (overrides == null) {
            return Change.FAILED;
        }
        removeAll(overrides, type);
        if (overrides.size() >= MAX_OVERRIDES) {
            WildycraftMod.LOGGER.error("{} already has the most overrides it can hold, {}", path, MAX_OVERRIDES);
            return Change.FAILED;
        }
        overrides.addProperty(ServerCompat.entityId(type), size.serializedName());
        return save(root);
    }

    /** Removes the size set for a mob, so its tags and hitbox decide again. */
    public Change clear(EntityType<?> type) {
        JsonObject root = read();
        JsonObject overrides = root == null ? null : overrides(root);
        if (overrides == null) {
            return Change.FAILED;
        }
        return removeAll(overrides, type) ? save(root) : Change.NOT_SET;
    }

    // ---- File ----

    /** The file's contents, the defaults if there is no file, or null (after logging why) if it cannot be used. */
    @Nullable
    private JsonObject read() {
        if (!Files.exists(path)) {
            return defaults();
        }
        try {
            if (Files.size(path) > MAX_FILE_BYTES) {
                WildycraftMod.LOGGER.error("{} is larger than {} bytes; not reading it", path, MAX_FILE_BYTES);
                return null;
            }
            JsonElement root = JsonParser.parseString(Files.readString(path));
            if (root.isJsonObject()) {
                return root.getAsJsonObject();
            }
            WildycraftMod.LOGGER.error("{} does not hold a JSON object", path);
        } catch (JsonParseException e) {
            // A typo in the file: where it is helps, a stack trace does not.
            String reason = String.valueOf(e.getMessage()).lines().findFirst().orElse("");
            WildycraftMod.LOGGER.error("Could not read {}: {}", path, reason);
        } catch (IOException e) {
            WildycraftMod.LOGGER.error("Could not read {}", path, e);
        }
        return null;
    }

    private Change save(JsonObject root) {
        Path temporary = path.resolveSibling(FILE + ".tmp");
        try {
            Files.createDirectories(Objects.requireNonNull(path.getParent()));
            Files.writeString(temporary, GSON.toJson(root) + "\n");
            replace(temporary);
        } catch (IOException e) {
            WildycraftMod.LOGGER.error("Could not save {}", path, e);
            discard(temporary);
            return Change.FAILED;
        }
        rules = parse(root);
        return Change.SAVED;
    }

    private static void discard(Path temporary) {
        try {
            Files.deleteIfExists(temporary);
        } catch (IOException e) {
            WildycraftMod.LOGGER.warn("Could not delete {}", temporary, e);
        }
    }

    /** In one step where the file system can, so a crash leaves either the old file or the new one. */
    private void replace(Path temporary) throws IOException {
        try {
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            WildycraftMod.LOGGER.debug("No atomic move for {}", path, e);
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** A new file spells out every setting, so there is something to edit. */
    private static JsonObject defaults() {
        ScytheTargetRules.Thresholds limits = ScytheTargetRules.Thresholds.DEFAULT;
        JsonObject thresholds = new JsonObject();
        thresholds.addProperty("mediumVolume", limits.mediumVolume());
        thresholds.addProperty("mediumMinWidth", limits.mediumMinWidth());
        thresholds.addProperty("largeVolume", limits.largeVolume());
        thresholds.addProperty("largeMinWidth", limits.largeMinWidth());
        JsonObject root = new JsonObject();
        root.addProperty(BOSSES, true);
        root.add(THRESHOLDS, thresholds);
        root.add(OVERRIDES, new JsonObject());
        return root;
    }

    /** The overrides to edit, added if missing; null (after logging) if something else is in their place. */
    @Nullable
    private JsonObject overrides(JsonObject root) {
        if (!root.has(OVERRIDES)) {
            root.add(OVERRIDES, new JsonObject());
        }
        JsonElement overrides = root.get(OVERRIDES);
        if (overrides.isJsonObject()) {
            return overrides.getAsJsonObject();
        }
        WildycraftMod.LOGGER.error("\"{}\" in {} is not a JSON object", OVERRIDES, path);
        return null;
    }

    /** Removes every spelling of a mob's id ("pig" and "minecraft:pig"); true if there was one. */
    private static boolean removeAll(JsonObject overrides, EntityType<?> type) {
        String id = ServerCompat.entityId(type);
        return overrides.keySet().removeIf(key -> id.equals(ServerCompat.normalizedId(key)));
    }

    // ---- Settings. A bad value is reported and skipped; the rest of the file still counts. ----

    /** Counts what is wrong with a file, but keeps the text of only the first few. */
    private static final class Problems {
        private static final int MAX_KEPT = 16;
        private static final int MAX_LENGTH = 160;
        private final List<String> first = new ArrayList<>(MAX_KEPT);
        private int count;

        void add(String name, String problem) {
            count++;
            if (first.size() < MAX_KEPT) {
                String shown = name.length() > MAX_LENGTH ? name.substring(0, MAX_LENGTH) + "..." : name;
                first.add(shown + problem);
            }
        }
    }

    private ScytheTargetRules parse(JsonObject root) {
        Problems problems = new Problems();
        JsonElement bosses = root.get(BOSSES);
        boolean bossesLarge = true;
        if (bosses != null && bosses.isJsonPrimitive() && bosses.getAsJsonPrimitive().isBoolean()) {
            bossesLarge = bosses.getAsBoolean();
        } else if (bosses != null) {
            problems.add(BOSSES, " is not true or false");
        }
        Map<String, ScytheSize> listed = listed(section(root, OVERRIDES, problems), problems);
        Map<EntityType<?>, ScytheSize> sizes = new IdentityHashMap<>();
        listed.forEach((id, size) -> {
            EntityType<?> type = ServerCompat.entityType(id);
            if (type == null) {
                problems.add(id, " is no mob in this game (kept)");
            } else {
                sizes.put(type, size);
            }
        });
        ScytheTargetRules.Thresholds thresholds = thresholds(section(root, THRESHOLDS, problems), problems);
        if (problems.count > 0) {
            WildycraftMod.LOGGER.warn("{} problems in {}, first ones: {}", problems.count, path,
                    String.join("; ", problems.first));
        }
        return new ScytheTargetRules(Collections.unmodifiableMap(sizes), Collections.unmodifiableMap(listed),
                thresholds, bossesLarge);
    }

    private static JsonObject section(JsonObject root, String name, Problems problems) {
        JsonElement section = root.get(name);
        if (section != null && section.isJsonObject()) {
            return section.getAsJsonObject();
        }
        if (section != null) {
            problems.add(name, " is not a JSON object");
        }
        return new JsonObject();
    }

    private static Map<String, ScytheSize> listed(JsonObject overrides, Problems problems) {
        Map<String, ScytheSize> listed = new TreeMap<>();
        int read = 0;
        for (Map.Entry<String, JsonElement> entry : overrides.entrySet()) {
            if (read++ >= MAX_OVERRIDES) {
                problems.add(OVERRIDES, " has too many entries; only the first " + MAX_OVERRIDES + " count");
                break;
            }
            String id = ServerCompat.normalizedId(entry.getKey());
            JsonElement value = entry.getValue();
            ScytheSize size = value.isJsonPrimitive() ? ScytheSize.byName(value.getAsString()) : null;
            if (id == null || size == null) {
                problems.add(entry.getKey(), " is not an entity id with small, medium or large");
            } else {
                listed.put(id, size);
            }
        }
        return listed;
    }

    private static ScytheTargetRules.Thresholds thresholds(JsonObject section, Problems problems) {
        ScytheTargetRules.Thresholds normal = ScytheTargetRules.Thresholds.DEFAULT;
        ScytheTargetRules.Thresholds read = new ScytheTargetRules.Thresholds(
                limit(section, "mediumVolume", normal.mediumVolume(), problems),
                limit(section, "mediumMinWidth", normal.mediumMinWidth(), problems),
                limit(section, "largeVolume", normal.largeVolume(), problems),
                limit(section, "largeMinWidth", normal.largeMinWidth(), problems));
        if (read.largeVolume() < read.mediumVolume() || read.largeMinWidth() < read.mediumMinWidth()) {
            problems.add(THRESHOLDS, " has large limits below the medium ones; using the default limits");
            return normal;
        }
        return read;
    }

    private static float limit(JsonObject section, String name, float normal, Problems problems) {
        JsonElement value = section.get(name);
        if (value == null) {
            return normal;
        }
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            float number = value.getAsFloat();
            if (Float.isFinite(number) && number > 0.0F) {
                return number;
            }
        }
        problems.add(name, " is not a number above 0; using " + normal);
        return normal;
    }
}
