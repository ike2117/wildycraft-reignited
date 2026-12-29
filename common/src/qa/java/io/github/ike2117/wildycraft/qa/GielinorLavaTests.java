package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Server-safe test checking that the Wilderness's lava stays where it is. */
final class GielinorLavaTests {
    /** Chunks to each side of the place where lava is looked at. */
    private static final int LAVA_CHUNKS = 4;
    /** The end of a river of lava, its bends, where it falls from the volcano, and a web of cracks. */
    private static final GielinorMap.Spot POOL = new GielinorMap.Spot(-1070, -675);
    private static final GielinorMap.Spot RIVER = new GielinorMap.Spot(-1160, -734);
    private static final GielinorMap.Spot FALLS = new GielinorMap.Spot(-1282, -804);
    private static final GielinorMap.Spot CRACKS = new GielinorMap.Spot(-1360, -1164);
    private static final int FLOWS = 100;
    private static final int LAVA_DEPTH = 6;

    private GielinorLavaTests() {
    }

    /** Rivers and cracks hold lava, and none of it runs out even when every block of it is told to look for a way. */
    static void wildernessLava(QaServerContext q) {
        for (GielinorMap.Spot spot : List.of(POOL, RIVER, FALLS, CRACKS)) {
            try (GielinorChunks land = GielinorChunks.ticking(q, spot, LAVA_CHUNKS * 16)) {
                liesStill(q, spot, spot.equals(CRACKS) ? 150 : 1500);
            }
        }
    }

    private static void liesStill(QaServerContext q, GielinorMap.Spot spot, int least) {
        Set<BlockPos> lava = q.server(() -> lava(GielinorMap.level(q), spot));
        QaServerContext.check(lava.size() > least, "only " + lava.size() + " blocks of lava around " + spot);
        List<String> open = q.server(() -> lava.stream().flatMap(pos -> open(GielinorMap.level(q), pos).stream()).toList());
        QaServerContext.check(open.isEmpty(), open.size() + " ways out for the lava around " + spot + ": " + open.stream().limit(8).toList());
        q.server(() -> lava.forEach(pos -> GielinorMap.level(q).scheduleTick(pos, Fluids.LAVA, 1)));
        q.ticks(FLOWS);
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            QaServerContext.check(lava.stream().noneMatch(pos -> level.getFluidTicks().hasScheduledTick(pos, Fluids.LAVA)),
                    "the lava around " + spot + " was not told to flow");
            Set<BlockPos> after = lava(level, spot);
            QaServerContext.check(after.equals(lava), "after " + FLOWS + " ticks, " + after.size() + " blocks around " + spot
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
                found.add(QaServerContext.id(beside) + " " + side.getName() + " of " + pos.toShortString());
            }
        }
        return found;
    }
}
