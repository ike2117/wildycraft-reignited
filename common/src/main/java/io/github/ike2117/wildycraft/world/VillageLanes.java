package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.mixin.SinglePoolElementAccessor;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jetbrains.annotations.Nullable;

/**
 * How high the lanes of a village lie in one chunk, so that one can walk up them everywhere. It follows from the templates of the lanes and from the
 * terrain before anything was built alone, never from blocks. So it does not matter which column or which chunk is made first.
 *
 * <p>A lane rises by one block from column to column at most. Where the land rises by more, the columns before that are raised. Wherever a lane then rises
 * by one, a stair may lie, whose upper half is as high as the next column.
 */
final class VillageLanes {
    /** What lanes are drawn with. */
    private static final List<Block> TRACK = List.of(Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT);
    private static final List<Direction> WAYS = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    /** So many columns before a rise are raised at most. */
    private static final int LONGEST = 13;
    /** So far beyond the chunk the columns count: a lamp's arm, two more for its stair, and those that raise them. That is as far as the terrain is known. */
    private static final int RIM = LONGEST + 3;
    private static final int SIDE = 16 + 2 * RIM;

    private final int minX;
    private final int minZ;
    private final boolean[] isLane = new boolean[SIDE * SIDE];
    /** The first free block over the terrain, and over what a lane is raised to. */
    private final int[] land = new int[SIDE * SIDE];
    private final int[] raised;

    VillageLanes(WorldGenLevel level, List<StructurePiece> pieces, BoundingBox area) {
        minX = area.minX() - RIM;
        minZ = area.minZ() - RIM;
        for (int i = 0; i < SIDE * SIDE; i++) {
            land[i] = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, minX + i % SIDE, minZ + i / SIDE);
        }
        StructureTemplateManager templates = level.getLevel().getStructureManager();
        for (StructurePiece piece : pieces) {
            if (piece.getBoundingBox().intersects(minX, minZ, minX + SIDE - 1, minZ + SIDE - 1) && !GielinorVillageStructure.isRigid(piece)
                    && piece instanceof PoolElementStructurePiece part && part.getElement() instanceof SinglePoolElement element) {
                draw(((SinglePoolElementAccessor) element).wildycraft$getTemplate().map(templates::getOrCreate, own -> own), part);
            }
        }
        raised = land.clone();
        raise();
    }

    private void draw(StructureTemplate template, PoolElementStructurePiece piece) {
        StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(piece.getRotation());
        // A template keeps what it was asked for in a plain map, and other mods may have several threads build chunks.
        synchronized (template) {
            for (Block track : TRACK) {
                template.filterBlocks(piece.getPosition(), turned, track).forEach(block -> mark(block.pos().getX() - minX, block.pos().getZ() - minZ));
            }
        }
    }

    private void mark(int x, int z) {
        if (x >= 0 && x < SIDE && z >= 0 && z < SIDE) {
            isLane[z * SIDE + x] = true;
        }
    }

    /** Each round goes one column farther from where the land rises. */
    private void raise() {
        for (int round = 0; round < LONGEST; round++) {
            raiseBeside(raised.clone());
        }
    }

    private void raiseBeside(int[] before) {
        for (int z = 1; z < SIDE - 1; z++) {
            for (int x = 1; x < SIDE - 1; x++) {
                int i = z * SIDE + x;
                if (isLane[i]) {
                    int alongX = Math.max(lane(before, i - 1), lane(before, i + 1));
                    int alongZ = Math.max(lane(before, i - SIDE), lane(before, i + SIDE));
                    raised[i] = Math.max(before[i], Math.max(alongX, alongZ));
                }
            }
        }
    }

    /** What a lane at one place asks of the columns beside it. */
    private int lane(int[] heights, int index) {
        return isLane[index] ? heights[index] - 1 : Integer.MIN_VALUE;
    }

    private int index(int x, int z) {
        return (z - minZ) * SIDE + x - minX;
    }

    boolean isLane(int x, int z) {
        return isLane[index(x, z)];
    }

    int land(int x, int z) {
        return land[index(x, z)];
    }

    /** The first free block over the lane without its stair. That is the land's where no lane is. */
    int raised(int x, int z) {
        return raised[index(x, z)];
    }

    /** The first free block over all that is laid there. */
    int top(int x, int z) {
        return raised(x, z) + (stair(x, z) == null ? 0 : 1);
    }

    private boolean rises(int x, int z, Direction way) {
        int next = index(x + way.getStepX(), z + way.getStepZ());
        return isLane[index(x, z)] && isLane[next] && raised[next] > raised[index(x, z)];
    }

    /**
     * Which way a stair in a column leads up, or null if there is none. A dip between two higher columns is left as it is, unless the lane rises on from one
     * of them: the stair there would be too high to get up on.
     */
    @Nullable Direction stair(int x, int z) {
        Direction dip = null;
        boolean isNeeded = false;
        for (Direction way : WAYS) {
            if (!rises(x, z, way)) {
                continue;
            }
            if (!rises(x, z, way.getOpposite())) {
                return way;
            }
            dip = way;
            for (Direction on : WAYS) {
                isNeeded |= rises(x + way.getStepX(), z + way.getStepZ(), on);
            }
        }
        return isNeeded ? dip : null;
    }
}
