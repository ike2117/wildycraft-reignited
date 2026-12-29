package io.github.ike2117.wildycraft.world.carver;

import io.github.ike2117.wildycraft.world.LumbridgeBridgeStructure;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

/**
 * Runs a 1.6.4 generator as a modern carver. It never asks the aquifer, which would fill everything below sea level with
 * water while aquifers are off.
 *
 * <p>The game seeds each carver with the world seed plus its place in the biome's list. Caves have to come first in
 * every biome of the dimension: then they lie where 1.6.4 would have put them for the same seed. Ravines come second, so
 * they have 1.6.4's shape and frequency but not its places.
 */
abstract class ClassicCarver extends WorldCarver<ClassicCarverConfig> {
    ClassicCarver() {
        super(ClassicCarverConfig.CODEC);
    }

    /** How many caves or ravines start in a chunk, which for most is none. */
    abstract int count(RandomSource random, int rarity);

    /** Digs what reaches {@code area} of those that start in the chunk whose lowest corner is given. */
    abstract boolean carve(CarveArea area, RandomSource random, int startX, int startZ, int count);

    @Override
    public int getRange() {
        return ClassicTunnel.RANGE;
    }

    /** Always true: 1.6.4 draws other random numbers before the one that decides. */
    @Override
    public boolean isStartChunk(ClassicCarverConfig config, RandomSource random) {
        return true;
    }

    @Override
    public boolean carve(CarvingContext context, ClassicCarverConfig config, ChunkAccess chunk,
            Function<BlockPos, Holder<Biome>> biomes, RandomSource random, Aquifer aquifer, ChunkPos start, CarvingMask mask) {
        // The game asks 289 times for each chunk, once per chunk in range.
        int count = count(random, config.rarity());
        if (count == 0) {
            return false;
        }
        CarveArea area = new ChunkArea(chunk, config, mask, context);
        return carve(area, random, start.getMinBlockX(), start.getMinBlockZ(), count);
    }

    private static final class ChunkArea implements CarveArea {
        private final ChunkAccess chunk;
        private final ClassicCarverConfig config;
        private final CarvingMask mask;
        private final int minX;
        private final int minY;
        private final int minZ;
        /** Null in all chunks that it is not in. */
        private final @Nullable LumbridgeSite lumbridge;
        /** The same for the way over the river beside it. */
        private final @Nullable LumbridgeSite bridge;
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        ChunkArea(ChunkAccess chunk, ClassicCarverConfig config, CarvingMask mask, CarvingContext context) {
            this.chunk = chunk;
            this.config = config;
            this.mask = mask;
            this.minX = chunk.getPos().getMinBlockX();
            this.minY = context.getMinGenY();
            this.minZ = chunk.getPos().getMinBlockZ();
            LumbridgeSite site = LumbridgeSite.of(context.randomState().sampler());
            this.lumbridge = site != null && site.supportsChunk(minX, minZ) ? site : null;
            this.bridge = site != null && hasBridge(chunk) ? site : null;
        }

        /** Asks the chunk alone, which knows by now what reaches into it. */
        private static boolean hasBridge(ChunkAccess chunk) {
            if (!chunk.hasAnyStructureReferences()) {
                return false;
            }
            for (Map.Entry<Structure, LongSet> each : chunk.getAllReferences().entrySet()) {
                if (each.getKey() instanceof LumbridgeBridgeStructure && !each.getValue().isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public int minBlockX() {
            return minX;
        }

        @Override
        public int minBlockZ() {
            return minZ;
        }

        @Override
        public BlockState get(int x, int y, int z) {
            return chunk.getBlockState(cursor.set(minX + x, minY + y, minZ + z));
        }

        /** The mask holds what was dug before, and what vanilla or another mod wants left alone. */
        @Override
        public boolean carvable(int x, int y, int z, BlockState state) {
            return state.is(config.replaceable) && !mask.get(x, minY + y, z)
                    && !ArrivalArea.supports(minX + x, minY + y, minZ + z)
                    && (lumbridge == null || !lumbridge.supports(minX + x, minY + y, minZ + z))
                    && (bridge == null || !bridge.supportsBridge(minX + x, minY + y, minZ + z));
        }

        @Override
        public boolean dig(int x, int y, int z, BlockState cavity) {
            if (!replace(x, y, z, cavity)) {
                return false;
            }
            mask.set(x, minY + y, z);
            return true;
        }

        @Override
        public void cover(int x, int y, int z, BlockState turf) {
            if (!mask.get(x, minY + y, z)) {
                replace(x, y, z, turf);
            }
        }

        private boolean replace(int x, int y, int z, BlockState state) {
            cursor.set(minX + x, minY + y, minZ + z);
            // Null if the block did not change.
            //? if >=26.1 {
            return chunk.setBlockState(cursor, state) != null;
            //?} else {
            /*return chunk.setBlockState(cursor, state, false) != null;
            *///?}
        }
    }
}
