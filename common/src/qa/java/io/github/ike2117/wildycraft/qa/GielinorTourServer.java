package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Server-safe tour checks: mob spawning, region steps, and Karamja's crater lava lake. */
final class GielinorTourServer {
    /** How far around a stop, in blocks, mobs may look for a place to appear. */
    private static final int LIVES_WITHIN = 40;
    private static final int TRIES = 60;
    /** How far from the middle of Karamja's volcano its lava is counted. */
    private static final int CRATER = 80;
    /** Slimes need their own chunks far below the ground, and magma cubes and the like are not looked for on it. */
    private static final Set<String> UNDERGROUND = Set.of("minecraft:slime");

    static final GielinorBiome[] HEARTLAND = {
            GielinorBiome.MISTHALIN_PLAINS, GielinorBiome.MISTHALIN_WOODS, GielinorBiome.KANDARIN_WOODLANDS};
    static final GielinorBiome[] NORTH = {
            GielinorBiome.WILDERNESS, GielinorBiome.WILDERNESS_VOLCANIC, GielinorBiome.TROLL_COUNTRY,
            GielinorBiome.FREMENNIK_ICELANDS, GielinorBiome.FREMENNIK_PEAKS};
    static final GielinorBiome[] EAST = {
            GielinorBiome.MORYTANIA_SWAMP, GielinorBiome.MORYTANIA_FOREST, GielinorBiome.KHARIDIAN_DESERT,
            GielinorBiome.KHARIDIAN_OASIS};
    static final GielinorBiome[] ISLANDS = {
            GielinorBiome.KARAMJA_JUNGLE, GielinorBiome.TIRANNWN_FOREST, GielinorBiome.VARLAMORE_SAVANNAH,
            GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_VALLEY};

    private GielinorTourServer() {
    }

    static void heartland(QaServerContext q) {
        tour(q, HEARTLAND);
    }

    static void north(QaServerContext q) {
        tour(q, NORTH);
    }

    static void east(QaServerContext q) {
        tour(q, EAST);
        GielinorMap.known(q).step(GielinorBiome.KHARIDIAN_DESERT);
    }

    static void islands(QaServerContext q) {
        tour(q, ISLANDS);
        GielinorMap.known(q).step(GielinorBiome.VARLAMORE_SAVANNAH);
    }

    /** Over the crater of Karamja's volcano, which holds a lake of lava. */
    static void volcano(QaServerContext q) {
        GielinorMap.Spot spot = GielinorMap.known(q).crater();
        try (GielinorChunks land = GielinorChunks.finished(q, spot, CRATER)) {
            int lava = q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                int count = 0;
                for (BlockPos pos : BlockPos.betweenClosed(spot.x() - CRATER, 0, spot.z() - CRATER,
                        spot.x() + CRATER, 0, spot.z() + CRATER)) {
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1;
                    count += QaServerContext.id(level.getBlockState(new BlockPos(pos.getX(), top, pos.getZ())))
                            .equals("minecraft:lava") ? 1 : 0;
                }
                return count;
            });
            QaServerContext.check(lava > 3000, "only " + lava + " blocks of lava in Karamja's volcano");
            q.note(lava + " blocks of lava in the crater");
        }
    }

    static void tour(QaServerContext q, GielinorBiome... stops) {
        GielinorMap map = GielinorMap.known(q);
        try {
            q.cmd("difficulty easy");
            for (GielinorBiome stop : stops) {
                inhabited(q, map, stop);
            }
        } finally {
            q.cmd("difficulty peaceful", "time set 1000");
        }
    }

    private static void inhabited(QaServerContext q, GielinorMap map, GielinorBiome stop) {
        GielinorMap.Spot spot = map.inside(stop);
        try (GielinorChunks land = GielinorChunks.finished(q, spot, LIVES_WITHIN)) {
            q.note(stop.path() + " at " + spot.x() + ", " + spot.z() + ": " + ground(q, spot));
            q.cmd("time set 18000");
            q.ticks(3);
            lives(q, stop, spot, map, false);
            q.cmd("time set 6000");
            q.ticks(3);
            lives(q, stop, spot, map, true);
        }
    }

    /** What the ground around a stop is made of, in percent. */
    private static String ground(QaServerContext q, GielinorMap.Spot spot) {
        Map<String, Integer> blocks = new TreeMap<>();
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            for (BlockPos column : BlockPos.betweenClosed(-LIVES_WITHIN, 0, -LIVES_WITHIN, LIVES_WITHIN - 1, 0, LIVES_WITHIN - 1)) {
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(spot.x() + column.getX(), 0, spot.z() + column.getZ());
                pos.setY(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()));
                do {
                    pos.move(0, -1, 0);
                } while (pos.getY() > 40 && !isGround(level.getBlockState(pos)));
                blocks.merge(QaServerContext.id(level.getBlockState(pos)).replace("minecraft:", ""), 1, Integer::sum);
            }
        });
        int columns = 4 * LIVES_WITHIN * LIVES_WITHIN;
        List<String> parts = new ArrayList<>();
        blocks.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8)
                .forEach(entry -> parts.add(entry.getKey() + " " + 100 * entry.getValue() / columns));
        return String.join(", ", parts);
    }

    /** Neither air nor a plant or tree. */
    private static boolean isGround(BlockState state) {
        String id = QaServerContext.id(state);
        return !state.getFluidState().isEmpty() || state.blocksMotion() && !id.endsWith("_log") && !id.endsWith("_leaves");
    }

    /**
     * Every animal or monster a biome lists finds somewhere it may appear, by its own rules. If that is not at the stop, it
     * can be on lower ground: polar bears need grass, and the snow of high mountains has none.
     */
    private static void lives(QaServerContext q, GielinorBiome stop, GielinorMap.Spot spot, GielinorMap map, boolean day) {
        List<String> homeless = homeless(q, stop, spot, day);
        QaServerContext.check(homeless != null, "too few places in " + stop.path() + " around " + spot);
        if (!homeless.isEmpty()) {
            for (GielinorMap.Spot low : map.lowlands(stop)) {
                List<String> there = homeless(q, stop, low, day);
                homeless = there == null ? homeless : homeless.stream().filter(there::contains).toList();
            }
        }
        QaServerContext.check(homeless.isEmpty(), "nowhere in " + stop.path() + " for " + homeless);
    }

    /** Who may not appear around a place, or null if there is too little of the biome. */
    private static List<String> homeless(QaServerContext q, GielinorBiome stop, GielinorMap.Spot spot, boolean day) {
        return q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            RandomSource random = RandomSource.create(42);
            List<BlockPos> places = places(level, stop, spot, random);
            if (places.size() <= TRIES) {
                return null;
            }
            Biome biome = level.getBiome(places.get(0)).value();
            Set<String> missing = new LinkedHashSet<>();
            for (EntityType<?> type : QaServerCompat.spawns(biome, day ? MobCategory.CREATURE : MobCategory.MONSTER)) {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                boolean fits = places.stream().anyMatch(place -> QaServerCompat.maySpawn(type, level, place, random));
                if (!fits && !UNDERGROUND.contains(id)) {
                    missing.add(id);
                }
            }
            return List.copyOf(missing);
        });
    }

    private static List<BlockPos> places(ServerLevel level, GielinorBiome biome, GielinorMap.Spot spot, RandomSource random) {
        List<BlockPos> places = new ArrayList<>();
        for (int i = 0; i < 3000; i++) {
            int x = spot.x() + random.nextInt(LIVES_WITHIN * 2) - LIVES_WITHIN;
            int z = spot.z() + random.nextInt(LIVES_WITHIN * 2) - LIVES_WITHIN;
            // Where no chunk is loaded, the game says that the ground is at the bottom of the world.
            level.getChunk(x >> 4, z >> 4);
            BlockPos place = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (level.getBiome(place).is(biome.key())) {
                places.add(place);
            }
        }
        return places;
    }
}
