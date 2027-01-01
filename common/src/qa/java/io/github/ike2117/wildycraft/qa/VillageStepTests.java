package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.VillageStair;
import io.github.ike2117.wildycraft.world.VillageSteps;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Whether the game keeps the stairs of a lane as they are made, on land of every small shape. Server-safe. */
final class VillageStepTests {
    private static final BlockState STAIRS = Blocks.COBBLESTONE_STAIRS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** Land of 4 x 4 columns, each of them low or high. */
    private static final int WIDE = 4;
    /** So much level lane around that. */
    private static final int LEVEL = 4;
    /** A lane that is no larger than the land that is tried. All ways to make its corners are tried as well. */
    private static final int NARROW = 3;
    private static final int CHUNK = 16;
    private static final int WINDOW = 3 * CHUNK;
    private static final int SLOPES = 300;

    /** What the game makes of a stair between four blocks, asked only once for each. */
    private static final class Game {
        private final Map<List<BlockState>, Boolean> known = new HashMap<>();

        boolean keeps(List<BlockState> around) {
            return known.computeIfAbsent(around, Game::ask);
        }

        private static boolean ask(List<BlockState> around) {
            BlockState stair = around.get(0);
            LevelAccessor level = (LevelAccessor) Proxy.newProxyInstance(VillageStepTests.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                    (self, method, arguments) -> method.getReturnType() == BlockState.class ? at(around, (BlockPos) arguments[0]) : null);
            return Block.updateFromNeighbourShapes(stair, level, BlockPos.ZERO) == stair;
        }

        private static BlockState at(List<BlockState> around, BlockPos pos) {
            for (Direction way : Direction.Plane.HORIZONTAL) {
                if (pos.equals(BlockPos.ZERO.relative(way))) {
                    return around.get(1 + way.get2DDataValue());
                }
            }
            return pos.equals(BlockPos.ZERO) ? around.get(0) : AIR;
        }
    }

    /** A lane over some land, and the stairs on it, or null where it is level. */
    private record Lane(int side, VillageSteps steps, BlockState[] stairs) {
        static Lane of(int side, boolean[] isLane, int[] land) {
            VillageSteps steps = new VillageSteps(side, isLane, land);
            BlockState[] stairs = new BlockState[side * side];
            for (int i = 0; i < stairs.length; i++) {
                stairs[i] = stair(steps, i);
            }
            return new Lane(side, steps, stairs);
        }

        static BlockState stair(VillageSteps steps, int i) {
            VillageStair stair = steps.stair(i);
            return stair == null ? null : stair.on(STAIRS);
        }

        /** The stairs that the game would change. */
        List<Integer> loose(Game game) {
            List<Integer> loose = new ArrayList<>();
            for (int i = 0; i < stairs.length; i++) {
                if (stairs[i] != null && !game.keeps(around(i))) {
                    loose.add(i);
                }
            }
            return loose;
        }

        private List<BlockState> around(int i) {
            BlockState[] around = new BlockState[5];
            around[0] = stairs[i];
            for (int way = 0; way < 4; way++) {
                Direction to = Direction.from2DDataValue(way);
                int next = i + to.getStepX() + to.getStepZ() * side;
                around[1 + way] = stairs[next] != null && steps.raised(next) == steps.raised(i) ? stairs[next] : AIR;
            }
            return Arrays.asList(around);
        }

        /** Whether the game would keep all if only the corners were made in another way. */
        boolean canBeKept(Game game) {
            List<Integer> corners = new ArrayList<>();
            for (int i = 0; i < stairs.length; i++) {
                if (stairs[i] != null && VillageLanes.turned(stairs[i]) != stairs[i]) {
                    corners.add(i);
                }
            }
            for (int ways = 0; ways < 1 << corners.size(); ways++) {
                BlockState[] others = stairs.clone();
                for (int corner = 0; corner < corners.size(); corner++) {
                    int i = corners.get(corner);
                    others[i] = (ways >> corner & 1) == 0 ? stairs[i] : VillageLanes.turned(stairs[i]);
                }
                if (new Lane(side, steps, others).loose(game).isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        String describe(int i) {
            return i % side + ", " + i / side + ": " + stairs[i];
        }
    }

    private VillageStepTests() {
    }

    static void steps(QaServerContext q) {
        Game game = new Game();
        // Four corners that each depend on the next, all the way around.
        raisedCorners(game);
        everyLand(game);
        q.note(narrowLanes(game) + " of " + (1 << NARROW * NARROW) + " narrow lanes have a corner that cannot be kept");
        chunksAgree();
    }

    private static void raisedCorners(Game game) {
        Lane lane = lane(WIDE, LEVEL, 0b1001_0000_0000_1001);
        List<Integer> loose = lane.loose(game);
        QaServerContext.check(loose.isEmpty(), "with four raised corners, the game changes " + loose.stream().map(lane::describe).toList());
    }

    /** All columns that are not the edge of the square are lane. */
    private static Lane lane(int size, int level, int high) {
        int side = size + 2 * level;
        boolean[] isLane = new boolean[side * side];
        int[] land = new int[side * side];
        for (int i = 0; i < side * side; i++) {
            isLane[i] = i % side > 0 && i % side < side - 1 && i / side > 0 && i / side < side - 1;
        }
        for (int i = 0; i < size * size; i++) {
            land[(i / size + level) * side + i % size + level] = high >> i & 1;
        }
        return Lane.of(side, isLane, land);
    }

    private static void everyLand(Game game) {
        int wrong = 0;
        String first = "";
        for (int high = 0; high < 1 << WIDE * WIDE; high++) {
            Lane lane = lane(WIDE, LEVEL, high);
            List<Integer> loose = lane.loose(game);
            if (!loose.isEmpty() && wrong++ == 0) {
                first = Integer.toBinaryString(high) + " at " + lane.describe(loose.get(0));
            }
        }
        QaServerContext.check(wrong == 0, "the game changes stairs on " + wrong + " lands, first on " + first);
    }

    /** At the edge of a lane, there may be no stair that a corner would need beside it. Returns how many lanes have such a corner. */
    private static int narrowLanes(Game game) {
        int lost = 0;
        for (int high = 0; high < 1 << NARROW * NARROW; high++) {
            Lane lane = lane(NARROW, 1, high);
            if (!lane.loose(game).isEmpty()) {
                QaServerContext.check(!lane.canBeKept(game), "the game would keep other corners on " + Integer.toBinaryString(high));
                lost++;
            }
        }
        return lost;
    }

    /** Two chunks side by side, each of which sees only one chunk farther, have to make the steps of a crossing that lies between them as if they saw all of it. */
    private static void chunksAgree() {
        int side = WINDOW + CHUNK;
        for (int seed = 0; seed < SLOPES; seed++) {
            Random random = new Random(seed);
            boolean[] isLane = new boolean[side * side];
            int[] land = new int[side * side];
            slope(random, side, isLane, land);
            VillageSteps all = new VillageSteps(side, isLane, land);
            for (int chunk = 0; chunk < 2; chunk++) {
                VillageSteps seen = window(side, isLane, land, chunk * CHUNK);
                // From the last column to the first, as the order does not matter either.
                for (int i = CHUNK * CHUNK - 1; i >= 0; i--) {
                    int x = CHUNK + i % CHUNK;
                    int z = CHUNK + i / CHUNK;
                    BlockState stair = Lane.stair(seen, z * WINDOW + x);
                    BlockState expected = Lane.stair(all, z * side + x + chunk * CHUNK);
                    QaServerContext.check(stair == expected, "chunk " + chunk + " of slope " + seed + " has " + stair + " at " + x + ", " + z + ", not " + expected);
                }
            }
        }
    }

    private static void slope(Random random, int side, boolean[] isLane, int[] land) {
        int wide = 2 + random.nextInt(4);
        int middle = WINDOW / 2 + CHUNK / 2 - wide / 2;
        double alongX = random.nextDouble() * 1.6 - 0.8;
        double alongZ = random.nextDouble() * 1.6 - 0.8;
        for (int i = 0; i < side * side; i++) {
            int x = i % side;
            int z = i / side;
            boolean isInside = x > 0 && x < side - 1 && z > 0 && z < side - 1;
            isLane[i] = isInside && (x >= middle && x < middle + wide || z >= CHUNK + 4 && z < CHUNK + 4 + wide);
            land[i] = (int) Math.floor(alongX * x + alongZ * z + random.nextDouble() * 0.5);
        }
    }

    /** What is known of the land around one chunk. */
    private static VillageSteps window(int side, boolean[] isLane, int[] land, int from) {
        boolean[] isLaneThere = new boolean[WINDOW * WINDOW];
        int[] landThere = new int[WINDOW * WINDOW];
        for (int i = 0; i < WINDOW * WINDOW; i++) {
            int there = i / WINDOW * side + i % WINDOW + from;
            isLaneThere[i] = isLane[there] && i % WINDOW > 0 && i % WINDOW < WINDOW - 1 && i / WINDOW > 0 && i / WINDOW < WINDOW - 1;
            landThere[i] = land[there];
        }
        return new VillageSteps(WINDOW, isLaneThere, landThere);
    }
}
