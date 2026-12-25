package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

/** Looks at Gielinor's regions, and checks that what is meant to live there can. */
final class GielinorTourTests {
    private static final int VIEW = 5;
    /** How far around a stop, in blocks, mobs may look for a place to appear. */
    private static final int LIVES_WITHIN = 40;
    private static final int TRIES = 60;
    /** Slimes need their own chunks far below the ground, and magma cubes and the like are not looked for on it. */
    private static final Set<String> UNDERGROUND = Set.of("minecraft:slime");

    private GielinorTourTests() {
    }

    static void heartland(QaContext q) {
        tour(q, GielinorBiome.MISTHALIN_PLAINS, GielinorBiome.MISTHALIN_WOODS, GielinorBiome.KANDARIN_WOODLANDS);
    }

    static void north(QaContext q) {
        tour(q, GielinorBiome.WILDERNESS, GielinorBiome.WILDERNESS_VOLCANIC, GielinorBiome.TROLL_COUNTRY,
                GielinorBiome.FREMENNIK_ICELANDS);
    }

    static void east(QaContext q) {
        tour(q, GielinorBiome.MORYTANIA_SWAMP, GielinorBiome.MORYTANIA_FOREST, GielinorBiome.KHARIDIAN_DESERT,
                GielinorBiome.KHARIDIAN_OASIS);
    }

    static void islands(QaContext q) {
        tour(q, GielinorBiome.KARAMJA_JUNGLE, GielinorBiome.TIRANNWN_FOREST, GielinorBiome.VARLAMORE_SAVANNAH,
                GielinorBiome.FOSSIL_MUSHROOM_FOREST);
    }

    /** Over the crater of Karamja's volcano, which holds a lake of lava. */
    static void volcano(QaContext q) {
        GielinorMap.Spot spot = GielinorMap.sample(q).crater();
        try (GielinorVisit visit = new GielinorVisit(q, 7)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(net.minecraft.client.CameraType.FIRST_PERSON, true);
            visit.go(spot.x() + 0.5, 185, spot.z() - 85.5, 0, 38);
            q.screenshot("gielinor-karamja_volcano.png");
            int lava = q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                int count = 0;
                for (BlockPos pos : BlockPos.betweenClosed(spot.x() - 80, 0, spot.z() - 80, spot.x() + 80, 0, spot.z() + 80)) {
                    int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1;
                    count += QaContext.id(level.getBlockState(new BlockPos(pos.getX(), top, pos.getZ()))).equals("minecraft:lava")
                            ? 1 : 0;
                }
                return count;
            });
            QaContext.check(lava > 1500, "only " + lava + " blocks of lava in Karamja's volcano");
            q.note(lava + " blocks of lava in the crater");
        }
    }

    private static void tour(QaContext q, GielinorBiome... stops) {
        GielinorMap map = GielinorMap.sample(q);
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.cmd("difficulty easy");
            q.view(net.minecraft.client.CameraType.FIRST_PERSON, true);
            for (GielinorBiome stop : stops) {
                GielinorMap.Spot spot = map.inside(stop);
                int ground = q.server(() -> Math.max(63, GielinorMap.level(q).getChunk(spot.x() >> 4, (spot.z() >> 4) - 2)
                        .getHeight(Heightmap.Types.WORLD_SURFACE, spot.x() & 15, 8)));
                visit.go(spot.x() + 0.5, ground + 14, spot.z() - 32, 0, 22);
                q.screenshot("gielinor-" + stop.path() + ".png");
                q.cmd("time set 18000");
                q.ticks(3);
                lives(q, stop, spot, false);
                q.cmd("time set 6000");
                q.ticks(3);
                lives(q, stop, spot, true);
            }
        } finally {
            q.cmd("difficulty peaceful", "time set 1000");
        }
    }

    /** Every animal or monster a biome lists finds somewhere it may appear, by its own rules. */
    private static void lives(QaContext q, GielinorBiome stop, GielinorMap.Spot spot, boolean day) {
        List<String> homeless = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            RandomSource random = RandomSource.create(42);
            List<BlockPos> places = places(level, stop, spot, random);
            QaContext.check(places.size() > TRIES, "only " + places.size() + " places in " + stop.path());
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
        QaContext.check(homeless.isEmpty(), "nowhere in " + stop.path() + " for " + homeless);
    }

    private static List<BlockPos> places(ServerLevel level, GielinorBiome biome, GielinorMap.Spot spot, RandomSource random) {
        List<BlockPos> places = new ArrayList<>();
        for (int i = 0; i < 3000; i++) {
            int x = spot.x() + random.nextInt(LIVES_WITHIN * 2) - LIVES_WITHIN;
            int z = spot.z() + random.nextInt(LIVES_WITHIN * 2) - LIVES_WITHIN;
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
            boolean warned = QaSuite.reopenWorld(q);
            q.waitClient("Gielinor after reopening the world", 400, () -> q.mc.level.dimension() == GielinorWorld.GIELINOR);
            String block = q.server(() -> QaContext.id(GielinorMap.level(q).getBlockState(new BlockPos(3, 200, 3))));
            QaContext.equal(block, "minecraft:gold_block", "the block that was placed before");
            q.cmd("execute in wildycraft:gielinor run setblock 3 200 3 minecraft:air");
            boolean warnedAgain = QaSuite.reopenWorld(q);
            QaContext.check(!warnedAgain, "the game warns about experimental settings each time, not only the first");
            q.note("the game " + (warned ? "warned" : "did not warn") + " about experimental settings the first time");
        }
    }
}
