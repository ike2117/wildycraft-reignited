package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.WildernessLava;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Digs the part of the old war's blast craters that lies in one chunk. A crater can lie across chunks, and each of them
 * finds it by itself: from random numbers of the chunk with its middle, the map, and the ground of that chunk as it was
 * before any feature. So it is the same crater in all of them, whichever is finished first.
 */
public final class WarCratersFeature extends Feature<NoneFeatureConfiguration> {
    /** So many of 100 scars of the war are craters. */
    static final int SHARE = 50;
    private static final long SALT = 0x4352415445525331L;
    private static final int CHUNK = 16;
    private static final int SMALLEST = 3;
    private static final int SIZES = 5;
    private static final int RIM = 3;
    private static final double FRONT = 0.28;
    private static final int NOISE_Y = 9_000;
    /** Any height does, as Gielinor's biomes do not depend on it. */
    private static final int SEA = 63;
    private static final int UNEVEN = 3;
    /** What is higher or lower than the crater's middle by more than this stays as it is. */
    private static final int CLIFF = 5;
    private static final double OFF_LAVA = 3;
    /** The ground under a crater is made this thick, should there be a cave. */
    private static final int CAVE_ROOF = 3;
    /** The most of another feature that is cleared away over a crater. */
    private static final int LOOSE = 6;

    public WarCratersFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private record Crater(int x, int z, int radius, int height) {
        /** Whether it reaches into the chunk that begins at a position. */
        boolean reaches(int minX, int minZ) {
            int reach = radius + RIM;
            return x + reach >= minX && x - reach < minX + CHUNK && z + reach >= minZ && z - reach < minZ + CHUNK;
        }
    }

    /** What there is to know about a world. */
    private record Site(WorldGenLevel level, Ground ground, WildernessLava lava, NormalNoise fronts) {
        /** The next crater of a chunk, or null. It takes as many random numbers either way. */
        @Nullable Crater next(RandomSource random, int minX, int minZ, int hereX, int hereZ) {
            int x = minX + random.nextInt(CHUNK);
            int z = minZ + random.nextInt(CHUNK);
            boolean struck = isStruck(fronts, random, x, z);
            boolean chosen = random.nextInt(100) < SHARE;
            int radius = SMALLEST + random.nextInt(SIZES);
            if (!struck || !chosen || !new Crater(x, z, radius, 0).reaches(hereX, hereZ) || !isWilderness(x, z)) {
                return null;
            }
            int height = ground.bare(x, z);
            boolean fits = height != Ground.WET && isEven(minX, minZ, x, z, radius + 2, height)
                    && !lava.isNear(x, z, radius + RIM, OFF_LAVA);
            return fits ? new Crater(x, z, radius, height) : null;
        }

        /** Only within the crater's own chunk, as not every chunk that the crater reaches can look farther. */
        private boolean isEven(int minX, int minZ, int middleX, int middleZ, int radius, int height) {
            for (int x = Math.max(minX, middleX - radius); x <= Math.min(minX + CHUNK - 1, middleX + radius); x++) {
                for (int z = Math.max(minZ, middleZ - radius); z <= Math.min(minZ + CHUNK - 1, middleZ + radius); z++) {
                    int bare = ground.bare(x, z);
                    if (bare == Ground.WET || Math.abs(bare - height) > UNEVEN) {
                        return false;
                    }
                }
            }
            return true;
        }

        /** By the map, as the biomes in the chunks may be out of reach. */
        private boolean isWilderness(int x, int z) {
            ServerChunkCache chunks = level.getLevel().getChunkSource();
            BiomeSource biomes = chunks.getGenerator().getBiomeSource();
            Holder<Biome> biome = biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SEA), QuartPos.fromBlock(z),
                    chunks.randomState().sampler());
            return biome.is(GielinorBiome.WILDERNESS.key()) || biome.is(GielinorBiome.WILDERNESS_VOLCANIC.key());
        }
    }

    /** Whether the war left something at a position: along the front lines always, and elsewhere by chance. */
    static boolean isStruck(NormalNoise fronts, RandomSource random, int x, int z) {
        boolean stray = random.nextInt(8) == 0;
        return stray || Math.abs(fronts.getValue(x, NOISE_Y, z)) < FRONT;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int chunkX = SectionPos.blockToSectionCoord(context.origin().getX());
        int chunkZ = SectionPos.blockToSectionCoord(context.origin().getZ());
        Ground ground = new Ground(level);
        Site site = new Site(level, ground, WildernessLava.of(level), Ground.noise(level, "gielinor_scars"));
        int hereX = SectionPos.sectionToBlockCoord(chunkX);
        int hereZ = SectionPos.sectionToBlockCoord(chunkZ);
        boolean placed = false;
        for (int i = 0; i < 9; i++) {
            int fromX = chunkX + i % 3 - 1;
            int fromZ = chunkZ + i / 3 - 1;
            RandomSource random = random(level.getSeed(), fromX, fromZ);
            int count = random.nextInt(4) == 0 ? 2 : 1;
            for (int j = 0; j < count; j++) {
                Crater crater = site.next(random, SectionPos.sectionToBlockCoord(fromX), SectionPos.sectionToBlockCoord(fromZ),
                        hereX, hereZ);
                placed |= crater != null && blast(ground, context.random(), crater, hereX, hereZ);
            }
        }
        return placed;
    }

    private static RandomSource random(long seed, int chunkX, int chunkZ) {
        long hash = seed ^ SALT ^ chunkX * 0x9E3779B97F4A7C15L ^ chunkZ * 0xC2B2AE3D27D4EB4FL;
        hash = (hash ^ hash >>> 30) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
        return RandomSource.create(hash ^ hash >>> 31);
    }

    /** Digs the columns of a crater that are in the chunk that begins at a position. */
    private static boolean blast(Ground ground, RandomSource random, Crater crater, int minX, int minZ) {
        double depth = crater.radius() * 0.55 + 0.6;
        boolean placed = false;
        for (int i = 0; i < CHUNK * CHUNK; i++) {
            int x = minX + i % CHUNK;
            int z = minZ + i / CHUNK;
            double distance = Math.sqrt(Mth.square((double) x - crater.x()) + Mth.square((double) z - crater.z()))
                    + random.nextDouble() * 0.7;
            if (distance >= crater.radius() + RIM || !isOpen(ground, x, z, crater.height())) {
                continue;
            }
            if (distance < crater.radius()) {
                int floor = crater.height() - Mth.floor(depth * (1 - Mth.square(distance / crater.radius())));
                placed |= dig(ground, random, x, floor, z, distance < 1.8);
            } else {
                placed |= rim(ground, random, x, z, distance - crater.radius());
            }
        }
        return placed;
    }

    /** Whether a column is there to be dug up: no cliff, no root of a tree on it, and no pool in or beside it. */
    private static boolean isOpen(Ground ground, int x, int z, int height) {
        int bare = ground.bare(x, z);
        if (bare == Ground.WET || Math.abs(bare - height) > CLIFF) {
            return false;
        }
        if (ground.isSolid(x, bare + 1, z) && !ground.isEarth(x, bare + 1, z)) {
            return false;
        }
        for (int y = height - CLIFF; y <= bare + 1; y++) {
            boolean wet = ground.isWet(x, y, z);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                wet |= ground.isWet(x + side.getStepX(), y, z + side.getStepZ());
            }
            if (wet) {
                return false;
            }
        }
        return true;
    }

    private static boolean dig(Ground ground, RandomSource random, int x, int floor, int z, boolean middle) {
        int bare = ground.bare(x, z);
        // Another crater may have dug deeper.
        if (bare < floor || ground.floor(x, z) < floor) {
            return false;
        }
        boolean placed = false;
        for (int y = bare + 1; y <= bare + LOOSE && ground.isEarth(x, y, z); y++) {
            placed |= ground.put(x, y, z, Blocks.AIR);
        }
        for (int y = bare; y > floor; y--) {
            placed |= ground.put(x, y, z, Blocks.AIR);
        }
        for (int y = floor - 1; y >= floor - CAVE_ROOF; y--) {
            placed |= ground.fill(x, y, z, Blocks.BLACKSTONE.defaultBlockState());
        }
        Block burnt = middle && random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : GroundBlocks.scorched(random);
        return ground.put(x, floor, z, burnt) || placed;
    }

    private static boolean rim(Ground ground, RandomSource random, int x, int z, double out) {
        int top = ground.bare(x, z);
        if (!ground.isEarth(x, top, z)) {
            return false;
        }
        boolean placed = false;
        if (random.nextDouble() < 1 - out * 0.3) {
            placed = ground.put(x, top, z, GroundBlocks.scorched(random));
        }
        if (out < 1.3 && random.nextInt(4) > 0) {
            placed |= ground.fill(x, top + 1, z, GroundBlocks.scorched(random).defaultBlockState());
        }
        return placed;
    }
}
