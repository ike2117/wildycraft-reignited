package io.github.ike2117.wildycraft.qa;

import dev.architectury.platform.Platform;
import java.io.File;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
//? if >=26.1 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.lwjgl.glfw.GLFW;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.GameRules;
*///?}
//? if <1.21 {
/*import java.util.concurrent.atomic.AtomicLong;
*///?}
//? if <1.21 {
/*import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
*///?} elif <26.1 {
/*import net.minecraft.client.gui.screens.GenericMessageScreen;
*///?}

/** The few client APIs the harness needs that differ between the supported Minecraft versions. */
final class QaCompat {
    /** Game rules renamed to snake_case ids in 26.1. */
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

    /** The agent's switch, in the bootstrap class loader, which this code is not compiled against. */
    private static final Field SKIP_FRAME = skipFrameField();

    private QaCompat() {
    }

    private static Field skipFrameField() {
        try {
            return Class.forName("io.github.ike2117.wildycraft.qa.bootstrap.QaBridge", true, null).getField("skipFrame");
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Runs {@code reaction} for every equipment change of an entity on the server, from the loader's own event, which this
     * code is not compiled against. Returns what ends that.
     */
    static Runnable onEquipmentChange(Runnable reaction) throws ReflectiveOperationException {
        return listen("living.LivingEquipmentChangeEvent", posted -> reaction.run());
    }

    /** Lets no new entity into any world, as mods that protect places do, until what this returns is run. */
    static Runnable forbidEntities() throws ReflectiveOperationException {
        return listen("EntityJoinLevelEvent", posted -> {
            try {
                posted.getClass().getMethod("setCanceled", boolean.class).invoke(posted, true);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Listens to one of the loader's events about entities. */
    private static Runnable listen(String name, Consumer<Object> listener) throws ReflectiveOperationException {
        String loader;
        String bus;
        if (Platform.isModLoaded("neoforge")) {
            loader = "net.neoforged.neoforge.common.NeoForge";
            bus = "net.neoforged.bus.api.";
        } else if (Platform.isModLoaded("forge")) {
            loader = "net.minecraftforge.common.MinecraftForge";
            bus = "net.minecraftforge.eventbus.api.";
        } else {
            throw new IllegalStateException("neither Forge nor NeoForge is loaded");
        }
        Object events = Class.forName(loader).getField("EVENT_BUS").get(null);
        Class<?> api = Class.forName(bus + "IEventBus");
        Class<?> priority = Class.forName(bus + "EventPriority");
        Class<?> event = Class.forName(loader.substring(0, loader.indexOf("common.")) + "event.entity." + name);
        api.getMethod("addListener", priority, boolean.class, Class.class, Consumer.class)
                .invoke(events, priority.getField("NORMAL").get(null), false, event, listener);
        return () -> {
            try {
                api.getMethod("unregister", Object.class).invoke(events, listener);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    /** Starts creating a new flat, peaceful, creative world with cheats. */
    static void createFlatWorld(Minecraft mc, String name, long seed) {
        WorldOptions options = new WorldOptions(seed, true, false);
        //? if >=26.1 {
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options,
                registries -> WorldPresets.createFlatWorldDimensions(registries).replaceOverworldGenerator(registries, withoutVillages(
                        registries.lookupOrThrow(Registries.BIOME), registries.lookupOrThrow(Registries.STRUCTURE_SET),
                        registries.lookupOrThrow(Registries.PLACED_FEATURE))), new TitleScreen());
        //?} elif >=1.21 {
        /*LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options, registries -> registries
                .registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                .replaceOverworldGenerator(registries, withoutVillages(registries.registryOrThrow(Registries.BIOME).asLookup(),
                        registries.registryOrThrow(Registries.STRUCTURE_SET).asLookup(),
                        registries.registryOrThrow(Registries.PLACED_FEATURE).asLookup())), new TitleScreen());
        *///?} else {
        /*LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options, registries -> registries
                .registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                .replaceOverworldGenerator(registries, withoutVillages(registries.registryOrThrow(Registries.BIOME).asLookup(),
                        registries.registryOrThrow(Registries.STRUCTURE_SET).asLookup(),
                        registries.registryOrThrow(Registries.PLACED_FEATURE).asLookup())));
        *///?}
    }

    /** Gielinor has structures, so the test world does. But none belong beside the arena. */
    private static FlatLevelSource withoutVillages(HolderGetter<Biome> biomes, HolderGetter<StructureSet> structures, HolderGetter<PlacedFeature> features) {
        FlatLevelGeneratorSettings usual = FlatLevelGeneratorSettings.getDefault(biomes, structures, features);
        return new FlatLevelSource(usual.withBiomeAndLayers(usual.getLayersInfo(), Optional.of(HolderSet.direct()), usual.getBiome()));
    }

    /** Saves and leaves the single-player world for the title screen, as the pause menu does. */
    static void leaveWorld(Minecraft mc) {
        //? if >=26.1 {
        mc.disconnectFromWorld(Component.translatable("menu.savingLevel"));
        //?} elif >=1.21 {
        /*mc.level.disconnect();
        mc.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
        mc.setScreen(new TitleScreen());
        *///?} else {
        /*mc.level.disconnect();
        mc.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
        mc.setScreen(new TitleScreen());
        *///?}
    }

    /** Opens an existing single-player world by its folder name, as the world list does. */
    static void openWorld(Minecraft mc, String name) {
        //? if >=1.21 {
        mc.createWorldOpenFlows().openWorld(name, () -> mc.setScreen(new TitleScreen()));
        //?} else {
        /*mc.createWorldOpenFlows().loadLevel(new TitleScreen(), name);
        *///?}
    }

    /** Goes on past the warning about experimental settings, if the game shows it. */
    static boolean acceptExperimentalWorld(Minecraft mc) {
        if (mc.screen == null || !mc.screen.getTitle().getString().contains("Experimental Settings")) {
            return false;
        }
        for (GuiEventListener child : List.copyOf(mc.screen.children())) {
            if (child instanceof AbstractButton button && List.of("I know what I'm doing!", "Proceed", "Yes")
                    .contains(button.getMessage().getString())) {
                //? if >=26.1 {
                button.onPress(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0));
                //?} else {
                /*button.onPress();
                *///?}
                return true;
            }
        }
        throw new IllegalStateException("no button to go on with in " + mc.screen);
    }

    /** A container slot click, sent to the server like a real mouse click. */
    static void click(Minecraft mc, int containerId, int slot, int button, boolean quickMove) {
        //? if >=26.1 {
        mc.gameMode.handleContainerInput(containerId, slot, button,
                quickMove ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP, mc.player);
        //?} else {
        /*mc.gameMode.handleInventoryMouseClick(containerId, slot, button,
                quickMove ? ClickType.QUICK_MOVE : ClickType.PICKUP, mc.player);
        *///?}
    }

    /** Whether every part of the world in view that has blocks is ready to be drawn, as far as the game has found them. */
    static boolean allSectionsRendered(Minecraft mc) {
        //? if >=1.21 {
        return mc.levelRenderer.hasRenderedAllSections();
        //?} else {
        /*return mc.levelRenderer.hasRenderedAllChunks();
        *///?}
    }

    /**
     * Whether no search for the parts of the world in view is due or going on. The game does that on another thread. Where
     * a chunk's neighbours are missing, 1.20.1 gives up and searches again after half a second of real time, in which a
     * test can let hundreds of ticks pass.
     */
    static boolean allSectionsFound(Minecraft mc) {
        try {
            //? if >=1.21 {
            Object search = QaReflect.get(mc.levelRenderer, "sectionOcclusionGraph");
            boolean due = (boolean) QaReflect.get(search, "needsFullUpdate");
            Object task = QaReflect.get(search, "fullUpdateTask");
            //?} else {
            /*Object search = mc.levelRenderer;
            boolean due = (boolean) QaReflect.get(search, "needsFullRenderChunkUpdate")
                    || ((AtomicLong) QaReflect.get(search, "nextFullUpdateMillis")).get() != 0;
            Object task = QaReflect.get(search, "lastFullRenderChunkUpdate");
            *///?}
            return !due && (task == null || ((Future<?>) task).isDone());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The kinds of mob that a biome lists. */
    static List<EntityType<?>> spawns(Biome biome, MobCategory category) {
        //? if >=26.1 {
        return biome.getMobSettings().getMobs(category).unwrap().stream()
                .<EntityType<?>>map(entry -> entry.value().type()).toList();
        //?} else {
        /*return biome.getMobSettings().getMobs(category).unwrap().stream().<EntityType<?>>map(entry -> entry.type).toList();
        *///?}
    }

    /** Whether a mob's own rules let it appear at a place in a new or an existing chunk. */
    static boolean maySpawn(EntityType<?> type, ServerLevel level, BlockPos place, RandomSource random) {
        //? if >=26.1 {
        return SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.NATURAL, place, random);
        //?} else {
        /*return SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, place, random);
        *///?}
    }

    static void clearToasts(Minecraft mc) {
        //? if >=26.1 {
        mc.getToastManager().clear();
        //?} else {
        /*mc.getToasts().clear();
        *///?}
    }

    /** Saves the last rendered frame as {@code <dir>/screenshots/<file>}; {@code done} runs once it is written. */
    static void screenshot(Minecraft mc, File dir, String file, Consumer<Component> done) {
        //? if >=26.1 {
        Screenshot.grab(dir, file, mc.getMainRenderTarget(), 1, done);
        //?} else {
        /*Screenshot.grab(dir, file, mc.getMainRenderTarget(), done);
        *///?}
    }

    /**
     * Whether the frame that is about to begin runs its ticks but is not drawn. The agent leaves out 26.1's whole
     * renderFrame; older versions have a switch for the drawing, and the agent leaves out the copy to the window.
     */
    static void skipFrame(Minecraft mc, boolean skip) {
        try {
            SKIP_FRAME.setBoolean(null, skip);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        //? if <26.1 {
        /*mc.noRender = skip;
        *///?}
        if (skip && mc.level != null) {
            uploadSections(mc);
        }
    }

    /**
     * Does what a drawn frame does first: hands the finished parts of the world to the graphics driver. Before 26.1, a few of
     * them wait for that at a time and hold up all others.
     */
    private static void uploadSections(Minecraft mc) {
        //? if <1.21 {
        /*mc.levelRenderer.getChunkRenderDispatcher().uploadAllPendingUploads();
        *///?} elif <26.1 {
        /*mc.levelRenderer.getSectionRenderDispatcher().uploadAllPendingUploads();
        *///?}
    }

    /** The key of something in a registry. */
    static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String namespace, String name) {
        //? if >=26.1 {
        return ResourceKey.create(registry, Identifier.fromNamespaceAndPath(namespace, name));
        //?} elif >=1.21 {
        /*return ResourceKey.create(registry, ResourceLocation.fromNamespaceAndPath(namespace, name));
        *///?} else {
        /*return ResourceKey.create(registry, new ResourceLocation(namespace, name));
        *///?}
    }

    /** The name of a tag. */
    static String id(TagKey<?> tag) {
        return tag.location().toString();
    }

    /** A key's name without its namespace. */
    static String path(ResourceKey<?> key) {
        //? if >=26.1 {
        return key.identifier().getPath();
        //?} else {
        /*return key.location().getPath();
        *///?}
    }

    /** What is on a banner from its base up, each as "pattern/color". */
    static List<String> patterns(BannerBlockEntity banner) {
        //? if >=1.21 {
        return banner.getPatterns().layers().stream().map(layer -> layer.pattern().unwrapKey().map(QaCompat::path).orElse("?") + "/"
                + layer.color().getName()).toList();
        //?} else {
        /*// The first one is the cloth itself.
        return banner.getPatterns().stream().skip(1).map(layer -> layer.getFirst().unwrapKey().map(QaCompat::path).orElse("?") + "/"
                + layer.getSecond().getName()).toList();
        *///?}
    }

    /** The loot that a chest will have once somebody opens it, or an empty text if it has been opened or never had any. */
    static String lootTable(RandomizableContainerBlockEntity chest) throws ReflectiveOperationException {
        //? if >=26.1 {
        return chest.getLootTable() == null ? "" : chest.getLootTable().identifier().toString();
        //?} elif >=1.21 {
        /*return chest.getLootTable() == null ? "" : chest.getLootTable().location().toString();
        *///?} else {
        /*Object table = QaReflect.get(chest, "lootTable");
        return table == null ? "" : table.toString();
        *///?}
    }

    /** The /gamerule name of a rule known by its pre-26.1 name. */
    static String gameRule(String name) {
        //? if >=26.1 {
        if (name.equals("keepInventory")) return "keep_inventory";
        String renamed = GAME_RULES.get(name);
        if (renamed == null) {
            throw new IllegalArgumentException("No 26.1 name for game rule " + name);
        }
        return renamed;
        //?} else {
        /*return name;
        *///?}
    }

    /** The /attribute id of a vanilla attribute; 1.21.2 dropped the generic. prefix. */
    static String attribute(String path) {
        //? if >=1.21.2 {
        return "minecraft:" + path;
        //?} else {
        /*return "minecraft:generic." + path;
        *///?}
    }

    /** A second entity, made from what the game would write to the world's files about this one. */
    static Entity reload(Entity entity) {
        //? if >=26.1 {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        QaContext.check(entity.save(output), entity + " is not saved");
        return EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), output.buildResult()), entity.level(),
                EntitySpawnReason.LOAD).orElseThrow();
        //?} else {
        /*CompoundTag saved = new CompoundTag();
        QaContext.check(entity.save(saved), entity + " is not saved");
        return EntityType.create(saved, entity.level()).orElseThrow();
        *///?}
    }

    /** Everything the game would write to the player's file now, as text. */
    static String save(ServerPlayer player) {
        //? if >=26.1 {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
        player.saveWithoutId(output);
        return output.buildResult().toString();
        //?} else {
        /*return player.saveWithoutId(new CompoundTag()).toString();
        *///?}
    }
}
