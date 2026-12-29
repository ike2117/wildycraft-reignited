package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorLogBlock;
import java.util.List;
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
 * What the regions of Gielinor look like, always from the same places, so that a change can be compared with what was there
 * before. The places fit the seed of the tests' world.
 */
final class GielinorLookTests {
    private static final int VIEW = 10;
    private static final List<String> LOGS = List.of("willow_log", "yew_log", "bleached_log", "charred_log", "maple_log", "palm_log", "magic_log");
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
                Shot.over("river_lum", -150, 12, -400, 20, 14), Shot.over("woods", -80, 26, 328, 0, 30),
                Shot.over("woods_eye", -120, 2, 340, 0, 0));
    }

    static void wilderness(QaContext q) {
        shoot(q, "wilderness", Shot.over("overview", -960, 14, -1030, 0, 22), Shot.over("eye", -960, 2, -1014, 0, 4),
                Shot.over("charred_tree", -946, 3, -988, 180, -8),
                Shot.at("lava_river", -1040, 110, -650, 120, 18), Shot.at("volcano", -1200, 120, -755, 126, 8));
    }

    static void fossilIsland(QaContext q) {
        shoot(q, "fossil_island", Shot.at("overview", 1985, 190, 1170, 0, 45), Shot.over("coast", 1318, 10, 1230, 0, 12),
                Shot.over("valley", 1700, 18, 1100, 0, 20), Shot.over("eye", 1700, 4, 1130, 25, 4),
                Shot.over("mounds", 1600, 18, 1000, 45, 28), Shot.over("mounds_eye", 1650, 4, 1200, 135, 5));
        shoot(q, "fossil_island", Shot.over("mushrooms", 2190, 3, 1085, 45, -3), Shot.over("mushroom_underside", 2180, 3, 1100, -45, -48),
                Shot.over("swamp", 1950, 18, 1540, 0, 22), Shot.over("swamp_eye", 1930, 5, 1640, 90, 8),
                Shot.over("tar", 1960, 9, 1680, 150, 18));
    }

    static void kandarin(QaContext q) {
        shoot(q, "kandarin", Shot.over("overview", -1600, 16, 868, 0, 22), Shot.over("road", -1600, 16, 1200, 0, 22),
                Shot.over("eye", -1480, 3, 1620, 90, 3));
    }

    static void tirannwn(QaContext q) {
        shoot(q, "tirannwn", Shot.at("overview", 1800, 150, -832, 0, 22), Shot.over("eye", 1800, 3, -800, 90, 3),
                Shot.at("magic_tree", 1983, 99, 67, 90, -8));
    }

    static void morytania(QaContext q) {
        shoot(q, "morytania", Shot.over("swamp", 1200, 16, 208, 0, 22), Shot.over("swamp_eye", 1200, 3, 240, 0, 3),
                Shot.over("forest", 640, 16, 1168, 0, 22), Shot.over("forest_eye", 640, 3, 1200, 90, 3));
    }

    static void desert(QaContext q) {
        shoot(q, "desert", Shot.over("overview", 400, 16, -1312, 0, 22), Shot.over("oasis", 928, 30, -520, 0, 26),
                Shot.over("oasis_eye", 928, 4, -465, 0, 6));
    }

    static void karamja(QaContext q) {
        shoot(q, "karamja", Shot.over("overview", 450, 16, -2592, 0, 22), Shot.over("eye", 450, 3, -2560, 0, 3),
                Shot.over("beach", 705, 3, -2408, -90, 6), Shot.over("volcano", 136, 45, -2030, 180, 8));
    }

    static void north(QaContext q) {
        shoot(q, "north", Shot.over("fremennik", 240, 16, 2368, 0, 22), Shot.over("fremennik_eye", 250, 3, 2400, 90, 3),
                Shot.over("peaks", 300, 3, 2250, -140, -14),
                Shot.over("trolls", -480, 16, 928, 0, 22), Shot.over("trolls_eye", -480, 3, 1000, 0, 3));
    }

    static void varlamore(QaContext q) {
        shoot(q, "varlamore", Shot.over("overview", 1760, 16, -1792, 0, 22), Shot.over("eye", 1800, 3, -1700, 0, 3));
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
