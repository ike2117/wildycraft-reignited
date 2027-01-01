package io.github.ike2117.wildycraft.world;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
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
 * <p>A lane rises by one block from column to column at most, also to those at its corners. Where the land rises by more, the columns before that are
 * raised, and dips are filled up. Wherever a lane then rises by one, a {@link VillageStair} lies, whose high quarters are as high as the next column.
 */
final class VillageLanes {
    /** So many columns before a rise are raised at most. */
    static final int LONGEST = 12;
    /** So far beyond the chunk the columns count: three for its stair and those that decide how that looks, one for gaps, and those that raise them. That is as far as the terrain is known. */
    private static final int RIM = LONGEST + 4;
    private static final int SIDE = 16 + 2 * RIM;
    /** From a column to those beside it. */
    private static final int[] ALONG_X = {-1, 1};
    private static final int[] ALONG_Z = {-SIDE, SIDE};
    private static final int[] BESIDE = {-1, 1, -SIDE, SIDE};

    private final int minX;
    private final int minZ;
    private final boolean[] isLane = new boolean[SIDE * SIDE];
    /** The boxes of the lanes, and where houses, lamps and goods are. */
    private final boolean[] isOpen = new boolean[SIDE * SIDE];
    private final boolean[] isTaken = new boolean[SIDE * SIDE];
    /** The first free block over the terrain, and over what a lane is raised to. */
    private final int[] land = new int[SIDE * SIDE];
    private final int[] raised;
    private final VillageStyle style;

    VillageLanes(WorldGenLevel level, List<StructurePiece> pieces, BoundingBox area, VillageStyle style) {
        this.style = style;
        minX = area.minX() - RIM;
        minZ = area.minZ() - RIM;
        for (int i = 0; i < SIDE * SIDE; i++) {
            land[i] = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, minX + i % SIDE, minZ + i / SIDE);
        }
        StructureTemplateManager templates = level.getLevel().getStructureManager();
        for (StructurePiece piece : pieces) {
            if (!piece.getBoundingBox().intersects(minX, minZ, minX + SIDE - 1, minZ + SIDE - 1)) {
                continue;
            }
            if (GielinorVillageStructure.isRigid(piece)) {
                fill(isTaken, piece.getBoundingBox());
            } else if (piece instanceof PoolElementStructurePiece part && part.getElement() instanceof SinglePoolElement element) {
                fill(isOpen, piece.getBoundingBox());
                draw(VillagePiece.template(element, templates), part);
            }
        }
        closeGaps();
        raised = land.clone();
        raise();
    }

    private void draw(StructureTemplate template, PoolElementStructurePiece piece) {
        StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(piece.getRotation());
        // See VillagePiece.template.
        synchronized (template) {
            for (Block block : style.lane().track()) {
                mark(isLane, template, piece, turned, block);
            }
            for (Block block : style.lane().goods()) {
                mark(isTaken, template, piece, turned, block);
            }
            mark(isTaken, template, piece, turned, style.lamp().foot());
        }
    }

    private void mark(boolean[] marks, StructureTemplate template, PoolElementStructurePiece piece, StructurePlaceSettings turned, Block block) {
        for (StructureTemplate.StructureBlockInfo found : template.filterBlocks(piece.getPosition(), turned, block)) {
            int x = found.pos().getX() - minX;
            int z = found.pos().getZ() - minZ;
            if (x >= 0 && x < SIDE && z >= 0 && z < SIDE) {
                marks[z * SIDE + x] = true;
            }
        }
    }

    private void fill(boolean[] marks, BoundingBox box) {
        for (int z = Math.max(box.minZ() - minZ, 0); z <= Math.min(box.maxZ() - minZ, SIDE - 1); z++) {
            for (int x = Math.max(box.minX() - minX, 0); x <= Math.min(box.maxX() - minX, SIDE - 1); x++) {
                marks[z * SIDE + x] = true;
            }
        }
    }

    /**
     * The track is ragged. Columns that it leaves out but touches on two sides count as well, or there would be holes and notches in the steps. They change only where
     * the lane rises.
     */
    private void closeGaps() {
        boolean[] drawn = isLane.clone();
        for (int z = 1; z < SIDE - 1; z++) {
            for (int x = 1; x < SIDE - 1; x++) {
                int i = z * SIDE + x;
                int beside = (drawn[i - 1] ? 1 : 0) + (drawn[i + 1] ? 1 : 0) + (drawn[i - SIDE] ? 1 : 0) + (drawn[i + SIDE] ? 1 : 0);
                isLane[i] |= isOpen[i] && !isTaken[i] && beside > 1;
            }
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
                    int high = quarters(before, i);
                    // What no stair fits into is a dip, and filled up.
                    raised[i] = Math.max(highestBeside(before, i) - 1, before[i] + (high == 0 || VillageStair.isStair(high) && !isBetween(before, i) ? 0 : 1));
                }
            }
        }
    }

    /** Whether the lane is higher on two sides across from each other. */
    private boolean isBetween(int[] heights, int i) {
        return isHigher(heights, i, i - 1) && isHigher(heights, i, i + 1) || isHigher(heights, i, i - SIDE) && isHigher(heights, i, i + SIDE);
    }

    /** The highest of a column and the 8 around it, as far as the lane leads there. So steps down a slope that is aslant hang together. */
    private int highestBeside(int[] heights, int i) {
        int highest = heights[i];
        for (int next : BESIDE) {
            highest = isLane[i + next] ? Math.max(highest, heights[i + next]) : highest;
        }
        for (int alongZ : ALONG_Z) {
            for (int alongX : ALONG_X) {
                highest = isJoined(i, alongX, alongZ) ? Math.max(highest, heights[i + alongX + alongZ]) : highest;
            }
        }
        return highest;
    }

    /** Whether one can get to a column at the corner over one of the two between. */
    private boolean isJoined(int i, int alongX, int alongZ) {
        return isLane[i + alongX + alongZ] && (isLane[i + alongX] || isLane[i + alongZ]);
    }

    private boolean isHigher(int[] heights, int from, int to) {
        return isLane[to] && heights[to] > heights[from];
    }

    /** Which quarters of a column touch a higher one. See {@link VillageStair}. */
    private int quarters(int[] heights, int i) {
        return quarter(heights, i, 1, -SIDE, VillageStair.NORTH_EAST) | quarter(heights, i, 1, SIDE, VillageStair.SOUTH_EAST)
                | quarter(heights, i, -1, SIDE, VillageStair.SOUTH_WEST) | quarter(heights, i, -1, -SIDE, VillageStair.NORTH_WEST);
    }

    private int quarter(int[] heights, int i, int alongX, int alongZ, int quarter) {
        boolean isHigh = isHigher(heights, i, i + alongX) || isHigher(heights, i, i + alongZ)
                || isJoined(i, alongX, alongZ) && isHigher(heights, i, i + alongX + alongZ);
        return isHigh ? quarter : 0;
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
        int i = index(x, z);
        return raised[i] + (isLane[i] && VillageStair.isStair(quarters(raised, i)) ? 1 : 0);
    }

    /** The stair in a column, or null if the lane is level there. */
    @Nullable VillageStair stair(int x, int z) {
        int i = index(x, z);
        int high = isLane[i] ? quarters(raised, i) : 0;
        // Stairs at outer corners go by what those beside them usually are, and those at inner corners by how the outer ones then turned out.
        return VillageStair.of(high, VillageStair.isInner(high) ? way -> facing(i, way) : way -> usual(i, way));
    }

    /** From the column beside one, or 0 if nothing there is at the same height. */
    private int quartersBeside(int i, Direction way) {
        int beside = i + way.getStepX() + way.getStepZ() * SIDE;
        return isLane[beside] && raised[beside] == raised[i] ? quarters(raised, beside) : 0;
    }

    private @Nullable Direction usual(int i, Direction way) {
        return VillageStair.usual(quartersBeside(i, way));
    }

    private @Nullable Direction facing(int i, Direction way) {
        int high = quartersBeside(i, way);
        if (!VillageStair.isOuter(high)) {
            return VillageStair.usual(high);
        }
        int beside = i + way.getStepX() + way.getStepZ() * SIDE;
        VillageStair stair = VillageStair.of(high, next -> usual(beside, next));
        return stair == null ? null : stair.facing();
    }
}
