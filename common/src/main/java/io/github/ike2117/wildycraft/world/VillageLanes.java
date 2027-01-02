package io.github.ike2117.wildycraft.world;

import java.util.List;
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
 * terrain before anything was built alone, never from blocks. So it does not matter which column or which chunk is made first. See {@link VillageSteps}.
 */
final class VillageLanes {
    /** So far beyond the chunk the columns count. That is as far as the terrain is known. */
    private static final int RIM = 16;
    private static final int SIDE = 16 + 2 * RIM;

    private final int minX;
    private final int minZ;
    private final boolean[] isLane = new boolean[SIDE * SIDE];
    /** Those of them that the templates have track in. Only these get boards over water. */
    private final boolean[] isDrawn;
    /** The boxes of the lanes, and where houses, lamps and goods are. */
    private final boolean[] isOpen = new boolean[SIDE * SIDE];
    private final boolean[] isTaken = new boolean[SIDE * SIDE];
    /** The first free block over the terrain. */
    private final int[] land = new int[SIDE * SIDE];
    private final VillageSteps steps;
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
        isDrawn = isLane.clone();
        closeGaps();
        steps = new VillageSteps(SIDE, isLane, land);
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
     * The track is ragged. Columns that it leaves out but touches on two sides count as well, and then those that still lie between two, or there would be holes and
     * notches in the steps. They change only where the lane rises.
     */
    private void closeGaps() {
        for (int i = SIDE; i < SIDE * (SIDE - 1); i++) {
            int beside = (isDrawn[i - 1] ? 1 : 0) + (isDrawn[i + 1] ? 1 : 0) + (isDrawn[i - SIDE] ? 1 : 0) + (isDrawn[i + SIDE] ? 1 : 0);
            isLane[i] |= canFill(i) && beside > 1;
        }
        boolean[] touched = isLane.clone();
        for (int i = SIDE; i < SIDE * (SIDE - 1); i++) {
            isLane[i] |= canFill(i) && (touched[i - 1] && touched[i + 1] || touched[i - SIDE] && touched[i + SIDE]);
        }
    }

    private boolean canFill(int i) {
        return i % SIDE > 0 && i % SIDE < SIDE - 1 && isOpen[i] && !isTaken[i];
    }

    private int index(int x, int z) {
        return (z - minZ) * SIDE + x - minX;
    }

    boolean isLane(int x, int z) {
        return isLane[index(x, z)];
    }

    /** Whether the track itself is there, and not only a gap in it. */
    boolean isDrawn(int x, int z) {
        return isDrawn[index(x, z)];
    }

    int land(int x, int z) {
        return land[index(x, z)];
    }

    /** The first free block over the lane without its stair. That is the land's where no lane is. */
    int raised(int x, int z) {
        return steps.raised(index(x, z));
    }

    /** The first free block over all that is laid there. */
    int top(int x, int z) {
        int i = index(x, z);
        return steps.raised(i) + (steps.hasStair(i) ? 1 : 0);
    }

    /** The stair in a column, or null if the lane is level there. */
    @Nullable VillageStair stair(int x, int z) {
        return steps.stair(index(x, z));
    }
}
