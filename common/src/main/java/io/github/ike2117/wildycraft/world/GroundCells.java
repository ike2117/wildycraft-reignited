package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.Arrays;
import java.util.function.Predicate;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * The height of the real ground, without caves, where there is no chunk yet. The game works that out for one column at a time and nearly all of the work goes
 * into the noise of the cell of 4 x 4 columns around it. This takes all columns from that at once, and remembers the last cells. For one thread.
 */
final class GroundCells {
    private static final int MOST = 1024;
    /** The game's own fluid below which there is lava, for terrain with aquifers. Gielinor has none. */
    private static final int LAVA_LEVEL = -54;

    private final ChunkGenerator generator;
    private final RandomState state;
    private final LevelHeightAccessor world;
    private final Long2ObjectLinkedOpenHashMap<int[]> cells = new Long2ObjectLinkedOpenHashMap<>();

    GroundCells(ChunkGenerator generator, RandomState state, LevelHeightAccessor world) {
        this.generator = generator;
        this.state = state;
        this.world = world;
    }

    /** The Y of the first free block above the ground, as {@link ChunkGenerator#getBaseHeight} has it for the ocean's floor. */
    int height(int x, int z) {
        if (!(generator instanceof NoiseBasedChunkGenerator noise)) {
            return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, world, state);
        }
        NoiseGeneratorSettings settings = noise.generatorSettings().value();
        int width = settings.noiseSettings().getCellWidth();
        int cellX = Math.floorDiv(x, width);
        int cellZ = Math.floorDiv(z, width);
        long key = (long) cellX << Integer.SIZE | cellZ & 0xFFFFFFFFL;
        int[] heights = cells.getAndMoveToLast(key);
        if (heights == null) {
            heights = new Cell(settings, state, world, cellX * width, cellZ * width).heights(settings, world);
            cells.putAndMoveToLast(key, heights);
            if (cells.size() > MOST) {
                cells.removeFirst();
            }
        }
        return heights[Math.floorMod(x, width) * width + Math.floorMod(z, width)];
    }

    /** The game's noise for one cell from bottom to top, asked in the same way as the game does for a column. */
    private static final class Cell extends NoiseChunk {
        private final int firstX;
        private final int firstZ;

        Cell(NoiseGeneratorSettings settings, RandomState state, LevelHeightAccessor world, int firstX, int firstZ) {
            super(1, state, firstX, firstZ, settings.noiseSettings().clampToHeightAccessor(world), Bare.INSTANCE, settings, fluids(settings), Blender.empty());
            this.firstX = firstX;
            this.firstZ = firstZ;
        }

        private static Aquifer.FluidPicker fluids(NoiseGeneratorSettings settings) {
            Aquifer.FluidStatus lava = new Aquifer.FluidStatus(LAVA_LEVEL, Blocks.LAVA.defaultBlockState());
            Aquifer.FluidStatus sea = new Aquifer.FluidStatus(settings.seaLevel(), settings.defaultFluid());
            int deep = Math.min(LAVA_LEVEL, settings.seaLevel());
            return (x, y, z) -> y < deep ? lava : sea;
        }

        int[] heights(NoiseGeneratorSettings settings, LevelHeightAccessor world) {
            NoiseSettings noise = settings.noiseSettings().clampToHeightAccessor(world);
            Predicate<BlockState> isGround = Heightmap.Types.OCEAN_FLOOR_WG.isOpaque();
            int width = noise.getCellWidth();
            int tall = noise.getCellHeight();
            int lowest = Mth.floorDiv(noise.minY(), tall) * tall;
            int[] heights = new int[width * width];
            Arrays.fill(heights, Integer.MIN_VALUE);
            int left = heights.length;
            initializeForFirstCellX();
            advanceCellX(0);
            for (int up = Mth.floorDiv(noise.height(), tall) * tall - 1; up >= 0 && left > 0; up--) {
                if (up % tall == tall - 1) {
                    selectCellYZ(up / tall, 0);
                }
                updateForY(lowest + up, (double) (up % tall) / tall);
                for (int column = 0; column < heights.length; column++) {
                    if (heights[column] == Integer.MIN_VALUE && isGround.test(block(column / width, column % width, width, settings))) {
                        heights[column] = lowest + up + 1;
                        left--;
                    }
                }
            }
            stopInterpolation();
            for (int column = 0; column < heights.length; column++) {
                heights[column] = Math.max(heights[column], noise.minY());
            }
            return heights;
        }

        private BlockState block(int x, int z, int width, NoiseGeneratorSettings settings) {
            updateForX(firstX + x, (double) x / width);
            updateForZ(firstZ + z, (double) z / width);
            BlockState state = getInterpolatedState();
            return state == null ? settings.defaultBlock() : state;
        }
    }

    /** No structure shapes the ground here, as the game has it for its own questions about a column. */
    private enum Bare implements DensityFunctions.BeardifierOrMarker {
        INSTANCE;

        @Override
        public double compute(DensityFunction.FunctionContext context) {
            return 0;
        }

        @Override
        public void fillArray(double[] values, DensityFunction.ContextProvider contexts) {
            Arrays.fill(values, 0);
        }

        @Override
        public double minValue() {
            return 0;
        }

        @Override
        public double maxValue() {
            return 0;
        }
    }
}
