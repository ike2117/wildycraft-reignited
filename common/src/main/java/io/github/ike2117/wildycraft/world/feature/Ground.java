package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** The surface of a world that is being generated, for features that dig it up or build on it. */
final class Ground {
    private final WorldGenLevel level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    Ground(WorldGenLevel level) {
        this.level = level;
    }

    /** One of the noises in the data files, seeded for the world. */
    static NormalNoise noise(WorldGenLevel level, String name) {
        return level.getLevel().getChunkSource().randomState()
                .getOrCreateNoise(ResourceKey.create(Registries.NOISE, WildycraftMod.id(name)));
    }

    /** The Y of the highest block of a column, plants and fluids included. */
    int top(int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    /** The same without fluids and plants. */
    int floor(int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
    }

    BlockState get(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    boolean isSolid(int x, int y, int z) {
        return GroundBlocks.isSolid(get(x, y, z));
    }

    boolean isWet(int x, int y, int z) {
        return !get(x, y, z).getFluidState().isEmpty();
    }

    void set(int x, int y, int z, BlockState state) {
        level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    void put(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    /** Sets a block only where nothing but air or a plant is. */
    void fill(int x, int y, int z, BlockState state) {
        BlockState old = get(x, y, z);
        if (old.isAir() || old.canBeReplaced() && old.getFluidState().isEmpty()) {
            set(x, y, z, state);
        }
    }

    /** Whether no column in a square has water or lava on top. */
    boolean isDry(int middleX, int middleZ, int radius) {
        for (int x = middleX - radius; x <= middleX + radius; x++) {
            for (int z = middleZ - radius; z <= middleZ + radius; z++) {
                if (isWet(x, top(x, z), z)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the ground in a circle is dry, and its height differs by no more than so many blocks from the middle's. */
    boolean isEven(int middleX, int middleZ, int radius, int most) {
        int height = floor(middleX, middleZ);
        for (int x = middleX - radius; x <= middleX + radius; x += Math.max(1, radius / 2)) {
            for (int z = middleZ - radius; z <= middleZ + radius; z += Math.max(1, radius / 2)) {
                if (Math.abs(floor(x, z) - height) > most || isWet(x, top(x, z), z)) {
                    return false;
                }
            }
        }
        return true;
    }
}
