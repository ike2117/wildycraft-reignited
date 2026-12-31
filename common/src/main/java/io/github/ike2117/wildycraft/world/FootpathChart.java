package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/** The footpaths of a world as they are planned, for those who want to draw them or to check that the chunks agree. No chunk has to be there. */
public final class FootpathChart {
    private final Footpaths paths;

    /**
     * One line of a path.
     *
     * @param path     the same number for all lines of one path
     * @param isCastle whether it comes from Lumbridge
     * @param isBranch whether it goes off another line
     * @param points   where it is, a few blocks apart
     * @param bridges  where it goes over water
     */
    public record Way(int path, boolean isCastle, boolean isBranch, List<Point> points, List<Bridge> bridges) {
        public double length() {
            return points.get(points.size() - 1).along() - points.get(0).along();
        }
    }

    /** A place on a line, how far along that is, and how well trodden the path is there, from 0 to 1. */
    public record Point(double x, double z, double along, double strength) {
    }

    /** Both ends of a crossing on dry land, and whether it is a footbridge. Otherwise it is stepping stones. */
    public record Bridge(BlockPos from, BlockPos to, boolean isBridge) {
        public int length() {
            return from.atY(0).distManhattan(to.atY(0)) - 1;
        }
    }

    private FootpathChart(Footpaths paths) {
        this.paths = paths;
    }

    /** Fails for any other dimension than Gielinor. */
    public static FootpathChart of(ChunkGenerator generator, RandomState state, LevelHeightAccessor world) {
        return new FootpathChart(GielinorLands.of(state.sampler()).footpaths(generator, state, world));
    }

    /** The Y of the first free block above the ground of a column before there are caves, as the paths know it. */
    public int ground(int x, int z) {
        return paths.land().ground(x, z) + 1;
    }

    /** The lines of all paths that begin in the cells up to some way from the origin. They may go on beyond that. */
    public List<Way> around(int reach) {
        return around(reach, false);
    }

    /** The same, and with {@code isBackwards} from the last cell to the first, for a check that this makes no difference. */
    public List<Way> around(int reach, boolean isBackwards) {
        int cells = Footpaths.cell(reach);
        int side = isBackwards ? -1 : 1;
        List<Way> ways = new ArrayList<>();
        int number = 0;
        for (int x = -cells; x <= cells; x++) {
            for (int z = -cells; z <= cells; z++) {
                int cellX = side * x;
                int cellZ = side * z;
                Footpath path = paths.at(cellX, cellZ);
                if (path != null) {
                    boolean isCastle = cellX == 0 && cellZ == 0;
                    int own = number++;
                    path.lines().forEach(line -> ways.add(way(own, isCastle, line)));
                }
            }
        }
        return ways;
    }

    private static Way way(int number, boolean isCastle, FootpathLine line) {
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < line.count(); i++) {
            if (line.isShown(i)) {
                points.add(new Point(line.xs()[i], line.zs()[i], line.along()[i], line.strength(line.along()[i])));
            }
        }
        return new Way(number, isCastle, line.isFork(), points, line.spans().stream().map(span -> bridge(span.crossing())).toList());
    }

    private static Bridge bridge(FootpathCrossing crossing) {
        return new Bridge(new BlockPos(crossing.x(), crossing.near(), crossing.z()),
                new BlockPos(crossing.blockX(crossing.length(), 0), crossing.far(), crossing.blockZ(crossing.length(), 0)), crossing.isBridge());
    }
}
