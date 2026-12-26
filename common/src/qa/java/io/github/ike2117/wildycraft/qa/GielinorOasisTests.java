package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomState;

/** The oases of the Kharidian Desert. They were once strips along rivers, at the desert's borders. */
final class GielinorOasisTests {
    private static final long[] SEEDS = {-5_231_984_226_582_135_237L, 42, 123, 987654321, 0, 1, 2, 3, 4, 5, 6, 7};
    /** Blocks between two samples, and how far they go along each axis. */
    private static final int STEP = 16;
    private static final int REACH = 3400;
    private static final int SIZE = 2 * REACH / STEP + 1;
    /** An oasis has only desert around it for this many samples, and is no smaller than so many of them: 60 by 60 blocks. */
    private static final int AROUND = 2;
    private static final int SMALLEST = 14;
    private static final int FEWEST = 1;

    /** The corner of a square with a whole oasis, in the seed of the tests' world, and its width in chunks. */
    private static final GielinorMap.Spot CORNER = new GielinorMap.Spot(816, -496);
    private static final int CHUNKS = 14;
    /** The Y of the highest block of water. */
    private static final int WATER = 62;
    private static final int[] ENOUGH = {1200, 5000, 60};

    private GielinorOasisTests() {
    }

    static void oases(QaContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        QaWork.inOrder(q, LongStream.of(SEEDS).boxed().toList(), seed -> Map.entry(seed, flaws(worlds.apply(seed).sampler())),
                world -> QaContext.check(world.getValue().isEmpty(), "with seed " + world.getKey() + ": "
                        + world.getValue().stream().limit(5).toList()));
        int[] counts = new int[ENOUGH.length];
        List<String> leaks = new ArrayList<>();
        for (int i = 0; i < CHUNKS * CHUNKS; i++) {
            int chunkX = (CORNER.x() >> 4) + i % CHUNKS;
            int chunkZ = (CORNER.z() >> 4) + i / CHUNKS;
            q.server(() -> look(GielinorMap.level(q), chunkX, chunkZ, counts, leaks));
        }
        q.note("an oasis has " + counts[0] + " blocks of open water, " + counts[1] + " of grass and " + counts[2] + " of palm logs");
        for (int i = 0; i < counts.length; i++) {
            QaContext.check(counts[i] >= ENOUGH[i], "too little water, grass or palms in an oasis: " + List.of(counts[0], counts[1], counts[2]));
        }
        QaContext.check(leaks.isEmpty(), "water of an oasis has no bank at " + leaks.stream().limit(5).toList());
    }

    /** Everything about the oases of one world that is not as it should be. */
    private static List<String> flaws(Climate.Sampler sampler) {
        GielinorBiome[] biomes = new GielinorBiome[SIZE * SIZE];
        for (int place = 0; place < biomes.length; place++) {
            biomes[place] = GielinorMap.biome(place / SIZE * STEP - REACH, place % SIZE * STEP - REACH, sampler);
        }
        List<String> flaws = new ArrayList<>();
        boolean[] seen = new boolean[biomes.length];
        int oases = 0;
        for (int place = 0; place < biomes.length; place++) {
            if (biomes[place] != GielinorBiome.KHARIDIAN_OASIS) {
                continue;
            }
            GielinorBiome other = stranger(biomes, place);
            if (other != null) {
                flaws.add("an oasis beside " + other.path() + " at " + (place / SIZE * STEP - REACH) + ", " + (place % SIZE * STEP - REACH));
            }
            oases += !seen[place] && size(biomes, seen, place) >= SMALLEST ? 1 : 0;
        }
        if (oases < FEWEST) {
            flaws.add("only " + oases + " oases");
        }
        return flaws;
    }

    /** What is close to a place in an oasis and is neither that nor desert, or null. */
    private static GielinorBiome stranger(GielinorBiome[] biomes, int place) {
        for (int i = 0; i < (2 * AROUND + 1) * (2 * AROUND + 1); i++) {
            int column = place / SIZE + i % (2 * AROUND + 1) - AROUND;
            int row = place % SIZE + i / (2 * AROUND + 1) - AROUND;
            if (Math.min(column, row) < 0 || Math.max(column, row) >= SIZE) {
                continue;
            }
            GielinorBiome biome = biomes[column * SIZE + row];
            if (biome != GielinorBiome.KHARIDIAN_OASIS && biome != GielinorBiome.KHARIDIAN_DESERT) {
                return biome;
            }
        }
        return null;
    }

    /** The number of samples of the oasis that a place is in. */
    private static int size(GielinorBiome[] biomes, boolean[] seen, int start) {
        int[] queue = new int[biomes.length];
        queue[0] = start;
        seen[start] = true;
        int count = 1;
        for (int next = 0; next < count; next++) {
            for (int side = 0; side < 4; side++) {
                int beside = GielinorMainland.beside(queue[next], side, SIZE);
                if (beside >= 0 && !seen[beside] && biomes[beside] == GielinorBiome.KHARIDIAN_OASIS) {
                    seen[beside] = true;
                    queue[count++] = beside;
                }
            }
        }
        return count;
    }

    /** Counts what one chunk has, and finds water at the top of a pool that could run off to a side, but where a cave was dug into a bank. */
    private static void look(ServerLevel level, int chunkX, int chunkZ, int[] counts, List<String> leaks) {
        for (int i = 0; i < 9; i++) {
            level.getChunk(chunkX + i % 3 - 1, chunkZ + i / 3 - 1);
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256 * 16; i++) {
            pos.set((chunkX << 4) + (i & 15), WATER + (i >> 8), (chunkZ << 4) + (i >> 4 & 15));
            BlockState state = level.getBlockState(pos);
            counts[1] += state.is(Blocks.GRASS_BLOCK) ? 1 : 0;
            counts[2] += state.is(GielinorBlocks.PALM_LOG.get()) ? 1 : 0;
            if (pos.getY() != WATER || !state.is(Blocks.WATER) || !level.canSeeSky(pos.above())) {
                continue;
            }
            counts[0]++;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState bank = level.getBlockState(pos.relative(side));
                if (bank.is(Blocks.AIR) || bank.getFluidState().is(FluidTags.WATER) && !bank.getFluidState().isSource()) {
                    leaks.add(pos.toShortString());
                }
            }
        }
    }
}
