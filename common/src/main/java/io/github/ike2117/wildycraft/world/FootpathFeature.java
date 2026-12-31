package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.FootpathLine.Span;
import io.github.ike2117.wildycraft.world.Footpaths.Stretch;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Lays the part of the {@link Footpaths footpaths} that is in one chunk, once all else in it is finished: snow has fallen, and plants have grown. The ground
 * is cut and filled by a block or two along a path, so that one can walk on it without a jump at every second step.
 */
final class FootpathFeature extends Feature<NoneFeatureConfiguration> {
    private static final int COLUMNS = FootpathChunk.SIDE * FootpathChunk.SIDE;
    /** Half the width of a path without its edge, at its narrowest, and by how much it changes over so many blocks. */
    private static final double NARROW = 1.25;
    private static final double WIDER = 0.6;
    private static final double WAVE = 11;
    private static final double EDGE = 1;
    private static final double RAGGED = 0.55;
    private static final double BOARDS = 1.35;
    /** Mud in the bog has boards if so many columns of the path in a square of this side around it are water. */
    private static final int AROUND = 5;
    private static final int WET_AROUND = 6;
    /** So far beyond the chunk its columns look for that, and the width of all that they see. */
    private static final int RIM = AROUND / 2;
    private static final int WIDE = FootpathChunk.SIDE + 2 * RIM;
    /** The ground's height along a path is the mean of that at so many places to each side, so many blocks apart. */
    private static final int SAMPLES = 3;
    private static final int APART = 2;
    private static final int CUT = 3;
    private static final int FILL = 2;
    private static final int HEADROOM = 3;
    /**
     * Before a bridge, the path comes to its height over so many blocks. With the {@link #SAMPLES} around its other end, this is as far as a chunk may look:
     * 16 blocks, into the one beside it.
     */
    private static final double RAMP = 9;
    /** Structures count with 12 blocks around them, of which these are left to a path. */
    private static final int APRON = -11;
    private static final int LUMBRIDGE = 260;

    /** For each column of a chunk and {@link #RIM} beyond it, the closest path: how far away it is and where on it that is. */
    private static final class Lines {
        private final double[] away = new double[WIDE * WIDE];
        private final double[] along = new double[WIDE * WIDE];
        private final FootpathLine[] lines = new FootpathLine[WIDE * WIDE];
        private final int minX;
        private final int minZ;

        Lines(int minX, int minZ, List<Stretch> stretches) {
            this.minX = minX;
            this.minZ = minZ;
            Arrays.fill(away, Double.MAX_VALUE);
            for (Stretch stretch : stretches) {
                for (int i = stretch.first(); i < stretch.last(); i++) {
                    measure(stretch.line(), i);
                }
            }
        }

        /** Where a column of the chunk is in here. */
        static int place(int column) {
            return (column / FootpathChunk.SIDE + RIM) * WIDE + column % FootpathChunk.SIDE + RIM;
        }

        private void measure(FootpathLine line, int point) {
            double reach = NARROW + WIDER + EDGE;
            double[] xs = line.xs();
            double[] zs = line.zs();
            int west = Math.max(-RIM, Mth.floor(Math.min(xs[point], xs[point + 1]) - reach) - minX);
            int east = Math.min(FootpathChunk.SIDE - 1 + RIM, Mth.floor(Math.max(xs[point], xs[point + 1]) + reach) - minX);
            int north = Math.max(-RIM, Mth.floor(Math.min(zs[point], zs[point + 1]) - reach) - minZ);
            int south = Math.min(FootpathChunk.SIDE - 1 + RIM, Mth.floor(Math.max(zs[point], zs[point + 1]) + reach) - minZ);
            for (int z = north; z <= south; z++) {
                for (int x = west; x <= east; x++) {
                    keep(line, point, x, z);
                }
            }
        }

        private void keep(FootpathLine line, int point, int x, int z) {
            double distance = Footpaths.away(line, point, minX + x + 0.5, minZ + z + 0.5);
            int column = (z + RIM) * WIDE + x + RIM;
            if (distance < away[column]) {
                double part = Footpaths.part(line, point, minX + x + 0.5, minZ + z + 0.5);
                double position = Mth.lerp(part, line.along()[point], line.along()[point + 1]);
                // A faint end does not take columns from a path that it comes to.
                if (position >= line.from() && position <= line.to()) {
                    away[column] = distance;
                    along[column] = position;
                    lines[column] = line;
                }
            }
        }
    }

    FootpathFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        GielinorLands lands = GielinorLands.find(level.getLevel());
        if (lands == null) {
            return false;
        }
        BlockPos origin = context.origin();
        int chunkX = SectionPos.blockToSectionCoord(origin.getX());
        int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
        Footpaths paths = lands.footpaths(level.getLevel());
        if (!FootpathSpurs.mayReach(paths, chunkX, chunkZ)) {
            return false;
        }
        NearbyStructures structures = NearbyStructures.of(level, origin);
        List<Stretch> stretches = new ArrayList<>(paths.near(chunkX, chunkZ).stretches());
        stretches.addAll(FootpathSpurs.around(level, paths, structures));
        if (stretches.isEmpty()) {
            return false;
        }
        FootpathChunk chunk = new FootpathChunk(level, SectionPos.sectionToBlockCoord(chunkX), SectionPos.sectionToBlockCoord(chunkZ));
        List<FootpathCrossing> crossings = crossings(stretches);
        for (int i = 0; i < crossings.size(); i++) {
            FootpathBridge.build(chunk, crossings.get(i));
        }
        Lines near = new Lines(chunk.minX, chunk.minZ, stretches);
        // Before the path covers any of it.
        boolean[] isPool = pools(chunk, near);
        for (int column = 0; column < COLUMNS; column++) {
            int x = chunk.minX + column % FootpathChunk.SIDE;
            int z = chunk.minZ + column / FootpathChunk.SIDE;
            if (near.lines[Lines.place(column)] != null && !isCrossing(crossings, x, z) && !isBuilt(structures, x, z)) {
                tread(chunk, lands, near, column, isPool);
            }
        }
        FootpathMarks.place(chunk, lands, structures, stretches);
        return true;
    }

    /** All crossings of some paths, each once. */
    private static List<FootpathCrossing> crossings(List<Stretch> stretches) {
        List<FootpathCrossing> found = new ArrayList<>();
        for (int i = 0; i < stretches.size(); i++) {
            List<Span> spans = stretches.get(i).line().spans();
            for (int k = 0; k < spans.size(); k++) {
                FootpathCrossing crossing = spans.get(k).crossing();
                if (!found.contains(crossing)) {
                    found.add(crossing);
                }
            }
        }
        return found;
    }

    private static boolean isCrossing(List<FootpathCrossing> crossings, int x, int z) {
        for (int i = 0; i < crossings.size(); i++) {
            if (FootpathBridge.covers(crossings.get(i), x, z)) {
                return true;
            }
        }
        return false;
    }

    /** Whether a structure stands there. The castle's surroundings are for {@link FootpathChunk#isLand} to tell. */
    static boolean isBuilt(NearbyStructures structures, int x, int z) {
        return Math.max(Math.abs(x), Math.abs(z)) > LUMBRIDGE && structures.isNear(x, z, APRON);
    }

    private static void tread(FootpathChunk chunk, GielinorLands lands, Lines near, int column, boolean[] isPool) {
        int place = Lines.place(column);
        FootpathLine line = near.lines[place];
        double along = near.along[place];
        double away = near.away[place];
        int x = chunk.minX + column % FootpathChunk.SIDE;
        int z = chunk.minZ + column / FootpathChunk.SIDE;
        double toBridge = toBridge(line, along);
        // The path is whole right before and behind a bridge even where it fades, or one could not get off the boards.
        double strength = toBridge < RAMP ? 1 : line.strength(along);
        double half = (NARROW + WIDER * wave(line, along)) * (0.5 + 0.5 * strength);
        boolean isEdge = away > half;
        // Patches first, so that a path breaks up instead of turning into dust.
        double luck = 0.6 * FootpathBlocks.luck(Math.floorDiv(x, 3), Math.floorDiv(z, 3), 41) + 0.4 * FootpathBlocks.luck(x, z, 42);
        if (luck > 0.02 + strength || isEdge && (away > half + EDGE || FootpathBlocks.luck(x, z, 43) > RAGGED)) {
            return;
        }
        GielinorBiome biome = lands.land(lands.at(x, z), true);
        int top = chunk.top(x, z);
        if (top == FootpathChunk.NONE || !hasPath(biome)) {
            return;
        }
        FootpathBlocks blocks = FootpathBlocks.of(biome);
        BlockState ground = chunk.get(x, top, z);
        if (FootpathChunk.isWater(ground)) {
            wade(chunk, blocks, x, top, z, away, biome == GielinorBiome.MORYTANIA_SWAMP);
        } else if (FootpathChunk.isLand(ground, x, z)) {
            int height = (int) Math.round(grade(chunk, line, along));
            if (biome == GielinorBiome.MORYTANIA_SWAMP && height <= FootpathLand.WATER && top - height <= CUT && isAmongPools(isPool, place)) {
                bridgeMud(chunk, blocks, x, top, z, away);
                return;
            }
            // A steep bank is cut deeper the closer the bridge is, or there would be a cliff between the two.
            boolean isTooDeep = top - height > CUT + RAMP - toBridge;
            lay(chunk, blocks, x, z, top, isTooDeep ? top : height, isEdge);
        }
    }

    /** How many blocks a place is before or behind the closest crossing, but {@link #RAMP} at the most. */
    private static double toBridge(FootpathLine line, double along) {
        double least = RAMP;
        for (int i = 0; i < line.spans().size(); i++) {
            Span span = line.spans().get(i);
            least = Math.min(least, Math.max(0, Math.max(span.start() - along, along - span.end())));
        }
        return least;
    }

    private static boolean hasPath(GielinorBiome biome) {
        return biome != GielinorBiome.KARAMJA_JUNGLE && biome != GielinorBiome.KARAMJA_VOLCANO && !GielinorClimate.isFossilIsland(biome);
    }

    /** From 0 to 1, softly up and down along a line. */
    private static double wave(FootpathLine line, double along) {
        double at = along / WAVE;
        int step = Mth.floor(at);
        int salt = Mth.floor(line.xs()[0]);
        return Mth.lerp(GielinorClimate.smoothstep(0, 1, at - step), FootpathBlocks.luck(step, salt, 44), FootpathBlocks.luck(step + 1, salt, 44));
    }

    /** The path on dry ground, whose highest block is at {@code top}, at about the height that it has around there. */
    private static void lay(FootpathChunk chunk, FootpathBlocks blocks, int x, int z, int top, int height, boolean isEdge) {
        int y = top;
        if (top > height) {
            chunk.cut(x, top, height, z);
            y = height;
        } else if (top < height && height - top <= FILL && !isEdge) {
            for (y = top; y < height; y++) {
                chunk.put(x, y, z, blocks.below());
            }
        }
        chunk.clear(x, y, z, HEADROOM);
        chunk.put(x, y, z, blocks.surface(x, z, isEdge));
    }

    /** Through water that is not a river's: on boards in the bog and over what is deep, and on stones and gravel through a puddle. */
    private static void wade(FootpathChunk chunk, FootpathBlocks blocks, int x, int surface, int z, double away, boolean isBog) {
        if (away > BOARDS) {
            return;
        }
        chunk.clear(x, surface, z, HEADROOM);
        boolean isPuddle = !isBog && chunk.bed(x, surface, z) == surface - 1;
        chunk.set(x, surface, z, isPuddle ? blocks.stone(x, z).defaultBlockState()
                : boards(blocks));
    }

    /** The boards go on over a bit of mud between pools, as a lone square of earth among them looks like a mistake. */
    private static void bridgeMud(FootpathChunk chunk, FootpathBlocks blocks, int x, int top, int z, double away) {
        if (away > BOARDS) {
            return;
        }
        chunk.cut(x, top, FootpathLand.WATER, z);
        chunk.clear(x, FootpathLand.WATER, z, HEADROOM);
        chunk.set(x, FootpathLand.WATER, z, boards(blocks));
    }

    /** Thick ones, as water in them would let lily pads grow on top. */
    private static BlockState boards(FootpathBlocks blocks) {
        return blocks.slab().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
    }

    /**
     * For each column that a path is close to, whether there is water on it: in this chunk as it is, and beyond it as the bare terrain has it. A path may
     * already lie in the chunk there, or not yet.
     */
    private static boolean[] pools(FootpathChunk chunk, Lines near) {
        boolean[] isPool = new boolean[WIDE * WIDE];
        for (int place = 0; place < isPool.length; place++) {
            int x = chunk.minX + place % WIDE - RIM;
            int z = chunk.minZ + place / WIDE - RIM;
            isPool[place] = near.lines[place] != null && (chunk.has(x, z) ? isPool(chunk, x, z)
                    : chunk.level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) > chunk.level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
        }
        return isPool;
    }

    private static boolean isPool(FootpathChunk chunk, int x, int z) {
        int top = chunk.top(x, z);
        return top != FootpathChunk.NONE && FootpathChunk.isWater(chunk.get(x, top, z));
    }

    /** Whether much of the path around a column of the chunk is water. */
    private static boolean isAmongPools(boolean[] isPool, int place) {
        int wet = 0;
        for (int i = 0; i < AROUND * AROUND; i++) {
            wet += isPool[place + (i / AROUND - RIM) * WIDE + i % AROUND - RIM] ? 1 : 0;
        }
        return wet >= WET_AROUND;
    }

    /** The Y that the path has at a place on a line: that of the ground, but in an even slope to the height of a bridge close to it. */
    private static double grade(FootpathChunk chunk, FootpathLine line, double along) {
        for (int i = 0; i < line.spans().size(); i++) {
            Span span = line.spans().get(i);
            double before = span.start() - along;
            double after = along - span.end();
            if (before > -1 && before < RAMP) {
                return Mth.lerp(Math.max(0, before) / RAMP, span.crossing().near(), ground(chunk, line, span.start() - RAMP));
            }
            if (after > -1 && after < RAMP) {
                return Mth.lerp(Math.max(0, after) / RAMP, span.crossing().far(), ground(chunk, line, span.end() + RAMP));
            }
        }
        return ground(chunk, line, Math.round(along / APART) * APART);
    }

    /** The Y of the ground around a place on a line, evened out. It is that of the bare terrain, which is known in the chunks beside this one, too. */
    private static double ground(FootpathChunk chunk, FootpathLine line, double along) {
        double sum = 0;
        double lowest = Double.MAX_VALUE;
        double highest = -Double.MAX_VALUE;
        for (int i = -SAMPLES; i <= SAMPLES; i++) {
            double height = bare(chunk, line, along + i * APART);
            sum += height;
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }
        return (sum - lowest - highest) / (2 * SAMPLES - 1);
    }

    private static double bare(FootpathChunk chunk, FootpathLine line, double along) {
        double[] ons = line.along();
        int next = Mth.clamp(line.pointAt(along), 0, ons.length - 1);
        int first = ons[next] > along && next > 0 ? next - 1 : Math.min(next, ons.length - 2);
        double part = Mth.clamp((along - ons[first]) / Math.max(1e-6, ons[first + 1] - ons[first]), 0, 1);
        int x = Mth.floor(Mth.lerp(part, line.xs()[first], line.xs()[first + 1]));
        int z = Mth.floor(Mth.lerp(part, line.zs()[first], line.zs()[first + 1]));
        return Math.max(FootpathLand.WATER, chunk.level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1);
    }
}
