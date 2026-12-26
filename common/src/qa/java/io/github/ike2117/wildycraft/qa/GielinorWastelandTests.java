package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** The ground of the Wilderness: broad and calm to look at, and hard but never impossible to cross. The places fit the test world's seed. */
final class GielinorWastelandTests {
    private static final int CHUNKS = 10;
    private static final int SIDE = 16 * CHUNKS;
    private static final int COLUMNS = SIDE * SIDE;
    /** In percent: columns with the same ground as the next one, except at lava, whose cracks are meant to be there. With them it was 75 when the owner found that the ground changed too often. */
    private static final int CALM = 85;
    /** In thousandths: columns from which one cannot walk away. The mouths of steep caves are among them. */
    private static final int TRAPS = 6;
    /** In thousandths: steps higher than one block between two columns, without which there would be no obstacles. */
    private static final int WALLS = 15;
    /** Cinder with fronts and badlands, a volcano's foot, and the dark rock of the volcanic land. */
    private static final List<GielinorMap.Spot> PLACES = List.of(new GielinorMap.Spot(-960, -1014), new GielinorMap.Spot(-1200, -700),
            new GielinorMap.Spot(-1360, -1164));

    /** The highest block of the ground in each column, without trees. */
    private record Land(int[] heights, Block[] tops) {
    }

    private GielinorWastelandTests() {
    }

    static void ground(QaContext q) {
        for (GielinorMap.Spot spot : PLACES) {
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
            QaContext.check(100 * same > CALM * solid, "the ground around " + spot + " changes too often: " + 100 * same / solid);
            QaContext.check(1000 * walls > WALLS * pairs, "too few obstacles around " + spot + ": " + 1000 * walls / pairs);
            QaContext.check(1000 * trapped < TRAPS * COLUMNS, trapped + " columns around " + spot + " are traps");
        }
    }

    private static Land survey(QaContext q, GielinorMap.Spot spot) {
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
