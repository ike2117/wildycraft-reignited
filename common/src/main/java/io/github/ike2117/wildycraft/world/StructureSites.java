package io.github.ike2117.wildycraft.world;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

/**
 * Looks for level ground for a structure around the middle of the chunk that was picked for it. All it asks is known before
 * there is any block: the biomes, the map with its lava and the height of the bare terrain. The craters and trenches
 * of the old war stay away from structures by themselves.
 */
final class StructureSites {
    /**
     * Places to try: a grid of 7 x 7 so many blocks apart. The farthest is 36 blocks away along X and Z. That is as far as it may be: a crater
     * 8 chunks from where a structure starts must still find out about it, see {@link NearbyStructures}.
     */
    private static final int APART = 12;
    private static final int ACROSS = 7;
    /** Columns to look at in each: a grid of 5 x 5 from edge to edge. */
    private static final int SAMPLES = 5;
    /** The most that the ground may differ between two of them. The game evens out as much. */
    private static final int UNEVEN = 6;
    /** So far around it too, as the ground can be whole up to where a crack begins. */
    private static final int OFF_LAVA = 5;
    /** So far around it one looks for lava, as the path to a structure or its rubble may lead that far out of the ground it needs. */
    private static final int PATHS = 8;
    /** Any height does, as Gielinor's biomes do not depend on it. */
    private static final int SEA = 63;

    /** Planned ground lower than this may turn out to be under water. */
    private static final int DRY = SEA + 3;

    /** What is known of the land in a column. */
    private interface Land {
        boolean isInBiome(int x, int z);

        /** The Y of the highest block, or the lowest number under water. */
        int ground(int x, int z);
    }

    private final Land land;
    private final int room;
    private final @Nullable WildernessLava lava;

    private StructureSites(Land land, int room, @Nullable WildernessLava lava) {
        this.land = land;
        this.room = room;
        this.lava = lava;
    }

    /**
     * On the terrain as it will be.
     *
     * @param room how far the structure reaches from its middle, in blocks
     * @param offLava whether to keep off the Wilderness's rivers and cracks of lava as well
     */
    static StructureSites of(Structure.GenerationContext context, int room, boolean offLava) {
        return new StructureSites(new Terrain(context), room, offLava ? WildernessLava.of(context.seed(), context.randomState()) : null);
    }

    /**
     * On the height that the land is planned to have, in both parts of the Wilderness and off its lava. That takes no generator and little time, and 87 of 100
     * places that are good by it are so on the terrain as well. For one thread.
     */
    static StructureSites planned(ChunkGeneratorStructureState state, int room) {
        return new StructureSites(new Plan(PointMemo.remembering(state.randomState().sampler())), room, WildernessLava.of(state.getLevelSeed(), state.randomState()));
    }

    /**
     * The columns of such a square in the order in which they tell the most: its corners, its middle and then the others.
     */
    private static final int[] TELLING = {0, 24, 4, 20, 12, 2, 10, 14, 22, 1, 3, 5, 6, 7, 8, 9, 11, 13, 15, 16, 17, 18, 19, 21, 23};

    private record Terrain(Structure.GenerationContext context) implements Land {
        @Override
        public boolean isInBiome(int x, int z) {
            return context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SEA), QuartPos.fromBlock(z),
                    context.randomState().sampler()));
        }

        @Override
        public int ground(int x, int z) {
            ChunkGenerator generator = context.chunkGenerator();
            int height = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            return height <= generator.getSeaLevel() ? Integer.MIN_VALUE : height;
        }
    }

    private record Plan(Climate.Sampler sampler) implements Land {
        @Override
        public boolean isInBiome(int x, int z) {
            GielinorBiome biome = GielinorBiomeSource.classify(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler);
            return biome == GielinorBiome.WILDERNESS || biome == GielinorBiome.WILDERNESS_VOLCANIC;
        }

        @Override
        public int ground(int x, int z) {
            int height = Mth.floor(GielinorClimate.surfaceHeight(sampler.depth().compute(new DensityFunction.SinglePointContext(x, SEA, z)), SEA));
            return height < DRY ? Integer.MIN_VALUE : height;
        }
    }

    /** The first free block above the ground in the middle of a good place around a column, or null if there is none. Of several, the closest. */
    @Nullable BlockPos find(int middleX, int middleZ) {
        // Ring by ring, the middle first.
        for (int ring = 0; ring <= ACROSS / 2; ring++) {
            for (int i = 0; i < ACROSS * ACROSS; i++) {
                int stepX = i % ACROSS - ACROSS / 2;
                int stepZ = i / ACROSS - ACROSS / 2;
                boolean onRing = Math.max(Math.abs(stepX), Math.abs(stepZ)) == ring;
                BlockPos site = onRing ? site(middleX + stepX * APART, middleZ + stepZ * APART) : null;
                if (site != null) {
                    return site;
                }
            }
        }
        return null;
    }

    private @Nullable BlockPos site(int x, int z) {
        // Where the ground is only planned, it is quicker to ask for than anything else, and mostly it is uneven. On real terrain it takes the longest.
        int ground = land instanceof Plan ? ground(x, z) : 0;
        if (ground == Integer.MIN_VALUE || !isInBiome(x, z) || lava != null && lava.isNear(x, z, room + PATHS, OFF_LAVA)) {
            return null;
        }
        ground = land instanceof Plan ? ground : ground(x, z);
        return ground == Integer.MIN_VALUE ? null : new BlockPos(x, ground + 1, z);
    }

    private int sample(int middle, int index) {
        return middle + room * (2 * index - SAMPLES + 1) / (SAMPLES - 1);
    }

    private boolean isInBiome(int x, int z) {
        for (int i = 0; i < SAMPLES * SAMPLES; i++) {
            if (!land.isInBiome(sample(x, TELLING[i] % SAMPLES), sample(z, TELLING[i] / SAMPLES))) {
                return false;
            }
        }
        return true;
    }

    /** The usual Y of the highest block there, or the lowest number if the ground is too uneven or under water. */
    private int ground(int x, int z) {
        int[] heights = new int[SAMPLES * SAMPLES];
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int i = 0; i < heights.length; i++) {
            heights[i] = land.ground(sample(x, TELLING[i] % SAMPLES), sample(z, TELLING[i] / SAMPLES));
            lowest = Math.min(lowest, heights[i]);
            highest = Math.max(highest, heights[i]);
            if (lowest == Integer.MIN_VALUE || highest - lowest > UNEVEN) {
                return Integer.MIN_VALUE;
            }
        }
        Arrays.sort(heights);
        return heights[heights.length / 2];
    }
}
