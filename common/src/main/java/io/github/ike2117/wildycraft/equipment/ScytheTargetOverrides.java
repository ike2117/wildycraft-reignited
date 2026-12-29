package io.github.ike2117.wildycraft.equipment;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ConfigFiles;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The settings file {@code config/wildycraft/scythe_targets.json}, which sets the size of single mobs and the limits
 * for all others. One instance per server, used on its thread only. A file with errors in it is never overwritten.
 * The settings screen changes the same file from the client's thread, so each change holds {@link #FILE_LOCK} from
 * reading the file to replacing it.
 */
public final class ScytheTargetOverrides {
    public static final int MAX_OVERRIDES = 4096;
    private static final long MAX_FILE_BYTES = 1 << 20;
    private static final Object FILE_LOCK = new Object();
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
        synchronized (FILE_LOCK) {
            JsonObject root = read();
            if (root == null) {
                return false;
            }
            rules = parse(root);
            return true;
        }
    }

    /**
     * The rules in {@code path}, or the defaults if there is no such file or it is broken. Tells {@code problems} what is
     * wrong with the settings that {@link #saveRules} changes; sizes set for unknown mobs are not among that.
     */
    public static ScytheTargetRules readFromDisk(Path path, Consumer<String> problems) {
        ScytheTargetOverrides loader = new ScytheTargetOverrides(Objects.requireNonNull(path, "path"));
        JsonObject root = loader.read(problems);
        if (root == null) {
            return ScytheTargetRules.DEFAULT;
        }
        settingProblems(root).forEach(problems);
        return loader.parse(root);
    }

    /**
     * Saves everything but the sizes of single mobs, which it keeps along with any other content. False, changing
     * nothing, if the limits make no sense or the file there has errors in it.
     */
    public static boolean saveRules(Path path, boolean bossesLarge, ScytheTargetRules.Thresholds thresholds,
            Consumer<String> problems) {
        Objects.requireNonNull(thresholds, "thresholds");
        if (!validThresholds(thresholds)) {
            problems.accept("Refusing to save " + thresholds + " to " + path);
            return false;
        }
        ScytheTargetOverrides editor = new ScytheTargetOverrides(Objects.requireNonNull(path, "path"));
        synchronized (FILE_LOCK) {
            return editor.changeRules(bossesLarge, thresholds, problems);
        }
    }

    private boolean changeRules(boolean bossesLarge, ScytheTargetRules.Thresholds thresholds, Consumer<String> problems) {
        JsonObject root = read(problems);
        if (root == null) {
            return false;
        }
        List<String> wrong = settingProblems(root);
        if (!wrong.isEmpty()) {
            problems.accept("Refusing to overwrite " + path + ", which has errors in it: " + String.join("; ", wrong));
            return false;
        }
        root.addProperty(BOSSES, bossesLarge);
        JsonObject limits = section(root, THRESHOLDS, new Problems());
        putThresholds(limits, thresholds);
        root.add(THRESHOLDS, limits);
        return save(root, problems) == Change.SAVED;
    }

    /** What is wrong with the settings other than the sizes of single mobs. */
    private static List<String> settingProblems(JsonObject root) {
        Problems problems = new Problems();
        bossesLarge(root, problems);
        section(root, OVERRIDES, problems);
        thresholds(section(root, THRESHOLDS, problems), problems);
        return problems.first;
    }

    private static boolean validThresholds(ScytheTargetRules.Thresholds limits) {
        return isLimit(limits.mediumVolume()) && isLimit(limits.mediumMinWidth())
                && isLimit(limits.largeVolume()) && isLimit(limits.largeMinWidth()) && limits.inOrder();
    }

    private static boolean isLimit(float number) {
        return Float.isFinite(number) && number > 0.0F;
    }

    /** Sets the size of a mob and saves it. Edits made to the file since the last reload are kept, and take effect. */
    public Change set(EntityType<?> type, ScytheSize size) {
        synchronized (FILE_LOCK) {
            return addOverride(type, size);
        }
    }

    private Change addOverride(EntityType<?> type, ScytheSize size) {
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
        return save(root, WildycraftMod.LOGGER::error);
    }

    /** Removes the size set for a mob, so its tags and hitbox decide again. */
    public Change clear(EntityType<?> type) {
        synchronized (FILE_LOCK) {
            return removeOverride(type);
        }
    }

    private Change removeOverride(EntityType<?> type) {
        JsonObject root = read();
        JsonObject overrides = root == null ? null : overrides(root);
        if (overrides == null) {
            return Change.FAILED;
        }
        return removeAll(overrides, type) ? save(root, WildycraftMod.LOGGER::error) : Change.NOT_SET;
    }

    // ---- File ----

    /** The file's contents, the defaults if there is no file, or null (after logging why) if it cannot be used. */
    @Nullable
    private JsonObject read() {
        return read(WildycraftMod.LOGGER::error);
    }

    @Nullable
    private JsonObject read(Consumer<String> problems) {
        return Files.exists(path) ? ConfigFiles.readObjectOrNew(path, MAX_FILE_BYTES, problems) : defaults();
    }

    private Change save(JsonObject root, Consumer<String> problems) {
        if (!ConfigFiles.writeAtomic(path, GSON.toJson(root) + "\n", MAX_FILE_BYTES, problems)) {
            return Change.FAILED;
        }
        rules = parse(root);
        return Change.SAVED;
    }

    /** A new file spells out every setting, so there is something to edit. */
    private static JsonObject defaults() {
        JsonObject thresholds = new JsonObject();
        putThresholds(thresholds, ScytheTargetRules.Thresholds.DEFAULT);
        JsonObject root = new JsonObject();
        root.addProperty(BOSSES, true);
        root.add(THRESHOLDS, thresholds);
        root.add(OVERRIDES, new JsonObject());
        return root;
    }

    private static void putThresholds(JsonObject section, ScytheTargetRules.Thresholds limits) {
        section.addProperty("mediumVolume", limits.mediumVolume());
        section.addProperty("mediumMinWidth", limits.mediumMinWidth());
        section.addProperty("largeVolume", limits.largeVolume());
        section.addProperty("largeMinWidth", limits.largeMinWidth());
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
        boolean bossesLarge = bossesLarge(root, problems);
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

    private static boolean bossesLarge(JsonObject root, Problems problems) {
        JsonElement bosses = root.get(BOSSES);
        if (bosses != null && bosses.isJsonPrimitive() && bosses.getAsJsonPrimitive().isBoolean()) {
            return bosses.getAsBoolean();
        }
        if (bosses != null) {
            problems.add(BOSSES, " is not true or false");
        }
        return true;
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
        if (!read.inOrder()) {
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
            if (isLimit(number)) {
                return number;
            }
        }
        problems.add(name, " is not a number above 0; using " + normal);
        return normal;
    }
}
