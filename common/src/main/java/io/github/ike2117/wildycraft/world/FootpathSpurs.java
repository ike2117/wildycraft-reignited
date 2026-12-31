package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.Footpaths.Stretch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

/**
 * Short ways from a footpath to a structure that happens to stand close to it. Which structures there are is only known once chunks are made, so these are
 * not among the {@link Footpaths}. They follow from the path and the place of the structure alone, so all chunks agree about them.
 */
final class FootpathSpurs {
    /** As far as one goes. With half a structure, that is less than the 8 chunks within which a chunk knows of those. */
    private static final int FARTHEST = 80;
    /** How far from a chunk a path may be that has a way off it into that. */
    static final int REACH = FARTHEST + SectionPos.SECTION_SIZE;
    /** From the middle of the chunk where a village starts, places in chunks that know of it, with the width of a path to spare. */
    private static final int KNOWN = 124;
    private static final int CLOSEST = 8;
    /** Structures count with 12 blocks around them, and a way ends this far inside of that. */
    private static final int INSIDE = 9;
    private static final int LUMBRIDGE = 300;
    private static final int POINTS = 16;
    /** Ground that rises by more than this for each block of the way is too steep. */
    private static final double STEEP = 0.7;
    private static final double FROM_LAVA = 6;
    private static final double SWAY = 0.16;
    private static final double FADE = 9;

    private FootpathSpurs() {
    }

    /** Whether there is a path so close to a chunk that it or a way off it may be in that. */
    static boolean mayReach(Footpaths paths, int chunkX, int chunkZ) {
        return !paths.around(chunkX, chunkZ, REACH).isEmpty();
    }

    static List<Stretch> around(WorldGenLevel level, Footpaths paths, NearbyStructures structures) {
        List<Stretch> found = new ArrayList<>();
        for (StructureStart structure : structures.wholeStarts()) {
            BoundingBox box = structure.getBoundingBox();
            int x = (box.minX() + box.maxX()) / 2;
            int z = (box.minZ() + box.maxZ()) / 2;
            FootpathLine line = Math.max(Math.abs(x), Math.abs(z)) < LUMBRIDGE ? null : spur(level, paths, box, x, z);
            if (line != null && isKnown(structure, line)) {
                found.add(new Stretch(line, 0, line.count() - 1));
            }
        }
        return found;
    }

    /**
     * Whether all chunks that a way to a village goes through know of that, also where it bends aside. A village may end far from where it starts, unlike all
     * other structures.
     */
    private static boolean isKnown(StructureStart structure, FootpathLine line) {
        if (!(structure.getStructure() instanceof GielinorVillageStructure)) {
            return true;
        }
        int x = structure.getChunkPos().getMiddleBlockX();
        int z = structure.getChunkPos().getMiddleBlockZ();
        for (int i = 0; i < line.count(); i++) {
            if (Math.max(Math.abs(line.xs()[i] - x), Math.abs(line.zs()[i] - z)) >= KNOWN) {
                return false;
            }
        }
        return true;
    }

    private static @Nullable FootpathLine spur(WorldGenLevel level, Footpaths paths, BoundingBox box, int middleX, int middleZ) {
        double[] start = null;
        double least = Double.MAX_VALUE;
        for (Stretch stretch : paths.around(SectionPos.blockToSectionCoord(middleX), SectionPos.blockToSectionCoord(middleZ), 2 * FARTHEST)) {
            FootpathLine line = stretch.line();
            for (int i = stretch.first(); i <= stretch.last(); i++) {
                double x = line.xs()[i];
                double z = line.zs()[i];
                double away = Math.hypot(x - end(x, box.minX(), box.maxX()), z - end(z, box.minZ(), box.maxZ()));
                boolean isOnBridge = isOnBridge(line, line.along()[i]);
                if (away < least && !isOnBridge && line.strength(line.along()[i]) > FootpathLine.FAINT) {
                    least = away;
                    start = new double[] {x, z};
                }
            }
        }
        if (start == null || least > FARTHEST || least < CLOSEST) {
            return null;
        }
        FootpathLine line = line(start, end(start[0], box.minX(), box.maxX()), end(start[1], box.minZ(), box.maxZ()), least);
        return isEasy(level, paths.land(), line) ? line : null;
    }

    /** The closest place along X or Z that is in a structure's surroundings. */
    private static double end(double from, int min, int max) {
        return Mth.clamp(from, min + INSIDE, max - INSIDE);
    }

    private static boolean isOnBridge(FootpathLine line, double along) {
        return line.spans().stream().anyMatch(span -> along > span.start() - INSIDE && along < span.end() + INSIDE);
    }

    /** Bends to one side and then to the other. */
    private static FootpathLine line(double[] start, double toX, double toZ, double way) {
        double[] xs = new double[POINTS];
        double[] zs = new double[POINTS];
        double[] along = new double[POINTS];
        double sway = SWAY * (2 * FootpathBlocks.luck(Mth.floor(toX), Mth.floor(toZ), 61) - 1);
        for (int i = 0; i < POINTS; i++) {
            double part = (double) i / (POINTS - 1);
            double aside = sway * (StrictMath.sin(Math.PI * part) + 0.6 * StrictMath.sin(2 * Math.PI * part));
            xs[i] = Mth.lerp(part, start[0], toX) - aside * (toZ - start[1]);
            zs[i] = Mth.lerp(part, start[1], toZ) + aside * (toX - start[0]);
            along[i] = i == 0 ? 0 : along[i - 1] + Math.hypot(xs[i] - xs[i - 1], zs[i] - zs[i - 1]);
        }
        double fade = Math.min(FADE, way / 3);
        return new FootpathLine(xs, zs, along, List.of(), 0, along[POINTS - 1], 0, fade, true);
    }

    private static boolean isEasy(WorldGenLevel level, FootpathLand land, FootpathLine line) {
        WildernessLava lava = WildernessLava.of(level);
        double last = land.height(line.xs()[0], line.zs()[0]);
        for (int i = 1; i < POINTS; i++) {
            double x = line.xs()[i];
            double z = line.zs()[i];
            double height = land.height(x, z);
            if (height < FootpathLand.WET || Math.abs(height - last) > STEEP * (line.along()[i] - line.along()[i - 1]) || land.isBarred(x, z, height)
                    || lava.isNear(Mth.floor(x), Mth.floor(z), FROM_LAVA)) {
                return false;
            }
            last = height;
        }
        return true;
    }
}
