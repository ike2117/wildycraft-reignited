package io.github.ike2117.wildycraft.config;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Properties;

/**
 * The general options of the 1.7.10 Forge configuration file, kept in {@code config/wildycraft.properties} without a
 * configuration library. Only the options of ported features are listed; values already in the file are preserved and
 * missing ones are added with their 1.7.10 defaults.
 */
public final class WildycraftConfig {
    static final String FILE_NAME = "wildycraft.properties";

    /** Read and saved like 1.7.10, which never used the value; see Wildycraft.java#L707. */
    static final String USE_VANILLA_BALANCE_MODE = "useVanillaBalanceMode";
    /** Enables the health boost of worn Wildycraft armor; see Wildycraft.java#L718. */
    static final String ENABLE_HEALTH_BOOSTS = "EnableHealthBoosts";
    /** Replaces the 9-cobblestone Dense Cobblestone recipe with 8 cobblestone + iron ingot; see Wildycraft.java#L722. */
    static final String ENABLE_ALTERNATE_COBBLE_RECIPE = "EnableAlternateCobbleRecipe";
    /** Enables crafting 1 Astral Rune from 8 stone + quartz; see Wildycraft.java#L726. */
    static final String USE_QUARTZ_RECIPE = "useQuartzRecipe";
    /** Enables crafting the Sapphire Amulet (us) and Sapphire Ring from lapis lazuli; see Wildycraft.java#L708. */
    static final String USE_LAPIS_RECIPE = "useLapisRecipe";

    private static volatile Values values;

    private WildycraftConfig() {
    }

    /** Loads the configuration file, creating or completing it with defaults. */
    public static synchronized void load() {
        values = load(PlatformServices.INSTANCE.configDir().resolve(FILE_NAME));
    }

    public static boolean useVanillaBalanceMode() {
        return get().useVanillaBalanceMode();
    }

    public static boolean enableHealthBoosts() {
        return get().enableHealthBoosts();
    }

    public static boolean enableAlternateCobbleRecipe() {
        return get().enableAlternateCobbleRecipe();
    }

    public static boolean useQuartzRecipe() {
        return get().useQuartzRecipe();
    }

    public static boolean useLapisRecipe() {
        return get().useLapisRecipe();
    }

    public static boolean enableRunescapeSleeping() {
        return get().sleeping();
    }

    public static boolean enableRunescapeSpawning() {
        return get().spawning();
    }

    public static boolean useCustomSeed() {
        return get().useCustomSeed();
    }

    public static long customSeed() {
        String seed = get().seed();
        try {
            return Long.parseLong(seed.trim());
        } catch (NumberFormatException ignored) {
            return seed.hashCode();
        }
    }

    private static Values get() {
        Values current = values;
        if (current == null) {
            load();
            current = values;
        }
        return current;
    }

    static Values load(Path file) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (NoSuchFileException e) {
            // First launch. Write the defaults below.
        } catch (IOException | IllegalArgumentException e) {
            // Properties.load can fail after reading only part of a file. Never write that partial state back.
            WildycraftMod.LOGGER.warn("Could not read {}; using defaults and leaving the file unchanged", file, e);
            return new Values(false, true, false, false, false, true, true, false, "Runescape");
        }
        boolean changed = setDefault(properties, USE_VANILLA_BALANCE_MODE, false);
        changed |= setDefault(properties, ENABLE_HEALTH_BOOSTS, true);
        changed |= setDefault(properties, ENABLE_ALTERNATE_COBBLE_RECIPE, false);
        changed |= setDefault(properties, USE_QUARTZ_RECIPE, false);
        changed |= setDefault(properties, USE_LAPIS_RECIPE, false);
        changed |= setDefault(properties, "EnableRunescapeSleeping", true);
        changed |= setDefault(properties, "EnableRunescapeSpawning", true);
        changed |= setDefault(properties, "UseCustomSeed", false);
        changed |= properties.putIfAbsent("Seed", "Runescape") == null;
        if (changed) {
            try {
                Files.createDirectories(file.toAbsolutePath().getParent());
                try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                    properties.store(writer, "WildyCraft Reignited general options");
                }
            } catch (IOException e) {
                WildycraftMod.LOGGER.warn("Could not save {}", file, e);
            }
        }
        return new Values(
                parseBoolean(properties, USE_VANILLA_BALANCE_MODE, false),
                parseBoolean(properties, ENABLE_HEALTH_BOOSTS, true),
                parseBoolean(properties, ENABLE_ALTERNATE_COBBLE_RECIPE, false),
                parseBoolean(properties, USE_QUARTZ_RECIPE, false),
                parseBoolean(properties, USE_LAPIS_RECIPE, false),
                parseBoolean(properties, "EnableRunescapeSleeping", true),
                parseBoolean(properties, "EnableRunescapeSpawning", true),
                parseBoolean(properties, "UseCustomSeed", false),
                properties.getProperty("Seed")
        );
    }

    /** Like Forge's {@code Property.getBoolean}: anything but true or false reads as the default. */
    private static boolean parseBoolean(Properties properties, String key, boolean defaultValue) {
        String value = properties.getProperty(key, "").trim();
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        return defaultValue;
    }

    private static boolean setDefault(Properties properties, String key, boolean defaultValue) {
        if (properties.getProperty(key) != null) {
            return false;
        }
        properties.setProperty(key, Boolean.toString(defaultValue));
        return true;
    }

    record Values(boolean useVanillaBalanceMode, boolean enableHealthBoosts,
                  boolean enableAlternateCobbleRecipe, boolean useQuartzRecipe, boolean useLapisRecipe,
                  boolean sleeping, boolean spawning, boolean useCustomSeed, String seed) {
    }
}
