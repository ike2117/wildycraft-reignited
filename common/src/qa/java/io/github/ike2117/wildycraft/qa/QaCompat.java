package io.github.ike2117.wildycraft.qa;

import java.io.File;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** The client APIs the harness needs that tend to change between Minecraft versions. */
final class QaCompat {
    /** Short names tests use, mapped to the game rule ids. */
    private static final Map<String, String> GAME_RULES = Map.of(
            "doDaylightCycle", "advance_time",
            "doWeatherCycle", "advance_weather",
            "doMobSpawning", "spawn_mobs",
            "randomTickSpeed", "random_tick_speed",
            "naturalRegeneration", "natural_health_regeneration",
            "doTileDrops", "block_drops",
            "doPatrolSpawning", "spawn_patrols",
            "doTraderSpawning", "spawn_wandering_traders",
            "doInsomnia", "spawn_phantoms",
            "showDeathMessages", "show_death_messages");

    private QaCompat() {
    }

    /** Starts creating a new flat, peaceful, creative world with cheats. */
    static void createFlatWorld(Minecraft mc, String name, long seed) {
        WorldOptions options = new WorldOptions(seed, false, false);
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options, WorldPresets::createFlatWorldDimensions,
                new TitleScreen());
    }

    /** Saves and leaves the single-player world for the title screen, as the pause menu does. */
    static void leaveWorld(Minecraft mc) {
        mc.disconnectFromWorld(Component.translatable("menu.savingLevel"));
    }

    /** Opens an existing single-player world by its folder name, as the world list does. */
    static void openWorld(Minecraft mc, String name) {
        mc.createWorldOpenFlows().openWorld(name, () -> mc.setScreen(new TitleScreen()));
    }

    /** A container slot click, sent to the server like a real mouse click. */
    static void click(Minecraft mc, int containerId, int slot, int button, boolean quickMove) {
        mc.gameMode.handleContainerInput(containerId, slot, button,
                quickMove ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP, mc.player);
    }

    static void clearToasts(Minecraft mc) {
        mc.getToastManager().clear();
    }

    /** Saves the last rendered frame as {@code <dir>/screenshots/<file>}; {@code done} runs once it is written. */
    static void screenshot(Minecraft mc, File dir, String file, Consumer<Component> done) {
        Screenshot.grab(dir, file, mc.getMainRenderTarget(), 1, done);
    }

    /** The /gamerule name of a rule known by its short name. */
    static String gameRule(String name) {
        if (name.equals("keepInventory")) return "keep_inventory";
        String renamed = GAME_RULES.get(name);
        if (renamed == null) {
            throw new IllegalArgumentException("No id for game rule " + name);
        }
        return renamed;
    }
}
