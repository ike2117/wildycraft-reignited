package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * The old war's craters along its front lines: wide ones, each with a few shell holes around it. A crater lies across several
 * chunks, and each of them digs its own part: see {@link Battlefield}. No two have the same {@link CraterShape}, and whoever falls
 * into one can walk out on the side that has slid down.
 */
public final class WarCratersFeature extends Feature<NoneFeatureConfiguration> {
    private static final long SALT = 0x4352415445525331L;
    private static final long SHAPES = 0x4352415445525332L;
    /** Each cell of a grid has one wide crater at most. */
    private static final int CELL = 54;
    /** In percent. */
    private static final int CHANCE = 90;
    private static final int SMALLEST = 11;
    private static final int SIZES = 9;
    private static final int SMALLEST_HOLE = 4;
    private static final int HOLE_SIZES = 4;
    /** Between the edges of a wide crater and a hole beside it, one block at the least and fewer than so many more. */
    private static final int BESIDE_WIDE = 9;
    /** No block that belongs to a wide crater is farther from its middle: the far side of the largest hole. */
    private static final int FARTHEST = SMALLEST + SIZES - 1 + 1 + BESIDE_WIDE - 1 + SMALLEST_HOLE + HOLE_SIZES - 1
            + CraterShape.reach(SMALLEST_HOLE + HOLE_SIZES - 1);
    /** How far the noise may be from that of the front. */
    private static final double BESIDE_FRONT = 0.13;
    /** How far up its walls a crater is scorched, more or less. */
    private static final double SCORCHED = 0.3;
    /** Another height in the noise that bends the edges, for the floors. */
    private static final int LUMPS = 9_000;
    /** The floor of a crater on a slope is level, but no wall is changed by more than this for it, in radii. */
    private static final double LEVELLED = 0.15;
    private static final double OFF_LAVA = 2;
    /** Lava or magma in the middle has this radius, more or less, in so many of 100 craters, and of those in volcanic land. */
    private static final double CORE = 2.3;
    private static final double RAGGED_CORE = 0.8;
    private static final int GLOWING = 30;
    private static final int VOLCANIC_GLOWING = 65;
    /** Any height does, as Gielinor's biomes do not depend on it. */
    private static final int SEA = 63;

    public WarCratersFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** @param glow a number below 100: the crater has a molten core if it is low */
    private record Crater(int x, int z, int radius, int glow, CraterShape shape) {
        static Crater of(Battlefield field, int x, int z, int radius, int glow) {
            return new Crater(x, z, radius, glow, new CraterShape(field.random(SHAPES, x, z), radius));
        }

        int reach() {
            return CraterShape.reach(radius);
        }

        double distance(int columnX, int columnZ) {
            return Math.sqrt(Mth.square((double) columnX - x) + Mth.square((double) columnZ - z));
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        Battlefield field = new Battlefield(context.level(), context.origin());
        List<Crater> craters = craters(field);
        boolean placed = false;
        for (int i = 0; i < Battlefield.CHUNK * Battlefield.CHUNK && !craters.isEmpty(); i++) {
            placed |= column(field, craters, field.minX + i % Battlefield.CHUNK, field.minZ + i / Battlefield.CHUNK);
        }
        return placed;
    }

    /** All that reach into a chunk or the columns right beside it, which decide about lava at its edge. */
    private static List<Crater> craters(Battlefield field) {
        List<Crater> found = new ArrayList<>();
        int west = Math.floorDiv(field.minX - 1 - FARTHEST, CELL);
        int north = Math.floorDiv(field.minZ - 1 - FARTHEST, CELL);
        int across = Math.floorDiv(field.minX + Battlefield.CHUNK + FARTHEST, CELL) - west + 1;
        int along = Math.floorDiv(field.minZ + Battlefield.CHUNK + FARTHEST, CELL) - north + 1;
        for (int i = 0; i < across * along; i++) {
            int cellX = west + i % across;
            int cellZ = north + i / across;
            RandomSource random = field.random(SALT, cellX, cellZ);
            Crater wide = Crater.of(field, cellX * CELL + random.nextInt(CELL), cellZ * CELL + random.nextInt(CELL),
                    SMALLEST + random.nextInt(SIZES), random.nextInt(100));
            if (random.nextInt(100) >= CHANCE || Math.abs(field.scar(wide.x(), wide.z()) - Battlefield.FRONT) > BESIDE_FRONT) {
                continue;
            }
            add(field, found, wide);
            int holes = 2 + random.nextInt(3);
            double angle = random.nextDouble() * 2 * Math.PI;
            for (int j = 0; j < holes; j++) {
                int radius = SMALLEST_HOLE + random.nextInt(HOLE_SIZES);
                double out = wide.radius() + radius + 1 + random.nextInt(BESIDE_WIDE);
                add(field, found, Crater.of(field, wide.x() + Mth.floor(out * Math.cos(angle)),
                        wide.z() + Mth.floor(out * Math.sin(angle)), radius, 100));
                angle += 1.2 + random.nextDouble();
            }
        }
        return found;
    }

    private static void add(Battlefield field, List<Crater> craters, Crater crater) {
        int reach = crater.reach();
        boolean reaches = crater.x() + reach >= field.minX - 1 && crater.x() - reach <= field.minX + Battlefield.CHUNK
                && crater.z() + reach >= field.minZ - 1 && crater.z() - reach <= field.minZ + Battlefield.CHUNK;
        // The structures come last, as the first crater that asks about them has to search all chunks around.
        if (reaches && isWellInside(field, crater) && !field.lava.isNear(crater.x(), crater.z(), reach, OFF_LAVA)
                && !field.structures.isNear(crater.x(), crater.z(), reach)) {
            craters.add(crater);
        }
    }

    /** Whether all of it is in the Wilderness, by the map, as the biomes in the chunks may be out of reach. */
    private static boolean isWellInside(Battlefield field, Crater crater) {
        ServerChunkCache chunks = field.level.getLevel().getChunkSource();
        BiomeSource biomes = chunks.getGenerator().getBiomeSource();
        for (int i = 0; i < 9; i++) {
            int x = crater.x() + (i % 3 - 1) * crater.reach();
            int z = crater.z() + (i / 3 - 1) * crater.reach();
            Holder<Biome> biome = biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SEA), QuartPos.fromBlock(z),
                    chunks.randomState().sampler());
            if (!biome.is(GielinorBiome.WILDERNESS.key()) && !biome.is(GielinorBiome.WILDERNESS_VOLCANIC.key())) {
                return false;
            }
        }
        return true;
    }

    /**
     * What the craters do to one column.
     *
     * @param own the crater that digs it, or none
     * @param change how much higher the ground gets there
     * @param bend the noise for ragged edges
     * @param lump the noise for uneven floors
     */
    private record Plan(@Nullable Crater own, int change, double bend, double lump) {
        boolean digs() {
            return own != null && change < 0;
        }

        /** Whether the column is in a molten core or beside one, and so may have the core's lava beside its floor already. */
        boolean isByCore(int x, int z) {
            return own != null && own.glow() < VOLCANIC_GLOWING && own.distance(x, z) < CORE + 2 * RAGGED_CORE + 1;
        }
    }

    /**
     * Where craters overlap, the deepest hole counts, and beside holes the highest rim. This only depends on the ground before any feature,
     * so it is the same for a column of the chunk beside this one, whether that has been dug yet or not.
     */
    private static Plan plan(Battlefield field, List<Crater> craters, int bare, int x, int z) {
        double bend = field.bends.getValue(x, 0, z);
        double lump = field.bends.getValue(x, LUMPS, z);
        double deepest = 0;
        double highest = 0;
        Crater own = null;
        for (Crater crater : craters) {
            if (crater.distance(x, z) >= crater.reach()) {
                continue;
            }
            double rise = rise(field, crater, bare, x, z, bend, lump);
            highest = Math.max(highest, rise);
            if (rise < deepest) {
                deepest = rise;
                own = crater;
            }
        }
        return new Plan(own, Mth.floor((own == null ? highest : deepest) + 0.5), bend, lump);
    }

    /** Digs or raises one column. */
    private static boolean column(Battlefield field, List<Crater> craters, int x, int z) {
        int bare = field.ground.bare(x, z);
        if (bare == Ground.WET || isAlone(craters, null, x, z)) {
            return false;
        }
        Plan plan = plan(field, craters, bare, x, z);
        Crater own = plan.own();
        if (own == null || !plan.digs()) {
            return plan.change() > 0 && field.raise(x, z, plan.change(), field.soil(x, z));
        }
        int floor = bare + plan.change();
        Block block = lining(field, own, x, z, plan.bend(), plan.lump());
        if (isMolten(field, own, x, z, plan.bend())) {
            block = isAlone(craters, own, x, z) && isEnclosed(field, craters, x, floor, z) ? Blocks.LAVA : Blocks.MAGMA_BLOCK;
        }
        // The first column of a core to be dug must not keep those beside it from being dug as well.
        return plan.isByCore(x, z) ? field.sinkByLava(x, z, floor, block) : field.sink(x, z, floor, block);
    }

    /** What a column inside a crater is made of: burnt on the floor, bare rock on steep walls, and loose earth where one has slid down. */
    private static Block lining(Battlefield field, Crater crater, int x, int z, double bend, double lump) {
        // Asks the shape about this column again, as it only knows the last one.
        crater.shape().rise(x - crater.x(), z - crater.z(), bend, lump);
        double part = crater.shape().part(crater.distance(x, z));
        if (part < SCORCHED + 0.8 * lump) {
            return GroundBlocks.SCORCHED;
        }
        return crater.shape().isSlid() ? field.soil(x, z) : Blocks.SMOOTH_BASALT;
    }

    /** How much higher a crater makes the ground of a column: a hole up to the rim, and a slope down from there. */
    private static double rise(Battlefield field, Crater crater, int bare, int x, int z, double bend, double lump) {
        double radius = crater.radius();
        double shaped = crater.shape().rise(x - crater.x(), z - crater.z(), bend, lump);
        double tilt = 1 - Battlefield.fade(0.3 * radius, 0.8 * radius, crater.distance(x, z));
        // The middle is no farther away than in the next chunk wherever this counts.
        int middle = tilt > 0 ? field.ground.bare(crater.x(), crater.z()) : bare;
        return shaped + (middle == Ground.WET ? 0 : tilt * Mth.clamp(middle - bare, -LEVELLED * radius, LEVELLED * radius));
    }

    private static boolean isMolten(Battlefield field, Crater crater, int x, int z, double bend) {
        double distance = crater.distance(x, z) + RAGGED_CORE * bend;
        return distance < CORE && crater.glow() < (field.isVolcanic(x, z) ? VOLCANIC_GLOWING : GLOWING);
    }

    /** Whether no other crater comes close enough to a column to open its side. Without one of its own, whether none reaches it. */
    private static boolean isAlone(List<Crater> craters, Crater own, int x, int z) {
        for (Crater other : craters) {
            if (other != own && other.distance(x, z) < other.reach()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether lava would stay at a place in the level middle of a crater: only if what is beside it is on the same level and closed, once
     * all of it has been dug. Lava that has a deeper floor beside it would also keep that from being dug.
     */
    private static boolean isEnclosed(Battlefield field, List<Crater> craters, int x, int floor, int z) {
        int bare = field.ground.bare(x, z);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int besideX = x + side.getStepX();
            int besideZ = z + side.getStepZ();
            if (field.ground.bare(besideX, besideZ) != bare || !isClosed(field, craters, bare, besideX, floor, besideZ)) {
                return false;
            }
        }
        return true;
    }

    /** Whether a block is solid or lava once its column has been dug. The answer is the same before and after that. */
    private static boolean isClosed(Battlefield field, List<Crater> craters, int bare, int x, int y, int z) {
        Plan plan = plan(field, craters, bare, x, z);
        int floor = bare + plan.change();
        boolean lava = field.ground.get(x, y, z).is(Blocks.LAVA);
        // One that has lava on its floor already does not count as one that can be dug, but its blocks are what they are going to be.
        if (plan.digs() && field.canSink(x, z, floor, plan.isByCore(x, z)) && y >= floor - Battlefield.CAVE_ROOF) {
            return y <= floor && (lava || !field.ground.isWet(x, y, z));
        }
        return lava || field.ground.isSolid(x, y, z);
    }
}
