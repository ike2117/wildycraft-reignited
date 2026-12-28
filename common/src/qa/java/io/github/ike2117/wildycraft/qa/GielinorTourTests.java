package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Checks that what is meant to live in Gielinor's regions can, and with all pictures takes one of each. */
final class GielinorTourTests {
    private static final int VIEW = 5;
    /** How far around a stop, in blocks, mobs may look for a place to appear. */
    private static final int LIVES_WITHIN = 40;
    private static final int TRIES = 60;
    /** How far from the middle of Karamja's volcano its lava is counted. */
    private static final int CRATER = 80;
    /** Slimes need their own chunks far below the ground, and magma cubes and the like are not looked for on it. */
    private static final Set<String> UNDERGROUND = Set.of("minecraft:slime");

    private GielinorTourTests() {
    }

    static void heartland(QaContext q) {
        tour(q, GielinorBiome.MISTHALIN_PLAINS, GielinorBiome.MISTHALIN_WOODS, GielinorBiome.KANDARIN_WOODLANDS);
    }

    static void north(QaContext q) {
        tour(q, GielinorBiome.WILDERNESS, GielinorBiome.WILDERNESS_VOLCANIC, GielinorBiome.TROLL_COUNTRY,
                GielinorBiome.FREMENNIK_ICELANDS, GielinorBiome.FREMENNIK_PEAKS);
    }

    static void east(QaContext q) {
        tour(q, GielinorBiome.MORYTANIA_SWAMP, GielinorBiome.MORYTANIA_FOREST, GielinorBiome.KHARIDIAN_DESERT,
                GielinorBiome.KHARIDIAN_OASIS);
        cliffs(q, GielinorBiome.KHARIDIAN_DESERT);
    }

    static void islands(QaContext q) {
        tour(q, GielinorBiome.KARAMJA_JUNGLE, GielinorBiome.TIRANNWN_FOREST, GielinorBiome.VARLAMORE_SAVANNAH,
                GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_VALLEY);
        cliffs(q, GielinorBiome.VARLAMORE_SAVANNAH);
    }

    /** Before the highest step in a region's ground. */
    private static void cliffs(QaContext q, GielinorBiome biome) {
        GielinorMap.Spot foot = GielinorMap.known(q).step(biome);
        if (!q.spec.pictures()) {
            return;
        }
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(net.minecraft.client.CameraType.FIRST_PERSON, true);
            int ground = q.server(() -> GielinorMap.level(q).getChunk(foot.x() >> 4, foot.z() >> 4)
                    .getHeight(Heightmap.Types.WORLD_SURFACE, foot.x() & 15, foot.z() & 15));
            visit.go(foot.x() + 0.5, ground + 12, foot.z() - 14.5, 0, 12);
            q.screenshot("gielinor-" + biome.path() + "_cliffs.png");
        }
    }

    /** Over the crater of Karamja's volcano, which holds a lake of lava. */
    static void volcano(QaContext q) {
        GielinorMap.Spot spot = GielinorMap.known(q).crater();
        if (q.spec.pictures()) {
            try (GielinorVisit visit = new GielinorVisit(q, 10)) {
                q.gameMode(GameType.SPECTATOR);
                q.view(net.minecraft.client.CameraType.FIRST_PERSON, true);
                visit.go(spot.x() + 0.5, 232, spot.z() - 85.5, 0, 40);
                q.screenshot("gielinor-karamja_volcano.png");
            }
        }
        try (GielinorChunks land = GielinorChunks.finished(q, spot, CRATER)) {
            int lava = q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                int count = 0;
                for (BlockPos pos : BlockPos.betweenClosed(spot.x() - CRATER, 0, spot.z() - CRATER,
                        spot.x() + CRATER, 0, spot.z() + CRATER)) {
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1;
                    count += QaContext.id(level.getBlockState(new BlockPos(pos.getX(), top, pos.getZ()))).equals("minecraft:lava")
                            ? 1 : 0;
                }
                return count;
            });
            QaContext.check(lava > 3000, "only " + lava + " blocks of lava in Karamja's volcano");
            q.note(lava + " blocks of lava in the crater");
        }
    }

    private static void tour(QaContext q, GielinorBiome... stops) {
        if (q.spec.pictures()) {
            pictures(q, stops);
        }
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

    private static void inhabited(QaContext q, GielinorMap map, GielinorBiome stop) {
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

    private static void pictures(QaContext q, GielinorBiome... stops) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(net.minecraft.client.CameraType.FIRST_PERSON, true);
            q.cmd("time set 6000");
            for (GielinorBiome stop : stops) {
                GielinorMap.Spot spot = GielinorMap.known(q).inside(stop);
                int ground = q.server(() -> Math.max(63, GielinorMap.level(q).getChunk(spot.x() >> 4, (spot.z() >> 4) - 2)
                        .getHeight(Heightmap.Types.WORLD_SURFACE, spot.x() & 15, 8)));
                visit.go(spot.x() + 0.5, ground + 14, spot.z() - 32, 0, 22);
                q.screenshot("gielinor-" + stop.path() + ".png");
            }
        } finally {
            q.cmd("time set 1000");
        }
    }

    /** What the ground around a stop is made of, in percent. */
    private static String ground(QaContext q, GielinorMap.Spot spot) {
        Map<String, Integer> blocks = new TreeMap<>();
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            for (BlockPos column : BlockPos.betweenClosed(-LIVES_WITHIN, 0, -LIVES_WITHIN, LIVES_WITHIN - 1, 0, LIVES_WITHIN - 1)) {
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(spot.x() + column.getX(), 0, spot.z() + column.getZ());
                pos.setY(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()));
                do {
                    pos.move(0, -1, 0);
                } while (pos.getY() > 40 && !isGround(level.getBlockState(pos)));
                blocks.merge(QaContext.id(level.getBlockState(pos)).replace("minecraft:", ""), 1, Integer::sum);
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
        String id = QaContext.id(state);
        return !state.getFluidState().isEmpty() || state.blocksMotion() && !id.endsWith("_log") && !id.endsWith("_leaves");
    }

    /**
     * Every animal or monster a biome lists finds somewhere it may appear, by its own rules. If that is not at the stop, it
     * can be on lower ground: polar bears need grass, and the snow of high mountains has none.
     */
    private static void lives(QaContext q, GielinorBiome stop, GielinorMap.Spot spot, GielinorMap map, boolean day) {
        List<String> homeless = homeless(q, stop, spot, day);
        QaContext.check(homeless != null, "too few places in " + stop.path() + " around " + spot);
        if (!homeless.isEmpty()) {
            for (GielinorMap.Spot low : map.lowlands(stop)) {
                List<String> there = homeless(q, stop, low, day);
                homeless = there == null ? homeless : homeless.stream().filter(there::contains).toList();
            }
        }
        QaContext.check(homeless.isEmpty(), "nowhere in " + stop.path() + " for " + homeless);
    }

    /** Who may not appear around a place, or null if there is too little of the biome. */
    private static List<String> homeless(QaContext q, GielinorBiome stop, GielinorMap.Spot spot, boolean day) {
        return q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            RandomSource random = RandomSource.create(42);
            List<BlockPos> places = places(level, stop, spot, random);
            if (places.size() <= TRIES) {
                return null;
            }
            Biome biome = level.getBiome(places.get(0)).value();
            Set<String> missing = new LinkedHashSet<>();
            for (EntityType<?> type : QaCompat.spawns(biome, day ? MobCategory.CREATURE : MobCategory.MONSTER)) {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                boolean fits = places.stream().anyMatch(place -> QaCompat.maySpawn(type, level, place, random));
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

    /** A world with Gielinor in it closes and opens again, with the player and a changed block where they were. */
    static void reopened(QaContext q) {
        try (GielinorVisit visit = new GielinorVisit(q, 2)) {
            visit.go(0.5, 150, 0.5, 0, 0);
            q.cmd("execute in wildycraft:gielinor run setblock 3 200 3 minecraft:gold_block");
            GielinorMap before = GielinorMap.sample(q);
            boolean warned = QaSuite.reopenWorld(q);
            q.waitClient("Gielinor after reopening the world", 400, () -> q.mc.level.dimension() == GielinorWorld.GIELINOR);
            String block = q.server(() -> QaContext.id(GielinorMap.level(q).getBlockState(new BlockPos(3, 200, 3))));
            QaContext.equal(block, "minecraft:gold_block", "the block that was placed before");
            GielinorSeedTests.same(before, GielinorMap.sample(q), "after reopening the world");
            q.cmd("execute in wildycraft:gielinor run setblock 3 200 3 minecraft:air");
            boolean warnedAgain = QaSuite.reopenWorld(q);
            QaContext.check(!warnedAgain, "the game warns about experimental settings each time, not only the first");
            q.note("the game " + (warned ? "warned" : "did not warn") + " about experimental settings the first time");
        }
    }
}
