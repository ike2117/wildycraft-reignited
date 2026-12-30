package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.Supplier;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.jetbrains.annotations.Nullable;

/**
 * The footpaths of one world: many small ones and a few long ones with branches, each on its own, with land between them that has none. They follow from the
 * seed and the noise alone, so every chunk finds the same ones, and {@link FootpathFeature} lays its part of them.
 *
 * <p>All threads share what has been worked out, as one path is a lot of work compared to a chunk's part of it. What is shared never changes.
 */
public final class Footpaths {
    /** Between two paths that come close to each other, so much land is left without any. */
    private static final double GAP = 120;
    private static final double SHORTEST = 150;
    private static final double SHORTEST_BRANCH = 80;
    private static final double FADE = 45;
    /** How far from a chunk a line may be to matter for it. */
    private static final int MARGIN = 10;

    private final Supplier<FootpathLand> land;
    /** What each cell would have if it were alone, and what it has. */
    private final Shared planned = new Shared();
    private final Shared settled = new Shared();
    private final ThreadLocal<Near> last = new ThreadLocal<>();

    /** Points of a line that are close to a chunk. */
    record Stretch(FootpathLine line, int first, int last) {
    }

    /** All that is close to one chunk. */
    record Near(int chunkX, int chunkZ, List<Stretch> stretches) {
    }

    /** What some cells have. One thread works each of them out, and others that need it meanwhile wait for that. */
    private static final class Shared {
        /** A power of 2. */
        private static final int SIDE = 16;
        private final AtomicReferenceArray<Cell> cells = new AtomicReferenceArray<>(SIDE * SIDE);
        private final Object[] locks = new Object[SIDE * SIDE];

        private record Cell(int x, int z, @Nullable Footpath path) {
        }

        Shared() {
            for (int i = 0; i < locks.length; i++) {
                locks[i] = new Object();
            }
        }

        @Nullable Footpath at(int x, int z, LandCells.Maker<Footpath> maker) {
            int slot = x & SIDE - 1 | (z & SIDE - 1) * SIDE;
            Cell cell = cells.get(slot);
            if (cell != null && cell.x() == x && cell.z() == z) {
                return cell.path();
            }
            synchronized (locks[slot]) {
                cell = cells.get(slot);
                if (cell == null || cell.x() != x || cell.z() != z) {
                    cell = new Cell(x, z, maker.make(x, z));
                    cells.set(slot, cell);
                }
                return cell.path();
            }
        }
    }

    Footpaths(GielinorLands lands, ChunkGenerator generator, RandomState state, LevelHeightAccessor world) {
        ThreadLocal<FootpathLand> own = ThreadLocal.withInitial(() -> new FootpathLand(lands, generator, state, world));
        this.land = own::get;
    }

    FootpathLand land() {
        return land.get();
    }

    static int cell(double block) {
        return Mth.floor(block / FootpathPlanner.CELL + 0.5);
    }

    // ---- What there is ----

    private @Nullable Footpath plan(int cellX, int cellZ) {
        return planned.at(cellX, cellZ, (x, z) -> new FootpathPlanner(land.get()).plan(x, z));
    }

    /** The path of a cell, or null. */
    @Nullable Footpath at(int cellX, int cellZ) {
        return settled.at(cellX, cellZ, this::settle);
    }

    /** Ends a path before it comes close to another one that goes first. That one may end earlier for the sake of a third, but chunks need not agree on that. */
    private @Nullable Footpath settle(int cellX, int cellZ) {
        Footpath own = plan(cellX, cellZ);
        if (own == null) {
            return null;
        }
        List<FootpathLine> others = new ArrayList<>();
        // The cells of two paths that meet may have one between them.
        for (int i = 0; i < 25; i++) {
            Footpath other = i == 12 ? null : plan(cellX + i % 5 - 2, cellZ + i / 5 - 2);
            if (other != null && other.rank() < own.rank()) {
                others.addAll(other.lines());
            }
        }
        FootpathLine main = cut(own.main(), own.anchor(), others);
        if (main == null || main.length() < SHORTEST) {
            return null;
        }
        List<Footpath.Branch> branches = new ArrayList<>();
        for (Footpath.Branch branch : own.branches()) {
            boolean isJoined = branch.isApart() || branch.position() > main.from() + FADE && branch.position() < main.to() - FADE;
            FootpathLine line = isJoined ? cut(branch.line(), 0, others) : null;
            if (line != null && line.length() >= SHORTEST_BRANCH) {
                branches.add(new Footpath.Branch(line, branch.position(), branch.isApart()));
            }
        }
        return Footpath.of(own.rank(), own.anchor(), main, branches);
    }

    /** A line as far as it goes from its anchor without coming close to others, or null if the anchor itself is. */
    private static @Nullable FootpathLine cut(FootpathLine line, double anchor, List<FootpathLine> others) {
        FootpathLine cut = line;
        for (FootpathLine other : others) {
            cut = cut == null || areFar(cut, other) ? cut : cutOff(cut, anchor, other);
        }
        return cut;
    }

    private static @Nullable FootpathLine cutOff(FootpathLine line, double anchor, FootpathLine other) {
        double from = line.from();
        double to = line.to();
        for (int i = 0; i < line.count(); i++) {
            double position = line.along()[i];
            if (position < from || position > to || !isClose(line.xs()[i], line.zs()[i], other)) {
                continue;
            }
            if (Math.abs(position - anchor) < FADE) {
                return null;
            }
            from = position < anchor ? position : from;
            to = position > anchor ? position : to;
        }
        double first = from > line.from() ? FootpathPlanner.beforeWater(line, anchor, -1, from) : from;
        double last = to < line.to() ? FootpathPlanner.beforeWater(line, anchor, 1, to) : to;
        return line.between(first, last, first > line.from() ? FADE : line.fadeIn(), last < line.to() ? FADE : line.fadeOut());
    }

    private static boolean areFar(FootpathLine one, FootpathLine other) {
        double ownX = one.xs()[one.count() / 2] - other.xs()[other.count() / 2];
        double ownZ = one.zs()[one.count() / 2] - other.zs()[other.count() / 2];
        // Nothing on a line is farther from its middle than half its length.
        return Math.hypot(ownX, ownZ) > (one.along()[one.count() - 1] + other.along()[other.count() - 1]) / 2 + GAP + MARGIN;
    }

    private static boolean isClose(double x, double z, FootpathLine other) {
        for (int i = 0; i < other.count(); i += 4) {
            if (other.isShown(i) && Mth.square(other.xs()[i] - x) + Mth.square(other.zs()[i] - z) < GAP * GAP) {
                return true;
            }
        }
        return false;
    }

    // ---- Around a place ----

    /** Whether the middle of a path is no more than so many blocks from a column, up to {@link #MARGIN}, for what may not stand on it. */
    public static boolean isBeside(WorldGenLevel level, int x, int z, double distance) {
        GielinorLands lands = GielinorLands.find(level.getLevel());
        return lands != null && lands.footpaths(level.getLevel()).isBeside(x, z, distance);
    }

    private boolean isBeside(int x, int z, double distance) {
        List<Stretch> stretches = near(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)).stretches();
        for (int k = 0; k < stretches.size(); k++) {
            Stretch stretch = stretches.get(k);
            FootpathLine line = stretch.line();
            for (int i = stretch.first(); i < stretch.last(); i++) {
                if (away(line, i, x + 0.5, z + 0.5) < distance && line.strength(line.along()[i]) > FootpathLine.FAINT) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The distance to a line between one point and the next. */
    static double away(FootpathLine line, int point, double x, double z) {
        double part = part(line, point, x, z);
        double awayX = x - Mth.lerp(part, line.xs()[point], line.xs()[point + 1]);
        double awayZ = z - Mth.lerp(part, line.zs()[point], line.zs()[point + 1]);
        return Math.sqrt(awayX * awayX + awayZ * awayZ);
    }

    /** How far from one point to the next the place on the line is that is the closest to another one, from 0 to 1. */
    static double part(FootpathLine line, int point, double x, double z) {
        double dx = line.xs()[point + 1] - line.xs()[point];
        double dz = line.zs()[point + 1] - line.zs()[point];
        double way = dx * dx + dz * dz;
        return way <= 0 ? 0 : Mth.clamp(((x - line.xs()[point]) * dx + (z - line.zs()[point]) * dz) / way, 0, 1);
    }

    /** What is close to a chunk. Each thread remembers it for the last one, as many trees of it ask. */
    Near near(int chunkX, int chunkZ) {
        Near known = last.get();
        if (known == null || known.chunkX() != chunkX || known.chunkZ() != chunkZ) {
            known = new Near(chunkX, chunkZ, around(chunkX, chunkZ, MARGIN));
            last.set(known);
        }
        return known;
    }

    /** The parts of all paths that are no more than so many blocks from a chunk, along X or Z. */
    List<Stretch> around(int chunkX, int chunkZ, int margin) {
        double x = SectionPos.sectionToBlockCoord(chunkX) + 8;
        double z = SectionPos.sectionToBlockCoord(chunkZ) + 8;
        double reach = 8 + margin;
        List<Stretch> found = List.of();
        for (int i = 0; i < 9; i++) {
            int cellX = cell(x) + i % 3 - 1;
            int cellZ = cell(z) + i / 3 - 1;
            // Most cells' paths are elsewhere, and then what is around those does not matter.
            Footpath plan = plan(cellX, cellZ);
            Footpath path = plan == null || !isWithin(plan, x, z, reach) ? null : at(cellX, cellZ);
            if (path != null) {
                found = found.isEmpty() ? new ArrayList<>() : found;
                for (FootpathLine line : path.lines()) {
                    stretch(line, x, z, reach, found);
                }
            }
        }
        return found;
    }

    private static boolean isWithin(Footpath path, double x, double z, double reach) {
        for (int i = 0; i < path.lines().size(); i++) {
            if (hasPoint(path.lines().get(i), x, z, reach)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasPoint(FootpathLine line, double x, double z, double reach) {
        double[] xs = line.xs();
        double[] zs = line.zs();
        for (int i = 0; i < xs.length; i++) {
            if (Math.abs(xs[i] - x) <= reach && Math.abs(zs[i] - z) <= reach) {
                return true;
            }
        }
        return false;
    }

    private static void stretch(FootpathLine line, double x, double z, double reach, List<Stretch> found) {
        int first = -1;
        int count = line.count();
        for (int i = 0; i <= count; i++) {
            boolean isNear = i < count && line.isShown(i) && Math.abs(line.xs()[i] - x) <= reach && Math.abs(line.zs()[i] - z) <= reach;
            if (isNear && first < 0) {
                first = i;
            } else if (!isNear && first >= 0) {
                found.add(new Stretch(line, Math.max(0, first - 1), Math.min(count - 1, i)));
                first = -1;
            }
        }
    }
}
