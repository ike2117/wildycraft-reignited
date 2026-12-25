package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.world.level.block.state.BlockState;

/** The chunk being carved. X and Z run from 0 to 15 and Y from 0 at the bottom of the world. */
public interface CarveArea {
    int minBlockX();

    int minBlockZ();

    BlockState get(int x, int y, int z);

    void set(int x, int y, int z, BlockState state);

    /** Whether caves may cut through a block. */
    boolean carvable(BlockState state);
}
