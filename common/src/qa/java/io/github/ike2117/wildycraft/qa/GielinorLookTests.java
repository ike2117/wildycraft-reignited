package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorLogBlock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * What the regions of Gielinor look like, always from the same places, so that a change can be compared with what was there
 * before. And that the Wilderness's lava stays where it is. The places fit the seed of the tests' world.
 */
final class GielinorLookTests {
    private static final int VIEW = 10;
    /** Chunks to each side of the place where lava is looked at. */
    private static final int LAVA_CHUNKS = 4;
    /** The end of a river of lava, its bends, where it falls from the volcano, and a web of cracks. */
    private static final GielinorMap.Spot POOL = new GielinorMap.Spot(-1125, 1790);
    private static final GielinorMap.Spot RIVER = new GielinorMap.Spot(-1080, 1860);
    private static final GielinorMap.Spot FALLS = new GielinorMap.Spot(-1085, 1985);
    private static final GielinorMap.Spot CRACKS = new GielinorMap.Spot(-1290, 1200);
    private static final int FLOWS = 100;
    private static final List<String> LOGS = List.of("willow_log", "yew_log", "bleached_log", "charred_log", "maple_log", "palm_log", "magic_log");
    private static final int LAVA_DEPTH = 6;
    private static final int CHARRED_REACH = 6;
    private static final int CHARRED_HEIGHT = 6;

    /** A camera. A height that is relative counts from the ground as the generator plans it, without trees. */
    private record Shot(String name, int x, int y, boolean relative, int z, float yaw, float pitch) {
        static Shot over(String name, int x, int above, int z, float yaw, float pitch) {
            return new Shot(name, x, above, true, z, yaw, pitch);
        }

        static Shot at(String name, int x, int y, int z, float yaw, float pitch) {
            return new Shot(name, x, y, false, z, yaw, pitch);
        }
    }

    private GielinorLookTests() {
    }

    static void misthalin(QaContext q) {
        shoot(q, "misthalin", Shot.over("plains", 0, 14, -32, 0, 22), Shot.over("plains_eye", 6, 2, -30, -40, 4),
                Shot.over("river_lum", -250, 12, 170, 45, 14), Shot.over("woods", 52, 26, -396, 0, 30),
                Shot.over("woods_eye", 64, 2, -376, 0, 0));
    }

    static void wilderness(QaContext q) {
        shoot(q, "wilderness", Shot.over("overview", -1300, 14, 1164, 0, 22), Shot.over("eye", -1300, 2, 1180, 0, 4),
                Shot.at("charred_tree", -1291, 75, 1168, -170, 0),
                Shot.at("lava_river", -1135, 96, 1700, 0, 18), Shot.at("volcano", -1080, 120, 1860, 0, 8));
    }

    static void fossilIsland(QaContext q) {
        shoot(q, "fossil_island", Shot.at("overview", -1000, 170, 150, 0, 55), Shot.over("coast", -1100, 10, -100, 0, 12),
                Shot.over("valley", -900, 18, 380, 0, 20), Shot.over("eye", -952, 4, 334, 25, 4),
                Shot.over("mushrooms", -1010, 4, 262, 45, -3), Shot.at("mushroom_underside", -1032, 78, 256, -45, -48),
                Shot.at("mounds", -936, 88, 258, 45, 28),
                Shot.at("mounds_eye", -950, 71, 308, 135, 5), Shot.at("mounds_meadow", -1078, 71, 440, -135, 5),
                Shot.at("mounds_grove", -1038, 70, 408, 45, 5));
    }

    static void kandarin(QaContext q) {
        shoot(q, "kandarin", Shot.over("overview", 1900, 16, 1528, 0, 22), Shot.over("road", 1250, 16, 1218, 0, 22),
                Shot.over("eye", 1560, 3, 1144, 90, 3));
    }

    static void tirannwn(QaContext q) {
        shoot(q, "tirannwn", Shot.over("overview", 884, 16, 384, 0, 22), Shot.over("eye", 884, 3, 416, 90, 3),
                Shot.over("magic_tree", -2401, 4, 1190, -160, -8));
    }

    static void morytania(QaContext q) {
        shoot(q, "morytania", Shot.over("swamp", 234, 16, -994, 0, 22), Shot.over("swamp_eye", 600, 3, -1400, 0, 3),
                Shot.over("forest", 1180, 16, -482, 0, 22), Shot.over("forest_eye", 1180, 3, -450, 90, 3));
    }

    static void desert(QaContext q) {
        shoot(q, "desert", Shot.over("overview", 1950, 16, -1382, 0, 22), Shot.over("oasis", 2420, 16, -282, 0, 22),
                Shot.over("oasis_eye", 2420, 3, -250, 0, 3));
    }

    static void karamja(QaContext q) {
        shoot(q, "karamja", Shot.over("overview", -700, 16, 1318, 0, 22), Shot.over("eye", -700, 3, 1350, 0, 3),
                Shot.over("beach", -960, 3, 1130, 0, 3), Shot.over("volcano", -400, 22, 1160, 180, 8));
    }

    static void north(QaContext q) {
        shoot(q, "north", Shot.over("fremennik", -234, 16, -1956, 0, 22), Shot.over("fremennik_eye", -700, 3, -1130, 90, 3),
                Shot.over("trolls", -1846, 16, -370, 0, 22), Shot.over("trolls_eye", -2330, 3, 440, 0, 3));
    }

    static void varlamore(QaContext q) {
        shoot(q, "varlamore", Shot.over("overview", 700, 16, 1668, 0, 22), Shot.over("eye", 1000, 3, 1800, 0, 3));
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
     * Charred logs of every state: grown ones with bark all round on the left and cut ones on the right, each along X, Y and Z.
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

    // ---- Lava ----

    /** Rivers and cracks hold lava, and none of it runs out even when every block of it is told to look for a way. */
    static void wildernessLava(QaContext q) {
        for (GielinorMap.Spot spot : List.of(POOL, RIVER, FALLS, CRACKS)) {
            try (GielinorVisit visit = new GielinorVisit(q, LAVA_CHUNKS + 2)) {
                q.gameMode(GameType.SPECTATOR);
                visit.go(spot.x() + 0.5, 140, spot.z() + 0.5, 0, 60);
                liesStill(q, spot, spot.equals(CRACKS) ? 150 : 1500);
            }
        }
    }

    private static void liesStill(QaContext q, GielinorMap.Spot spot, int least) {
        Set<BlockPos> lava = q.server(() -> lava(GielinorMap.level(q), spot));
        QaContext.check(lava.size() > least, "only " + lava.size() + " blocks of lava around " + spot);
        List<String> open = q.server(() -> lava.stream().flatMap(pos -> open(GielinorMap.level(q), pos).stream()).toList());
        QaContext.check(open.isEmpty(), open.size() + " ways out for the lava around " + spot + ": " + open.stream().limit(8).toList());
        q.server(() -> lava.forEach(pos -> GielinorMap.level(q).scheduleTick(pos, Fluids.LAVA, 1)));
        q.ticks(FLOWS);
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            QaContext.check(lava.stream().noneMatch(pos -> level.getFluidTicks().hasScheduledTick(pos, Fluids.LAVA)),
                    "the lava around " + spot + " was not told to flow");
            Set<BlockPos> after = lava(level, spot);
            QaContext.check(after.equals(lava), "after " + FLOWS + " ticks, " + after.size() + " blocks around " + spot
                    + " hold lava and not the same " + lava.size());
        });
        q.note(lava.size() + " blocks of lava lie still around " + spot.x() + ", " + spot.z());
    }

    /** All lava at the surface of the land and a little below. */
    private static Set<BlockPos> lava(ServerLevel level, GielinorMap.Spot spot) {
        Set<BlockPos> found = new LinkedHashSet<>();
        int reach = LAVA_CHUNKS * 16;
        for (int x = spot.x() - reach; x < spot.x() + reach; x++) {
            for (int z = spot.z() - reach; z < spot.z() + reach; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                for (int y = top; y > top - LAVA_DEPTH; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getBlockState(pos).is(Blocks.LAVA)) {
                        found.add(pos);
                    }
                }
            }
        }
        return found;
    }

    /** Where a block of lava could run to: anything beside it or under it that is not solid and not still lava. */
    private static List<String> open(ServerLevel level, BlockPos pos) {
        List<String> found = new ArrayList<>();
        for (Direction side : Direction.values()) {
            BlockState beside = level.getBlockState(pos.relative(side));
            FluidState fluid = beside.getFluidState();
            boolean closed = fluid.isEmpty() ? !beside.isAir() && !beside.canBeReplaced() : beside.is(Blocks.LAVA) && fluid.isSource();
            if (side != Direction.UP && !closed) {
                found.add(QaContext.id(beside) + " " + side.getName() + " of " + pos.toShortString());
            }
        }
        return found;
    }
}
