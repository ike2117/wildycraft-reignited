package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * What Misthalin, the Wilderness and Fossil Island look like, always from the same places, so that a change can be compared
 * with what was there before. And that the Wilderness's lava stays where it is. The places fit the seed of the tests' world.
 */
final class GielinorLookTests {
    private static final int VIEW = 10;
    /** Chunks to each side of the place where lava is looked at. */
    private static final int LAVA_CHUNKS = 4;
    /** The bends of a river of lava, and a web of cracks. */
    private static final GielinorMap.Spot RIVER = new GielinorMap.Spot(-1125, 1790);
    private static final GielinorMap.Spot CRACKS = new GielinorMap.Spot(-1290, 1200);
    private static final int FLOWS = 100;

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
                Shot.over("woods_eye", 56, 3, -376, -20, 0));
    }

    static void wilderness(QaContext q) {
        shoot(q, "wilderness", Shot.over("overview", -1300, 14, 1164, 0, 22), Shot.over("eye", -1300, 2, 1180, 0, 4),
                Shot.at("lava_river", -1135, 96, 1700, 0, 18), Shot.at("volcano", -1080, 120, 1860, 0, 8));
    }

    static void fossilIsland(QaContext q) {
        shoot(q, "fossil_island", Shot.at("overview", -1000, 170, 150, 0, 55), Shot.over("coast", -1100, 10, -100, 0, 12),
                Shot.over("valley", -900, 18, 380, 0, 20), Shot.over("eye", -952, 4, 334, 25, 4),
                Shot.over("mushrooms", -1010, 4, 262, 45, -3));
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

    /** Rivers and cracks hold lava, and none of it runs out even when it is told to look for a way. */
    static void wildernessLava(QaContext q) {
        for (GielinorMap.Spot spot : List.of(RIVER, CRACKS)) {
            boolean river = spot.equals(RIVER);
            try (GielinorVisit visit = new GielinorVisit(q, LAVA_CHUNKS + 2)) {
                q.gameMode(GameType.SPECTATOR);
                visit.go(spot.x() + 0.5, 110, spot.z() + 0.5, 0, 60);
                List<BlockPos> lava = q.server(() -> surfaceLava(GielinorMap.level(q), spot));
                QaContext.check(lava.size() > (river ? 1500 : 150), "only " + lava.size() + " columns of lava around " + spot);
                List<String> open = q.server(() -> lava.stream().flatMap(pos -> open(GielinorMap.level(q), pos).stream()).toList());
                QaContext.check(open.isEmpty(), open.size() + " ways out for the lava around " + spot + ": " + open.stream().limit(8).toList());
                q.server(() -> lava.forEach(pos -> GielinorMap.level(q).scheduleTick(pos, Fluids.LAVA, 1)));
                q.ticks(FLOWS);
                List<BlockPos> after = q.server(() -> surfaceLava(GielinorMap.level(q), spot));
                QaContext.equal(after.size(), lava.size(), "columns of lava around " + spot + " after " + FLOWS + " ticks");
                q.note(lava.size() + " columns of lava lie still around " + spot.x() + ", " + spot.z());
            }
        }
    }

    /** The top of every column that has lava at its surface. */
    private static List<BlockPos> surfaceLava(ServerLevel level, GielinorMap.Spot spot) {
        List<BlockPos> found = new ArrayList<>();
        int reach = LAVA_CHUNKS * 16;
        for (int x = spot.x() - reach; x < spot.x() + reach; x++) {
            for (int z = spot.z() - reach; z < spot.z() + reach; z++) {
                BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (level.getBlockState(top).is(Blocks.LAVA)) {
                    found.add(top);
                }
            }
        }
        return found;
    }

    /** Where the lava of a column could run to: anything beside it or under it that is not solid and not still lava. */
    private static List<String> open(ServerLevel level, BlockPos top) {
        List<String> found = new ArrayList<>();
        for (BlockPos pos = top; level.getBlockState(pos).is(Blocks.LAVA) && pos.getY() > 0; pos = pos.below()) {
            for (Direction side : Direction.values()) {
                BlockState beside = level.getBlockState(pos.relative(side));
                FluidState fluid = beside.getFluidState();
                boolean closed = fluid.isEmpty() ? !beside.isAir() && !beside.canBeReplaced() : beside.is(Blocks.LAVA) && fluid.isSource();
                if (side != Direction.UP && !closed) {
                    found.add(QaContext.id(beside) + " " + side.getName() + " of " + pos.toShortString());
                }
            }
        }
        return found;
    }
}
