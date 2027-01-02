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
import net.minecraft.util.Mth;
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
    /** Two ways to run, two sides to be high, and three widths. */
    private static final int LONG_STEPS = 2 * 2 * 3;
    /** A lane on which eight corners in a row depend on each other, each row from west to east, and how much higher than the lowest its columns are. */
    private static final String[] LONG_ROW = {"000", "100", "001", "000", "000", "001", "100", "000"};
    /** Land on which all eight corners of a row have to look their other way. */
    private static final String[] FORCED_ROW = {"0011111", "0011111", "0011111", "0001111", "0000111", "0000011", "0000001"};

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
        longRow(game);
        q.note(narrowLanes(game) + " of " + (1 << NARROW * NARROW) + " narrow lanes have a corner that cannot be kept");
        for (int seed = 0; seed < SLOPES; seed++) {
            Ground ground = Ground.flat();
            slope(new Random(seed), ground);
            chunksAgree("slope " + seed, ground);
        }
        for (int kind = 0; kind < LONG_STEPS; kind++) {
            chunksAgree("long step " + kind, longStep(kind));
        }
    }

    /** Every stair of it can be kept, though more corners depend on each other than one could try out. */
    private static void longRow(Game game) {
        for (String[] rows : List.of(LONG_ROW, FORCED_ROW)) {
            row(game, rows);
        }
    }

    private static void row(Game game, String[] rows) {
        for (boolean isMirrored : new boolean[] {false, true}) {
            int side = rows.length + 2;
            boolean[] isLane = new boolean[side * side];
            int[] land = new int[side * side];
            for (int z = 0; z < rows.length; z++) {
                String row = isMirrored ? new StringBuilder(rows[z]).reverse().toString() : rows[z];
                for (int x = 0; x < row.length(); x++) {
                    int i = (z + 1) * side + x + 1;
                    isLane[i] = true;
                    land[i] = row.charAt(x) - '0';
                }
            }
            Lane lane = Lane.of(side, isLane, land);
            List<Integer> loose = lane.loose(game);
            QaServerContext.check(loose.isEmpty(), "with many corners in a row, the game changes " + loose.stream().map(lane::describe).toList());
        }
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

    /** Land that reaches one chunk beyond two chunks side by side, and the lanes on it. */
    private record Ground(boolean[] isLane, int[] land) {
        static final int SIDE = WINDOW + CHUNK;

        static Ground flat() {
            return new Ground(new boolean[SIDE * SIDE], new int[SIDE * SIDE]);
        }

        static boolean isInside(int i) {
            int x = i % SIDE;
            int z = i / SIDE;
            return x > 0 && x < SIDE - 1 && z > 0 && z < SIDE - 1;
        }
    }

    /** Two chunks side by side, each of which sees only one chunk farther, have to make the steps of a lane on both as if they saw all of it. */
    private static void chunksAgree(String name, Ground ground) {
        VillageSteps all = new VillageSteps(Ground.SIDE, ground.isLane(), ground.land());
        for (int chunk = 0; chunk < 2; chunk++) {
            VillageSteps seen = window(Ground.SIDE, ground.isLane(), ground.land(), chunk * CHUNK);
            // From the last column to the first, as the order does not matter either.
            for (int i = CHUNK * CHUNK - 1; i >= 0; i--) {
                int x = CHUNK + i % CHUNK;
                int z = CHUNK + i / CHUNK;
                BlockState stair = Lane.stair(seen, z * WINDOW + x);
                BlockState expected = Lane.stair(all, z * Ground.SIDE + x + chunk * CHUNK);
                QaServerContext.check(stair == expected, "chunk " + chunk + " of " + name + " has " + stair + " at " + x + ", " + z + ", not " + expected);
            }
        }
    }

    private static void slope(Random random, Ground ground) {
        int wide = 2 + random.nextInt(4);
        int middle = WINDOW / 2 + CHUNK / 2 - wide / 2;
        double alongX = random.nextDouble() * 1.6 - 0.8;
        double alongZ = random.nextDouble() * 1.6 - 0.8;
        for (int i = 0; i < ground.land().length; i++) {
            int x = i % Ground.SIDE;
            int z = i / Ground.SIDE;
            ground.isLane()[i] = Ground.isInside(i) && (x >= middle && x < middle + wide || z >= CHUNK + 4 && z < CHUNK + 4 + wide);
            ground.land()[i] = (int) Math.floor(alongX * x + alongZ * z + random.nextDouble() * 0.5);
        }
    }

    /**
     * A lane that runs aslant over both chunks, with a step along its middle: a row of corners each of which depends on the next. It goes on straight at both ends, and each chunk
     * sees only one of them. At the other its land ends, which would turn all the corners if that reached so far. Then the two chunks would disagree.
     * kind: which way the lane runs, which side of it is high, and how wide it is.
     */
    private static Ground longStep(int kind) {
        Ground ground = Ground.flat();
        int wide = 2 + (kind >> 2);
        for (int i = 0; i < ground.land().length; i++) {
            int x = (kind & 1) == 0 ? i % Ground.SIDE : Ground.SIDE - 1 - i % Ground.SIDE;
            int across = Mth.clamp(x - CHUNK / 2, 6, WINDOW - CHUNK / 2) - i / Ground.SIDE;
            ground.isLane()[i] = Ground.isInside(i) && Math.abs(across) < wide;
            ground.land()[i] = across > 0 == ((kind & 2) == 0) ? 1 : 0;
        }
        return ground;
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
