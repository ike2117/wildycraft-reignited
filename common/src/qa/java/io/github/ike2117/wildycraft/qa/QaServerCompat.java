package io.github.ike2117.wildycraft.qa;

import java.io.File;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biome;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;
*///?}

/**
 * Server-safe Minecraft APIs that differ between the supported Minecraft versions. Must never import client classes.
 */
final class QaServerCompat {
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

    private QaServerCompat() {
    }

    /** The /gamerule name of a rule known by its pre-26.1 name. */
    static String gameRule(String name) {
        //? if >=26.1 {
        if (name.equals("keepInventory")) {
            return "keep_inventory";
        }
        String renamed = GAME_RULES.get(name);
        if (renamed == null) {
            throw new IllegalArgumentException("No 26.1 name for game rule " + name);
        }
        return renamed;
        //?} else {
        /*return name;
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

    /** A key's name without its namespace. */
    static String path(ResourceKey<?> key) {
        //? if >=26.1 {
        return key.identifier().getPath();
        //?} else {
        /*return key.location().getPath();
        *///?}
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

    /** The server's working directory across versions. */
    static File serverDirectory(MinecraftServer server) {
        //? if >=1.21 {
        return server.getServerDirectory().toFile();
        //?} else {
        /*return server.getServerDirectory();
        *///?}
    }
}
