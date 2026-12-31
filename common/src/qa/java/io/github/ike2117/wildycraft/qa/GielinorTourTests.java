package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/** Client-side Gielinor tour tests: takes pictures when enabled, delegates mob/lava/step checks to {@link GielinorTourServer}. */
final class GielinorTourTests {
    private static final int VIEW = 5;

    private GielinorTourTests() {
    }

    static void heartland(QaContext q) {
        if (q.pictures()) {
            pictures(q, GielinorTourServer.HEARTLAND);
        }
        GielinorTourServer.heartland(q);
    }

    static void north(QaContext q) {
        if (q.pictures()) {
            pictures(q, GielinorTourServer.NORTH);
        }
        GielinorTourServer.north(q);
    }

    static void east(QaContext q) {
        if (q.pictures()) {
            pictures(q, GielinorTourServer.EAST);
        }
        GielinorTourServer.east(q);
        cliffs(q, GielinorBiome.KHARIDIAN_DESERT);
    }

    static void islands(QaContext q) {
        if (q.pictures()) {
            pictures(q, GielinorTourServer.ISLANDS);
        }
        GielinorTourServer.islands(q);
        cliffs(q, GielinorBiome.VARLAMORE_SAVANNAH);
    }

    /** Before the highest step in a region's ground. */
    private static void cliffs(QaContext q, GielinorBiome biome) {
        if (!q.pictures()) {
            return;
        }
        GielinorMap.Spot foot = GielinorMap.known(q).step(biome);
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            int ground = q.server(() -> GielinorMap.level(q).getChunk(foot.x() >> 4, foot.z() >> 4)
                    .getHeight(Heightmap.Types.WORLD_SURFACE, foot.x() & 15, foot.z() & 15));
            visit.go(foot.x() + 0.5, ground + 12, foot.z() - 14.5, 0, 12);
            q.screenshot("gielinor-" + biome.path() + "_cliffs.png");
        }
    }

    /** Over the crater of Karamja's volcano, which holds a lake of lava. */
    static void volcano(QaContext q) {
        GielinorMap.Spot spot = GielinorMap.known(q).crater();
        if (q.pictures()) {
            try (GielinorVisit visit = new GielinorVisit(q, 10)) {
                q.gameMode(GameType.SPECTATOR);
                q.view(CameraType.FIRST_PERSON, true);
                visit.go(spot.x() + 0.5, 232, spot.z() - 85.5, 0, 40);
                q.screenshot("gielinor-karamja_volcano.png");
            }
        }
        GielinorTourServer.volcano(q);
    }

    private static void pictures(QaContext q, GielinorBiome... stops) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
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

    /** A world with Gielinor in it closes and opens again, with the player and a changed block where they were. */
    static void reopened(QaContext q) {
        try (GielinorVisit visit = new GielinorVisit(q, 2)) {
            // Otherwise the player may fall to the ground before the client is seen to be there.
            q.gameMode(GameType.SPECTATOR);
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
