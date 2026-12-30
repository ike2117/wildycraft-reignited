package io.github.ike2117.wildycraft.qa;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

/** Check the actual stair corners after the game has joined neighbouring blocks, including across chunk boundaries. */
final class LumbridgeStairs {
    private LumbridgeStairs() {
    }

    static void check(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof StairBlock)) {
            return;
        }
        Half half = state.getValue(BlockStateProperties.HALF);
        for (Direction side : List.of(Direction.EAST, Direction.SOUTH)) {
            BlockPos next = pos.relative(side);
            BlockState other = level.getBlockState(next);
            if (other.getBlock() instanceof StairBlock && other.getValue(BlockStateProperties.HALF) == half) {
                double y = half == Half.BOTTOM ? 0.75 : 0.25;
                int a = edge(state.getCollisionShape(level, pos).toAabbs(), side, y);
                int b = edge(other.getCollisionShape(level, next).toAabbs(), side.getOpposite(), y);
                QaServerContext.check(a == b, "broken stair join at " + pos + " " + side + ": " + state + " and " + other);
            }
        }
    }

    /** Both quarters of the shaped half must meet their counterparts along the shared edge. */
    private static int edge(List<AABB> boxes, Direction side, double y) {
        int mask = 0;
        for (int i = 0; i < 2; i++) {
            double along = 0.25 + 0.5 * i;
            double x = side.getStepX() == 0 ? along : 0.5 + side.getStepX() * 0.25;
            double z = side.getStepZ() == 0 ? along : 0.5 + side.getStepZ() * 0.25;
            for (AABB box : boxes) {
                if (box.contains(x, y, z)) {
                    mask |= 1 << i;
                }
            }
        }
        return mask;
    }
}
