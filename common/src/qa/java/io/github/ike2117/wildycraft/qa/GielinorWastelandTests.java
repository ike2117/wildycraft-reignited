package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.feature.CraterShape;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** The ground of the Wilderness: broad and calm to look at, and hard but never impossible to cross. */
final class GielinorWastelandTests {
    private static final int CHUNKS = 10;
    private static final int SIDE = 16 * CHUNKS;
    private static final int COLUMNS = SIDE * SIDE;
    /** In percent: columns with the same ground as the next one, except at lava, whose cracks are meant to be there. With them it was 75 when the owner found that the ground changed too often. */
    private static final int CALM = 85;
    /** In thousandths: columns from which one cannot walk away. The mouths of steep caves are among them. */
    private static final int TRAPS = 8;
    /** In thousandths: steps higher than one block between two columns, without which there would be no obstacles. */
    private static final int WALLS = 15;
    private static final int CRATERS = 160;
    /** Craters with a molten core to visit, at most, at this grid of places, so many blocks apart. */
    private static final int CORES = 48;
    private static final int APART = 48;
    private static final int SEARCHED = 300;
    /** In every Wilderness, a number below this is a molten core: see WarCratersFeature. */
    private static final int GLOWING = 30;
    /** How many chunks away a structure may start that keeps a crater off it, as in NearbyStructures. */
    private static final int STARTS = 8;
    private static final int UNEVEN = 2;
    private static final int BY_SLOPES = 2;
    private static final int LEAST_LAVA = 4;
    private static final int SIDES = 32;
    /** Cinder with fronts and badlands, a volcano's foot, and the dark rock of the volcanic land. */
    private static List<GielinorMap.Spot> places(QaServerContext q) {
        GielinorMap map = GielinorMap.known(q);
        return List.of(map.inside(GielinorBiome.WILDERNESS), GielinorLavaTests.river(q).get(0), q.server(() -> GielinorLavaTests.cracks(GielinorMap.level(q), map)));
    }

    /** The highest block of the ground in each column, without trees. */
    private record Land(int[] heights, Block[] tops) {
    }

    private GielinorWastelandTests() {
    }

    static void ground(QaServerContext q) {
        for (GielinorMap.Spot spot : places(q)) {
            Land land = survey(q, spot);
            int same = 0;
            int walls = 0;
            int pairs = 0;
            int solid = 0;
            for (int i = 0; i < COLUMNS; i++) {
                if (i % SIDE > 0) {
                    pairs++;
                    boolean lava = land.tops()[i] == Blocks.LAVA || land.tops()[i - 1] == Blocks.LAVA;
                    solid += lava ? 0 : 1;
                    same += !lava && land.tops()[i] == land.tops()[i - 1] ? 1 : 0;
                    walls += Math.abs(land.heights()[i] - land.heights()[i - 1]) > 1 ? 1 : 0;
                }
            }
            int trapped = COLUMNS - free(land.heights());
            q.note("around " + spot + ": " + 100 * same / solid + " of 100 columns like the next one, " + 1000 * walls / pairs
                    + " of 1000 at a wall, " + trapped + " of " + COLUMNS + " without a way out");
            QaServerContext.check(100 * same > CALM * solid, "the ground around " + spot + " changes too often: " + 100 * same / solid);
            QaServerContext.check(1000 * walls > WALLS * pairs, "too few obstacles around " + spot + ": " + 1000 * walls / pairs);
            QaServerContext.check(1000 * trapped < TRAPS * COLUMNS, trapped + " columns around " + spot + " are traps");
        }
    }

    /**
     * The molten core of a crater has a level floor. The lava that comes first once left pillars of old ground beside it. A crater right
     * beside water or a steep slope may keep some, as nothing is dug there.
     */
    static void moltenCraters(QaServerContext q) throws ReflectiveOperationException {
        Class<?> feature = Class.forName("io.github.ike2117.wildycraft.world.feature.WarCratersFeature");
        Class<?> field = Class.forName("io.github.ike2117.wildycraft.world.feature.Battlefield");
        Method craters = feature.getDeclaredMethod("craters", field);
        Constructor<?> battlefield = field.getDeclaredConstructor(WorldGenLevel.class, BlockPos.class);
        craters.setAccessible(true);
        battlefield.setAccessible(true);
        List<BlockPos> middles = q.server(() -> {
            Set<BlockPos> found = new LinkedHashSet<>();
            Set<BlockPos> displaced = new LinkedHashSet<>();
            for (int i = 0; i < SEARCHED * SEARCHED && found.size() < CORES; i++) {
                BlockPos chunk = new BlockPos((i % SEARCHED - SEARCHED / 2) * APART, 0, (i / SEARCHED - SEARCHED / 2) * APART);
                for (Object crater : (List<?>) craters.invoke(null, battlefield.newInstance(GielinorMap.level(q), chunk))) {
                    if ((int) QaReflect.get(crater, "glow") < GLOWING) {
                        BlockPos middle = new BlockPos((int) QaReflect.get(crater, "x"), 0, (int) QaReflect.get(crater, "z"));
                        int reach = CraterShape.reach((int) QaReflect.get(crater, "radius"));
                        (isByStructure(GielinorMap.level(q), middle, reach) ? displaced : found).add(middle);
                    }
                }
            }
            q.note("no craters beside structures at " + displaced);
            return List.copyOf(found);
        });
        int cores = 0;
        List<String> uneven = new ArrayList<>();
        for (BlockPos middle : middles) {
            cores += q.server(() -> isMolten(GielinorMap.level(q), middle, uneven)) ? 1 : 0;
        }
        q.note(cores + " of " + middles.size() + " craters have lava in the middle, uneven are " + uneven);
        QaServerContext.check(uneven.size() <= BY_SLOPES, "molten cores that are not level: " + uneven);
        QaServerContext.check(cores >= LEAST_LAVA, "only " + cores + " of " + middles.size() + " craters have lava in the middle");
    }

    /** Whether a structure keeps a crater from being dug. The feature only knows about those while it makes a chunk, so its list here has such craters too. */
    private static boolean isByStructure(ServerLevel level, BlockPos middle, int reach) {
        int side = 2 * STARTS + 1;
        for (int i = 0; i < side * side; i++) {
            int x = (middle.getX() >> 4) + i % side - STARTS;
            int z = (middle.getZ() >> 4) + i / side - STARTS;
            for (StructureStart start : level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
                BoundingBox box = start.getBoundingBox();
                if (start.isValid() && box.intersects(middle.getX() - reach, middle.getZ() - reach, middle.getX() + reach, middle.getZ() + reach)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether there is lava in a crater's middle, and not only magma, as where the ground was uneven. If there is, all that surely belongs to its core should be about as high. */
    private static boolean isMolten(ServerLevel level, BlockPos middle, List<String> uneven) {
        for (int i = 0; i < 9; i++) {
            // The chunks around it as well, as each of them digs its own part of the crater.
            level.getChunk((middle.getX() >> 4) + i % 3 - 1, (middle.getZ() >> 4) + i / 3 - 1);
        }
        int floor = ground(level, middle.getX(), middle.getZ());
        if (!level.getBlockState(middle.atY(floor)).is(Blocks.LAVA)) {
            return false;
        }
        for (int i = 0; i < 9; i++) {
            int height = ground(level, middle.getX() + i % 3 - 1, middle.getZ() + i / 3 - 1);
            if (Math.abs(height - floor) > UNEVEN) {
                uneven.add(middle.toShortString() + " at " + floor + " with " + height + " right beside its middle");
                return true;
            }
        }
        return true;
    }

    /** The highest block of the ground or lava in a column. */
    private static int ground(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        while (pos.getY() > level.getSeaLevel() - 60 && level.getFluidState(pos).isEmpty() && !GroundBlocks.isEarth(level.getBlockState(pos))) {
            pos.move(Direction.DOWN);
        }
        return pos.getY();
    }

    /** No crater is round: neither its edge nor its rim, which is broken somewhere. And from everywhere in it one can walk out. */
    static void craterShapes(QaServerContext q) {
        int round = 0;
        double[] blend = new double[2];
        for (int seed = 0; seed < CRATERS; seed++) {
            int radius = 4 + seed % 16;
            CraterShape shape = new CraterShape(RandomSource.create(seed), radius);
            double nearest = Double.MAX_VALUE;
            double farthest = 0;
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            for (int side = 0; side < SIDES; side++) {
                double cos = Math.cos(2 * Math.PI * side / SIDES);
                double sin = Math.sin(2 * Math.PI * side / SIDES);
                double edge = 0;
                double rim = 0;
                for (double out = 0; out < CraterShape.reach(radius); out += 0.25) {
                    double rise = shape.rise(out * cos, out * sin, 0, 0);
                    edge = rise < -0.1 * radius ? out : edge;
                    rim = Math.max(rim, rise);
                }
                nearest = Math.min(nearest, edge);
                farthest = Math.max(farthest, edge);
                lowest = Math.min(lowest, rim);
                highest = Math.max(highest, rim);
            }
            round += farthest < 1.25 * nearest ? 1 : 0;
            QaServerContext.check(lowest < 0.07 * radius && highest > 2 * lowest, "the rim of crater " + seed + " is " + lowest + " to " + highest);
            blend[0] += nearest / radius / CRATERS;
            blend[1] += farthest / radius / CRATERS;
            int trapped = COLUMNS - free(alone(shape));
            QaServerContext.equal(trapped, 0, "columns without a way out of crater " + seed);
        }
        q.note("the edges of " + CRATERS + " craters are " + blend[0] + " to " + blend[1] + " radii from the middle, and " + round + " are nearly round");
        QaServerContext.check(round * 20 < CRATERS, round + " of " + CRATERS + " craters are nearly round");
    }

    /** The heights of even land with one crater in its middle. */
    private static int[] alone(CraterShape shape) {
        int[] heights = new int[COLUMNS];
        for (int i = 0; i < COLUMNS; i++) {
            heights[i] = (int) Math.floor(shape.rise(i % SIDE - SIDE / 2, i / SIDE - SIDE / 2, 0, 0) + 0.5);
        }
        return heights;
    }

    private static Land survey(QaServerContext q, GielinorMap.Spot spot) {
        Land land = new Land(new int[COLUMNS], new Block[COLUMNS]);
        for (int chunk = 0; chunk < CHUNKS * CHUNKS; chunk++) {
            int chunkX = (spot.x() >> 4) - CHUNKS / 2 + chunk % CHUNKS;
            int chunkZ = (spot.z() >> 4) - CHUNKS / 2 + chunk / CHUNKS;
            int first = chunk % CHUNKS * 16 + chunk / CHUNKS * 16 * SIDE;
            // One chunk at a time, so that the game does not stand still for long.
            q.server(() -> survey(GielinorMap.level(q), chunkX, chunkZ, first, land));
        }
        return land;
    }

    private static void survey(ServerLevel level, int chunkX, int chunkZ, int first, Land land) {
        level.getChunk(chunkX, chunkZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            pos.set((chunkX << 4) + (i & 15), 0, (chunkZ << 4) + (i >> 4));
            pos.setY(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1);
            while (pos.getY() > level.getSeaLevel() - 60 && level.getFluidState(pos).isEmpty() && !GroundBlocks.isEarth(level.getBlockState(pos))) {
                pos.move(Direction.DOWN);
            }
            int index = first + (i & 15) + (i >> 4) * SIDE;
            land.heights()[index] = pos.getY();
            land.tops()[index] = level.getBlockState(pos).getBlock();
        }
    }

    /** From how many columns one can walk to the edge of the land, with steps up of one block at most. Lava counts as ground here. */
    private static int free(int[] heights) {
        boolean[] free = new boolean[COLUMNS];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < COLUMNS; i++) {
            int x = i % SIDE;
            int z = i / SIDE;
            if (x == 0 || z == 0 || x == SIDE - 1 || z == SIDE - 1) {
                free[i] = true;
                queue.add(i);
            }
        }
        int count = queue.size();
        // Every column is added once at most.
        for (int next = 0; next < COLUMNS && !queue.isEmpty(); next++) {
            int to = queue.remove();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int x = to % SIDE + side.getStepX();
                int z = to / SIDE + side.getStepZ();
                int from = x + z * SIDE;
                if (x >= 0 && z >= 0 && x < SIDE && z < SIDE && !free[from] && heights[to] - heights[from] <= 1) {
                    free[from] = true;
                    queue.add(from);
                    count++;
                }
            }
        }
        return count;
    }
}
