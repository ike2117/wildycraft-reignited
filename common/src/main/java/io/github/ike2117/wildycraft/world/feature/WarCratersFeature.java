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

/**
 * The old war's craters along its front lines: wide ones, each with a few shell holes around it. A crater lies across several
 * chunks, and each of them digs its own part: see {@link Battlefield}. Its walls never rise faster than one block for each
 * block outwards, so that whoever falls in can walk out.
 */
public final class WarCratersFeature extends Feature<NoneFeatureConfiguration> {
    private static final long SALT = 0x4352415445525331L;
    /** Each cell of a grid has one wide crater at most. Nothing that belongs to it reaches farther than into the next cell. */
    private static final int CELL = 54;
    /** In percent. */
    private static final int CHANCE = 90;
    private static final int SMALLEST = 11;
    private static final int SIZES = 9;
    private static final int SMALLEST_HOLE = 4;
    private static final int HOLE_SIZES = 4;
    /** How far the noise may be from that of the front. */
    private static final double BESIDE_FRONT = 0.13;
    /** In radii: how deep a crater is, and how high its rim. Together no more than a half, which keeps its walls walkable. */
    private static final double DEPTH = 0.36;
    private static final double RIM = 0.13;
    private static final double SCORCHED = 0.55;
    /** The floor of a crater on a slope is level, but no wall is changed by more than this for it, in radii. */
    private static final double LEVELLED = 0.15;
    private static final double OFF_LAVA = 2;
    /** Lava or magma in the middle has this radius, in so many of 100 craters, and of those in volcanic land. */
    private static final double CORE = 2.3;
    private static final int GLOWING = 30;
    private static final int VOLCANIC_GLOWING = 65;
    /** Any height does, as Gielinor's biomes do not depend on it. */
    private static final int SEA = 63;

    public WarCratersFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** @param glow a number below 100: the crater has a molten core if it is low */
    private record Crater(int x, int z, int radius, int glow) {
        double apron() {
            return 3 + RIM * radius;
        }

        int reach() {
            return radius + Mth.ceil(apron());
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

    /** All that reach into a chunk. */
    private static List<Crater> craters(Battlefield field) {
        List<Crater> found = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            int cellX = Math.floorDiv(field.minX, CELL) + i % 3 - 1;
            int cellZ = Math.floorDiv(field.minZ, CELL) + i / 3 - 1;
            RandomSource random = field.random(SALT, cellX, cellZ);
            Crater wide = new Crater(cellX * CELL + random.nextInt(CELL), cellZ * CELL + random.nextInt(CELL),
                    SMALLEST + random.nextInt(SIZES), random.nextInt(100));
            if (random.nextInt(100) >= CHANCE || Math.abs(field.scar(wide.x(), wide.z()) - Battlefield.FRONT) > BESIDE_FRONT) {
                continue;
            }
            add(field, found, wide);
            int holes = 2 + random.nextInt(3);
            double angle = random.nextDouble() * 2 * Math.PI;
            for (int j = 0; j < holes; j++) {
                int radius = SMALLEST_HOLE + random.nextInt(HOLE_SIZES);
                double out = wide.radius() + radius + 1 + random.nextInt(9);
                add(field, found, new Crater(wide.x() + Mth.floor(out * Math.cos(angle)), wide.z() + Mth.floor(out * Math.sin(angle)),
                        radius, 100));
                angle += 1.2 + random.nextDouble();
            }
        }
        return found;
    }

    private static void add(Battlefield field, List<Crater> craters, Crater crater) {
        int reach = crater.reach();
        boolean reaches = crater.x() + reach >= field.minX && crater.x() - reach < field.minX + Battlefield.CHUNK
                && crater.z() + reach >= field.minZ && crater.z() - reach < field.minZ + Battlefield.CHUNK;
        if (reaches && isWellInside(field, crater) && !field.lava.isNear(crater.x(), crater.z(), reach, OFF_LAVA)) {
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

    /** Digs or raises one column. Where craters overlap, the deepest hole counts, and beside holes the highest rim. */
    private static boolean column(Battlefield field, List<Crater> craters, int x, int z) {
        int bare = field.ground.bare(x, z);
        double deepest = 0;
        double highest = 0;
        Crater own = null;
        for (Crater crater : craters) {
            double distance = crater.distance(x, z);
            if (distance >= crater.reach() || bare == Ground.WET) {
                continue;
            }
            double rise = rise(field, crater, bare, distance);
            highest = Math.max(highest, rise);
            if (rise < deepest) {
                deepest = rise;
                own = crater;
            }
        }
        int change = Mth.floor((own == null ? highest : deepest) + 0.5);
        if (own == null || change >= 0) {
            return change > 0 && field.raise(x, z, change, field.soil(x, z));
        }
        double part = own.distance(x, z) / own.radius();
        int floor = bare + change;
        if (isMolten(field, own, x, z)) {
            boolean still = isAlone(craters, own, x, z) && isEnclosed(field, x, floor, z);
            return field.sink(x, z, floor, still ? Blocks.LAVA : Blocks.MAGMA_BLOCK);
        }
        Block wall = part < SCORCHED ? GroundBlocks.SCORCHED : Blocks.SMOOTH_BASALT;
        return field.sink(x, z, floor, wall);
    }

    /** How much higher a crater makes the ground at a distance from its middle: a bowl up to the rim, and a slope down from there. */
    private static double rise(Battlefield field, Crater crater, int bare, double distance) {
        double radius = crater.radius();
        if (distance >= radius) {
            return RIM * radius * (1 - Battlefield.fade(radius, radius + crater.apron(), distance));
        }
        double bowl = radius * ((DEPTH + RIM) * Mth.square(distance / radius) - DEPTH);
        double tilt = 1 - Battlefield.fade(0.3 * radius, 0.8 * radius, distance);
        // The middle is no farther away than in the next chunk wherever this counts.
        int middle = tilt > 0 ? field.ground.bare(crater.x(), crater.z()) : bare;
        return bowl + (middle == Ground.WET ? 0 : tilt * Mth.clamp(middle - bare, -LEVELLED * radius, LEVELLED * radius));
    }

    private static boolean isMolten(Battlefield field, Crater crater, int x, int z) {
        double distance = crater.distance(x, z) + 0.8 * field.bends.getValue(x, 0, z);
        return distance < CORE && crater.glow() < (field.isVolcanic(x, z) ? VOLCANIC_GLOWING : GLOWING);
    }

    /** Whether no other crater comes close enough to a column to open its side. */
    private static boolean isAlone(List<Crater> craters, Crater own, int x, int z) {
        for (Crater other : craters) {
            if (other != own && other.distance(x, z) < other.reach()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether lava would stay at a place in the level middle of a crater. What is beside it has not been dug yet or as deep, and is
     * solid either way, unless there was a cave, a pool or a slope.
     */
    private static boolean isEnclosed(Battlefield field, int x, int floor, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int besideX = x + side.getStepX();
            int besideZ = z + side.getStepZ();
            boolean closed = field.ground.isSolid(besideX, floor, besideZ) || field.ground.get(besideX, floor, besideZ).is(Blocks.LAVA);
            if (!closed || field.ground.bare(besideX, besideZ) != field.ground.bare(x, z)) {
                return false;
            }
        }
        return true;
    }
}
