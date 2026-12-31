package io.github.ike2117.wildycraft.qa;

import java.io.File;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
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

    /** The same for a spawner. */
    static boolean maySpawnerSpawn(EntityType<?> type, ServerLevel level, BlockPos place, RandomSource random) {
        //? if >=26.1 {
        return SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.SPAWNER, place, random);
        //?} else {
        /*return SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.SPAWNER, place, random);
        *///?}
    }

    /** The id of the mob that a spawner makes, or an empty text. */
    static String spawnerMob(ServerLevel level, SpawnerBlockEntity spawner) {
        //? if >=26.1 {
        return spawner.getUpdateTag(level.registryAccess()).getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id", "");
        //?} elif >=1.21 {
        /*return spawner.getUpdateTag(level.registryAccess()).getCompound("SpawnData").getCompound("entity").getString("id");
        *///?} else {
        /*return spawner.getUpdateTag().getCompound("SpawnData").getCompound("entity").getString("id");
        *///?}
    }

    /** What /tag has put on an entity. */
    static java.util.Set<String> entityTags(Entity entity) {
        //? if >=26.1 {
        return entity.entityTags();
        //?} else {
        /*return entity.getTags();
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

    /** What is on a banner from its base up, each as "pattern/color". */
    static List<String> patterns(BannerBlockEntity banner) {
        //? if >=1.21 {
        return banner.getPatterns().layers().stream().map(layer -> layer.pattern().unwrapKey().map(QaServerCompat::path).orElse("?") + "/"
                + layer.color().getName()).toList();
        //?} else {
        /*// The first one is the cloth itself.
        return banner.getPatterns().stream().skip(1).map(layer -> layer.getFirst().unwrapKey().map(QaServerCompat::path).orElse("?") + "/"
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

    /** What an ordinary boat is made of, or an empty text for anything else. */
    static String boatWood(Entity entity) {
        //? if >=26.1 {
        return entity instanceof net.minecraft.world.entity.vehicle.boat.Boat boat ? path(BuiltInRegistries.ENTITY_TYPE.getResourceKey(boat.getType())
                .orElseThrow()).replace("_boat", "") : "";
        //?} else {
        /*return entity.getClass() == net.minecraft.world.entity.vehicle.Boat.class
                ? ((net.minecraft.world.entity.vehicle.Boat) entity).getVariant().getSerializedName() : "";
        *///?}
    }

    /** A chunk as one number, as the game's own lists of chunks have it. */
    static long chunk(int x, int z) {
        //? if >=26.1 {
        return ChunkPos.pack(x, z);
        //?} else {
        /*return ChunkPos.asLong(x, z);
        *///?}
    }

    /** Cuts off cells below {@code floor} for height queries that only care about water level and above. */
    static net.minecraft.world.level.LevelHeightAccessor fromY(net.minecraft.world.level.LevelHeightAccessor level, int floor) {
        //? if >=26.1 {
        int min = level.getMinY();
        //?} else {
        /*int min = level.getMinBuildHeight();
        *///?}
        int top = min + level.getHeight();
        int low = Math.max(min, floor);
        return low >= top ? level : net.minecraft.world.level.LevelHeightAccessor.create(low, top - low);
    }
}
