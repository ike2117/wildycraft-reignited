package io.github.ike2117.wildycraft.world;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

/**
 * Looks for level ground for a structure around the middle of the chunk that chance picked for it. All it asks is known before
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

    private final Structure.GenerationContext context;
    private final int room;
    private final boolean offLava;
    private final WildernessLava lava;

    /**
     * @param room how far the structure reaches from its middle, in blocks
     * @param offLava whether to keep off the Wilderness's rivers and cracks of lava as well
     */
    StructureSites(Structure.GenerationContext context, int room, boolean offLava) {
        this.context = context;
        this.room = room;
        this.offLava = offLava;
        lava = WildernessLava.of(context.seed(), context.randomState());
    }

    /** The first free block above the ground in the middle of a good place, or null if there is none. Of several, the closest. */
    @Nullable BlockPos find() {
        int middleX = context.chunkPos().getMiddleBlockX();
        int middleZ = context.chunkPos().getMiddleBlockZ();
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
        // The cheapest questions come first.
        if (!isInBiome(x, z) || offLava && lava.isNear(x, z, room + PATHS, OFF_LAVA)) {
            return null;
        }
        int ground = ground(x, z);
        return ground == Integer.MIN_VALUE ? null : new BlockPos(x, ground + 1, z);
    }

    private int sample(int middle, int index) {
        return middle + room * (2 * index - SAMPLES + 1) / (SAMPLES - 1);
    }

    private boolean isInBiome(int x, int z) {
        Climate.Sampler sampler = context.randomState().sampler();
        for (int i = 0; i < SAMPLES * SAMPLES; i++) {
            int quartX = QuartPos.fromBlock(sample(x, i % SAMPLES));
            int quartZ = QuartPos.fromBlock(sample(z, i / SAMPLES));
            if (!context.validBiome().test(context.biomeSource().getNoiseBiome(quartX, QuartPos.fromBlock(SEA), quartZ, sampler))) {
                return false;
            }
        }
        return true;
    }

    /** The usual Y of the highest block there, or the lowest number if the ground is too uneven or under water. */
    private int ground(int x, int z) {
        ChunkGenerator generator = context.chunkGenerator();
        int[] heights = new int[SAMPLES * SAMPLES];
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int i = 0; i < heights.length; i++) {
            heights[i] = generator.getFirstOccupiedHeight(sample(x, i % SAMPLES), sample(z, i / SAMPLES), Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState());
            lowest = Math.min(lowest, heights[i]);
            highest = Math.max(highest, heights[i]);
            if (highest - lowest > UNEVEN || lowest <= generator.getSeaLevel()) {
                return Integer.MIN_VALUE;
            }
        }
        Arrays.sort(heights);
        return heights[heights.length / 2];
    }
}
