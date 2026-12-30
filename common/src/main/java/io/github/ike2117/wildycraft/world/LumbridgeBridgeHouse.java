package io.github.ike2117.wildycraft.world;

import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.AIR;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.FENCE;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.MID;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.WHITE;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.away;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.barrel;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.post;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.stairs;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.stairsUpsideDown;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * The shelter over the bridge's middle pier: a slate roof on posts, with a bay to each side of the river. A bench is in one, and from the other one looks at
 * the castle. And the kind of roof that the dock's shed has as well.
 */
final class LumbridgeBridgeHouse {
    private static final int[] SIDES = {-1, 1};
    private static final Block SLATE = Blocks.DEEPSLATE_TILE_STAIRS;
    private static final Block SLATE_SLAB = Blocks.DEEPSLATE_TILE_SLAB;

    private LumbridgeBridgeHouse() {
    }

    /** @param c the middle of the pier. The road is at y */
    static void build(LumbridgeBridgeLayout b, int c, int y) {
        LumbridgeBridgeDesign.foot(b, c - 1, 4, y - 1);
        for (int x = c - 1; x <= c + 1; x++) {
            b.alongZ(x, -3, MID - 4, MID + 4, WHITE);
        }
        for (int side : SIDES) {
            bay(b, c, y, side);
            for (int dx : new int[] {-3, 3}) {
                b.column(c + dx, y + 1, y + 3, MID + 3 * side, post());
            }
            // At a narrow river, the boards before the flowers would be in the castle.
            if (side > 0 || c - 1 > LumbridgeBridgePlan.CASTLE_EAST) {
                b.flowerBox(c - 1, c + 1, y, MID + 6 * side, side);
                // Meet the thin edge of the stone brackets with a flat lip under the flower box.
                b.alongX(c - 1, c + 1, y - 1, MID + 6 * side, LumbridgeBridgeLayout.slabOnTop(Blocks.SPRUCE_SLAB));
            }
        }
        // Ivy has got hold of one side of the pier.
        for (int z = MID - 4; z <= MID + 2; z++) {
            double hang = LumbridgeStone.noise(c - 1, 0, z, 2, 17);
            if (hang > 0.45) {
                b.ivy(c - 2, -4 + (int) ((1 - hang) * 5), y - 2, z);
            }
        }
        roof(b, c, y + 4);
        for (int dx = -1; dx <= 1; dx++) {
            b.set(c + dx, y + 1, MID + 4, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        b.set(c - 1, y + 1, MID - 4, barrel(Direction.UP));
        b.set(c - 1, y + 2, MID - 4, Blocks.POTTED_OXEYE_DAISY);
        b.set(c + 1, y + 1, MID - 4, barrel(Direction.SOUTH));
        b.set(c + 1, y + 2, MID - 4, Blocks.WHITE_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3)
                .setValue(BlockStateProperties.LIT, true));
    }

    /** What sticks out to one side, on stone brackets. */
    private static void bay(LumbridgeBridgeLayout b, int c, int y, int side) {
        for (int dx = -2; dx <= 2; dx++) {
            b.set(c + dx, y, MID + 4 * side, b::boards);
            b.set(c + dx, y, MID + 5 * side, post(Axis.X));
        }
        for (int dx = -1; dx <= 1; dx++) {
            b.set(c + dx, y - 1, MID + 5 * side, stairsUpsideDown(Blocks.STONE_BRICK_STAIRS, away(-side)));
            b.set(c + dx, y + 1, MID + 3 * side, AIR);
            b.set(c + dx, y, MID + 3 * side, b::boards);
            b.set(c + dx, y + 1, MID + 5 * side, FENCE);
        }
        for (int way : SIDES) {
            int x = c + 2 * way;
            Direction back = way > 0 ? Direction.WEST : Direction.EAST;
            for (int o = 3; o <= 4; o++) {
                b.set(x, y - 1, MID + o * side, stairsUpsideDown(Blocks.STONE_BRICK_STAIRS, back));
                b.set(x, y + 1, MID + o * side, FENCE);
            }
            b.set(x, y - 1, MID + 5 * side, stairsUpsideDown(Blocks.STONE_BRICK_STAIRS, back));
            b.set(x, y - 2, MID + 3 * side, stairsUpsideDown(Blocks.STONE_BRICK_STAIRS, back));
            b.column(x, y + 1, y + 3, MID + 5 * side, post());
            b.set(x, y + 4, MID + 4 * side, post(Axis.Z));
        }
    }

    /** Over the road, with its eaves at y. A gable to each side of the river stands over each bay. */
    private static void roof(LumbridgeBridgeLayout b, int c, int y) {
        gable(b, new Span(c - 3, c + 3), new Span(MID - 3, MID + 3), y, Axis.X);
        LumbridgeBridgeLayout cross = new LumbridgeBridgeLayout(b.plan());
        gable(cross, new Span(MID - 5, MID + 5), new Span(c - 2, c + 2), y, Axis.Z);
        for (int o = 2; o <= 4; o++) {
            openInto(b, c, y, o);
        }
        for (int x = c - 3; x <= c + 3; x++) {
            for (int o = -6; o <= 6; o++) {
                overlay(b, cross, x, y, o);
            }
        }
        for (int side : SIDES) {
            b.alongX(c - 3, c + 3, y, MID + 3 * side, post(Axis.X));
            b.alongX(c - 2, c + 2, y, MID + 5 * side, post(Axis.X));
            b.set(c, y + 1, MID + 6 * side, wallBanner(away(side)));
            b.alongZ(c + 3 * side, y, MID - 3, MID + 3, post(Axis.Z));
            b.set(c + 4 * side, y + 1, MID, wallBanner(side > 0 ? Direction.EAST : Direction.WEST));
        }
        b.set(c, y + 4, MID, Blocks.DEEPSLATE_TILES);
        b.set(c, y + 5, MID, Blocks.DEEPSLATE_TILE_WALL);
        b.set(c, y + 6, MID, Blocks.LIGHTNING_ROD);
        b.lantern(c, y + 3, MID, 1);
    }

    /** Takes away the main roof below that of the bays. */
    private static void openInto(LumbridgeBridgeLayout b, int c, int y, int o) {
        int main = y + 4 - o;
        for (int side : SIDES) {
            for (int dx = -2; dx <= 2; dx++) {
                if (main < y + 3 - Math.abs(dx)) {
                    b.drop(c + dx, main, MID + o * side);
                    b.drop(c + dx, main - 1, MID + o * side);
                }
            }
        }
    }

    private static void overlay(LumbridgeBridgeLayout b, LumbridgeBridgeLayout cross, int x, int y, int o) {
        for (int up = y + 4 - Math.abs(o); up <= y + 5 && Math.abs(o) >= 2; up++) {
            BlockState state = cross.cell(x, up, MID + o);
            if (state != null) {
                b.set(x, up, MID + o, state);
            }
        }
    }

    static BlockState wallBanner(Direction facing) {
        return Blocks.BLUE_WALL_BANNER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    // ---- Roofs ----

    record Span(int from, int to) {
    }

    /** One roof while it is built: its ridge goes along an axis, and {@code t} is a place along that and {@code s} across. */
    private record Gable(LumbridgeBridgeLayout b, Axis axis) {
        void set(int t, int s, int y, BlockState state) {
            if (axis == Axis.X) {
                b.set(t, y, s, state);
            } else {
                b.set(s, y, t, state);
            }
        }

        Direction up() {
            return axis == Axis.X ? Direction.SOUTH : Direction.EAST;
        }
    }

    /**
     * A roof of slate, with its lowest tiles at y, spruce below and dark oak at its ends. It reaches one block over the walls on all sides, and its ends
     * are filled with planks.
     *
     * @param along  the walls that it goes along
     * @param across the walls that its tiles lie on. An odd number of blocks
     */
    static void gable(LumbridgeBridgeLayout b, Span along, Span across, int y, Axis axis) {
        Gable gable = new Gable(b, axis);
        int steps = (across.to() - across.from()) / 2 + 1;
        for (int step = 0; step <= steps; step++) {
            int left = across.from() - 1 + step;
            int right = across.to() + 1 - step;
            for (int t = along.from() - 1; t <= along.to() + 1; t++) {
                boolean isWall = step > 0 && (t == along.from() || t == along.to());
                for (int s = Math.max(left, across.from()); isWall && s <= Math.min(right, across.to()); s++) {
                    gable.set(t, s, y + step - 1, LumbridgeBridgeLayout.PLANKS);
                }
                boolean isEnd = t < along.from() || t > along.to();
                if (left == right) {
                    ridge(gable, t, left, y + step, isWall, isEnd);
                } else {
                    tiles(gable, t, new Span(left, right), y + step, step > 0 && !isWall ? isEnd ? Blocks.DARK_OAK_STAIRS : Blocks.SPRUCE_STAIRS : null);
                }
            }
        }
    }

    private static void ridge(Gable gable, int t, int s, int y, boolean isWall, boolean isEnd) {
        gable.set(t, s, y, SLATE_SLAB.defaultBlockState());
        if (!isWall) {
            gable.set(t, s, y - 1, isEnd ? post(gable.axis()) : LumbridgeBridgeLayout.beam(gable.axis()));
        }
    }

    private static void tiles(Gable gable, int t, Span at, int y, @Nullable Block below) {
        gable.set(t, at.from(), y, stairs(SLATE, gable.up()));
        gable.set(t, at.to(), y, stairs(SLATE, gable.up().getOpposite()));
        if (below != null) {
            gable.set(t, at.from(), y - 1, stairsUpsideDown(below, gable.up().getOpposite()));
            gable.set(t, at.to(), y - 1, stairsUpsideDown(below, gable.up()));
        }
    }
}
