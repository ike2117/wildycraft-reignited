package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorLogBlock;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * What the lands of Gielinor look like, always from the same places of the tests' world as long as its lands stay where they are, so that a change can be
 * compared with what was there before.
 */
final class GielinorLookTests {
    private static final int VIEW = 10;
    private static final int TREE_CHUNKS = 11;
    private static final List<String> LOGS = List.of("willow_log", "yew_log", "bleached_log", "charred_log", "maple_log", "palm_log", "magic_log");
    private static final int CHARRED_REACH = 6;
    private static final int CHARRED_HEIGHT = 6;

    /** A world that has a good border of every pair close to the origin. */
    static final long BORDERS = 339;

    /** A camera. A height that is relative counts from the ground as the generator plans it, without trees. */
    private record Shot(String name, int x, int y, boolean relative, int z, float yaw, float pitch) {
        /** From above the ground, so many blocks to the east and south of a spot. */
        static Shot over(String name, GielinorMap.Spot spot, int east, int above, int south, float yaw, float pitch) {
            return new Shot(name, spot.x() + east, above, true, spot.z() + south, yaw, pitch);
        }

        static Shot at(String name, GielinorMap.Spot spot, int east, int y, int south, float yaw, float pitch) {
            return new Shot(name, spot.x() + east, y, false, spot.z() + south, yaw, pitch);
        }
    }

    /** The middle of a border in the world {@link #BORDERS}, and the way from the first land into the second. */
    private enum Border {
        MISTHALIN_TIRANNWN(456, -144, -130), FREMENNIK_WILDERNESS(-1632, -984, -116), DESERT_KANDARIN(-2040, 1488, 117),
        WILDERNESS_MISTHALIN(-1488, -1056, -96), TROLLS_MISTHALIN(1248, -720, 87), VARLAMORE_KARAMJA(-936, 1296, -127);

        private final GielinorMap.Spot spot;
        private final float yaw;

        Border(int x, int z, float yaw) {
            spot = new GielinorMap.Spot(x, z);
            this.yaw = yaw;
        }

        private Shot from(String view, float way, int back, int up, float pitch) {
            double angle = Math.toRadians(way);
            return Shot.over(name().toLowerCase(Locale.ROOT) + view, spot, (int) (back * Math.sin(angle)), up, (int) (-back * Math.cos(angle)), way, pitch);
        }

        Shot above() {
            // Nobody sees far in the Wilderness.
            return from("", this == WILDERNESS_MISTHALIN ? yaw + 180 : yaw, 90, 60, 32);
        }

        Shot eye() {
            return from("_eye", yaw, 34, 2, 2);
        }
    }

    private GielinorLookTests() {
    }

    private static GielinorMap.Spot inside(QaContext q, GielinorBiome biome) {
        return GielinorMap.known(q).inside(biome);
    }

    static void misthalin(QaContext q) {
        GielinorMap.Spot plains = inside(q, GielinorBiome.MISTHALIN_PLAINS);
        GielinorMap.Spot woods = inside(q, GielinorBiome.MISTHALIN_WOODS);
        GielinorMap.Spot castle = new GielinorMap.Spot(0, 0);
        shoot(q, "misthalin", Shot.over("plains", plains, 0, 14, -32, 0, 22), Shot.over("plains_eye", plains, 0, 2, 0, -40, 4),
                Shot.at("river_lum", castle, 75, 92, -190, 170, 16), Shot.over("woods", woods, 0, 26, -32, 0, 30),
                Shot.over("woods_eye", woods, 0, 2, 0, 0, 0));
    }

    static void wilderness(QaContext q) {
        GielinorMap.Spot middle = inside(q, GielinorBiome.WILDERNESS);
        List<GielinorMap.Spot> lava = GielinorLavaTests.river(q);
        float down = (float) Math.toDegrees(Math.atan2(lava.get(0).x() - lava.get(2).x(), lava.get(2).z() - lava.get(0).z()));
        shoot(q, "wilderness", Shot.over("overview", middle, 0, 14, -32, 0, 22), Shot.over("eye", middle, 0, 2, -16, 0, 4),
                Shot.over("charred_tree", middle, 14, 3, 10, 180, -8),
                Shot.over("lava_river", lava.get(1), 0, 30, 0, down, 24), Shot.over("volcano", lava.get(2), 0, 30, 0, down + 180, 6));
    }

    static void fossilIsland(QaContext q) {
        GielinorMap.Spot valley = inside(q, GielinorBiome.FOSSIL_VALLEY);
        GielinorMap.Spot mushrooms = inside(q, GielinorBiome.FOSSIL_MUSHROOM_FOREST);
        GielinorMap.Spot swamp = inside(q, GielinorBiome.FOSSIL_TAR_SWAMP);
        GielinorMap.Spot middle = new GielinorMap.Spot((valley.x() + mushrooms.x() + swamp.x()) / 3, (valley.z() + mushrooms.z() + swamp.z()) / 3);
        GielinorMap.Spot coast = GielinorMap.known(q).coasts(GielinorBiome.GIELINOR_BEACH, 400, 26).stream()
                .min(Comparator.comparingDouble(valley::distance)).orElseThrow();
        shoot(q, "fossil_island", Shot.at("overview", middle, 0, 190, -200, 0, 45), Shot.over("coast", coast, 0, 10, 0, 0, 12),
                Shot.over("valley", valley, 0, 18, 0, 0, 20), Shot.over("eye", valley, 0, 4, 30, 25, 4),
                Shot.over("mounds", valley, -60, 18, -60, 45, 28), Shot.over("mounds_eye", valley, -50, 4, 60, 135, 5));
        shoot(q, "fossil_island", Shot.over("mushrooms", mushrooms, 0, 3, 0, 45, -3), Shot.over("mushroom_underside", mushrooms, -10, 3, 15, -45, -48),
                Shot.over("swamp", swamp, 0, 18, -60, 0, 22), Shot.over("swamp_eye", swamp, -20, 5, 40, 90, 8),
                Shot.over("tar", swamp, 10, 9, 60, 150, 18));
    }

    static void kandarin(QaContext q) {
        GielinorMap.Spot middle = inside(q, GielinorBiome.KANDARIN_WOODLANDS);
        shoot(q, "kandarin", Shot.over("overview", middle, 0, 16, -32, 0, 22), Shot.over("road", middle, 0, 16, 60, 0, 22),
                Shot.over("eye", middle, 30, 3, 40, 90, 3));
    }

    static void tirannwn(QaContext q) {
        GielinorMap.Spot middle = inside(q, GielinorBiome.TIRANNWN_FOREST);
        GielinorMap.Spot tree = magicTree(q, middle);
        shoot(q, "tirannwn", Shot.over("overview", middle, 0, 60, -32, 0, 22), Shot.over("eye", middle, 0, 3, 0, 90, 3),
                Shot.over("magic_tree", tree, 14, 6, 0, 90, -8));
    }

    /** The closest one to a place. The chunks are there for the pictures anyway. */
    private static GielinorMap.Spot magicTree(QaContext q, GielinorMap.Spot middle) {
        for (int i = 0; i < TREE_CHUNKS * TREE_CHUNKS; i++) {
            int minX = (middle.x() >> 4) + i % TREE_CHUNKS - TREE_CHUNKS / 2 << 4;
            int minZ = (middle.z() >> 4) + i / TREE_CHUNKS - TREE_CHUNKS / 2 << 4;
            BlockPos log = q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                level.getChunk(minX >> 4, minZ >> 4);
                for (int column = 0; column < 256; column++) {
                    int x = minX + (column & 15);
                    int z = minZ + (column >> 4);
                    BlockPos pos = new BlockPos(x, ground(level, x, z) + 3, z);
                    if (level.getBlockState(pos).is(GielinorBlocks.MAGIC_LOG.get())) {
                        return pos;
                    }
                }
                return null;
            });
            if (log != null) {
                return new GielinorMap.Spot(log.getX(), log.getZ());
            }
        }
        q.note("no magic tree around " + middle);
        return middle;
    }

    static void morytania(QaContext q) {
        GielinorMap.Spot swamp = inside(q, GielinorBiome.MORYTANIA_SWAMP);
        GielinorMap.Spot forest = inside(q, GielinorBiome.MORYTANIA_FOREST);
        shoot(q, "morytania", Shot.over("swamp", swamp, 0, 16, -32, 0, 22), Shot.over("swamp_eye", swamp, 0, 3, 0, 0, 3),
                Shot.over("forest", forest, 0, 16, -32, 0, 22), Shot.over("forest_eye", forest, 0, 3, 0, 90, 3));
    }

    static void desert(QaContext q) {
        GielinorMap.Spot middle = inside(q, GielinorBiome.KHARIDIAN_DESERT);
        GielinorMap.Spot oasis = inside(q, GielinorBiome.KHARIDIAN_OASIS);
        shoot(q, "desert", Shot.over("overview", middle, 0, 16, -32, 0, 22), Shot.over("oasis", oasis, 0, 30, -70, 0, 26),
                Shot.over("oasis_eye", oasis, 0, 4, -30, 0, 6));
    }

    static void karamja(QaContext q) {
        GielinorMap map = GielinorMap.known(q);
        GielinorMap.Spot middle = map.inside(GielinorBiome.KARAMJA_JUNGLE);
        GielinorMap.Spot beach = map.coasts(GielinorBiome.GIELINOR_BEACH, 400, 26).stream()
                .min(Comparator.comparingDouble(middle::distance)).orElseThrow();
        shoot(q, "karamja", Shot.over("overview", middle, 0, 16, -32, 0, 22), Shot.over("eye", middle, 0, 3, 0, 0, 3),
                Shot.over("beach", beach, 0, 3, 0, -90, 6), Shot.over("volcano", map.crater(), 0, 90, 130, 180, 12));
    }

    static void north(QaContext q) {
        GielinorMap.Spot ice = inside(q, GielinorBiome.FREMENNIK_ICELANDS);
        GielinorMap.Spot peaks = inside(q, GielinorBiome.FREMENNIK_PEAKS);
        GielinorMap.Spot trolls = inside(q, GielinorBiome.TROLL_COUNTRY);
        shoot(q, "north", Shot.over("fremennik", ice, 0, 16, -32, 0, 22), Shot.over("fremennik_eye", ice, 10, 3, 0, 90, 3),
                Shot.over("peaks", peaks, 0, 3, 0, -140, -14),
                Shot.over("trolls", trolls, 0, 16, -32, 0, 22), Shot.over("trolls_eye", trolls, 0, 3, 40, 0, 3));
    }

    /**
     * Where two lands touch, from above and as one walks from the first into the second. The biomes and the trees of both should mix in
     * patches, on ground without a step.
     */
    static void borders(QaContext q) {
        shoot(q, "borders", Border.MISTHALIN_TIRANNWN.above(), Border.MISTHALIN_TIRANNWN.eye(), Border.FREMENNIK_WILDERNESS.above(),
                Border.FREMENNIK_WILDERNESS.eye(), Border.DESERT_KANDARIN.above(), Border.DESERT_KANDARIN.eye());
    }

    /** The other half of {@link #borders}, which would take too long for one test on a busy machine. */
    static void moreBorders(QaContext q) {
        shoot(q, "borders", Border.WILDERNESS_MISTHALIN.above(), Border.WILDERNESS_MISTHALIN.eye(), Border.TROLLS_MISTHALIN.above(),
                Border.TROLLS_MISTHALIN.eye(), Border.VARLAMORE_KARAMJA.above(), Border.VARLAMORE_KARAMJA.eye());
    }

    static void varlamore(QaContext q) {
        GielinorMap.Spot middle = inside(q, GielinorBiome.VARLAMORE_SAVANNAH);
        shoot(q, "varlamore", Shot.over("overview", middle, 0, 16, -32, 0, 22), Shot.over("eye", middle, 20, 3, 30, 0, 3));
    }

    /**
     * Magic leaves by day and by night. The stars in them shine in the dark, but give no light, so that none of it has to be
     * worked out for a crown of two hundred blocks. More of them fall below. The second picture is one second later.
     */
    static void magicLeaves(QaContext q) {
        BlockPos from = new BlockPos(-3, QaSuite.FLOOR + 4, 5);
        BlockPos to = new BlockPos(3, QaSuite.FLOOR + 7, 8);
        try {
            BlockState leaves = GielinorBlocks.MAGIC_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            QaContext.equal(leaves.getLightEmission(), 0, "light from magic leaves");
            q.server(() -> BlockPos.betweenClosed(from, to).forEach(pos -> q.level().setBlockAndUpdate(pos, leaves)));
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("tp @s 0 " + (QaSuite.FLOOR + 2) + " -1.5 0 -14");
            q.ticks(80);
            q.screenshot("look-magic_leaves.png");
            q.ticks(20);
            q.screenshot("look-magic_leaves_later.png");
            q.cmd("time set 18000");
            q.ticks(20);
            q.screenshot("look-magic_leaves_night.png");
        } finally {
            q.server(() -> BlockPos.betweenClosed(from, to)
                    .forEach(pos -> q.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
            q.cmd("time set 1000");
            q.resetView();
            q.gameMode(GameType.CREATIVE);
        }
    }

    /** Every log from close by: standing, with its end up, and lying behind that. */
    static void bark(QaContext q) {
        try {
            for (int i = 0; i < LOGS.size(); i++) {
                int x = 2 * i - LOGS.size() + 1;
                String log = "wildycraft:" + LOGS.get(i);
                for (int y = 0; y < 3; y++) {
                    q.setblock(x, QaSuite.FLOOR + 1 + y, 3, log);
                    q.setblock(x, QaSuite.FLOOR + 1 + y, 4, log);
                }
                q.setblock(x, QaSuite.FLOOR + 1, 2, log + "[axis=z]");
            }
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("tp @s 0 " + (QaSuite.FLOOR + 1.6) + " -4 0 6");
            q.ticks(20);
            q.screenshot("look-bark.png");
        } finally {
            for (int x = -LOGS.size(); x <= LOGS.size(); x++) {
                for (int y = 0; y < 9; y++) {
                    q.setblock(x, QaSuite.FLOOR + 1 + y / 3, 2 + y % 3, "air");
                }
            }
            q.resetView();
            q.gameMode(GameType.CREATIVE);
        }
    }

    /**
     * Charred logs of every state: ones with bark all round on the right, as older worlds have them, and cut ones on the left, each along X, Y and Z.
     * Some of each smoulder, slowly, and none gives light. The one in the hotbar is cold.
     */
    static void charred(QaContext q) {
        BlockPos from = new BlockPos(-CHARRED_REACH, QaSuite.FLOOR + 1, 4);
        BlockPos to = new BlockPos(CHARRED_REACH, QaSuite.FLOOR + CHARRED_HEIGHT, 4);
        try {
            q.server(() -> {
                for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                    int column = pos.getX() + CHARRED_REACH;
                    BlockState log = GielinorBlocks.CHARRED_LOG.get().defaultBlockState()
                            .setValue(RotatedPillarBlock.AXIS, Direction.Axis.values()[column / 2 % 3])
                            .setValue(GielinorLogBlock.BARK, column > CHARRED_REACH);
                    if (column % 7 != 6) {
                        QaContext.equal(log.getLightEmission(), 0, "light from " + log);
                        q.level().setBlockAndUpdate(pos, log);
                    }
                }
            });
            q.cmd("item replace entity @s hotbar.4 with wildycraft:charred_log", "tp @s 0 " + (QaSuite.FLOOR + 1) + " -3.5 0 -6");
            q.ticks(20);
            q.screenshot("look-charred.png");
            q.ticks(28);
            q.screenshot("look-charred_later.png");
        } finally {
            q.server(() -> BlockPos.betweenClosed(from, to)
                    .forEach(pos -> q.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
            q.clearInventory();
        }
    }

    private static void shoot(QaContext q, String area, Shot... shots) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 5000");
            for (Shot shot : shots) {
                int ground = shot.relative() ? q.server(() -> ground(GielinorMap.level(q), shot.x(), shot.z())) : 0;
                visit.go(shot.x() + 0.5, ground + shot.y(), shot.z() + 0.5, shot.yaw(), shot.pitch());
                q.screenshot("look-" + area + "_" + shot.name() + ".png");
            }
        } finally {
            q.cmd("time set 1000");
        }
    }

    private static int ground(ServerLevel level, int x, int z) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level,
                level.getChunkSource().randomState());
    }
}
