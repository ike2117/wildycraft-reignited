package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.world.level.block.state.BlockState;

/** The chunk being carved. X and Z run from 0 to 15 and Y from 0 at the bottom of the world. */
public interface CarveArea {
    int minBlockX();

    int minBlockZ();

    BlockState get(int x, int y, int z);

    /** Whether caves may cut through the block at a position, which is {@code state}. */
    boolean carvable(int x, int y, int z, BlockState state);

    /** Replaces a block with air or lava, and returns whether that worked. */
    boolean dig(int x, int y, int z, BlockState cavity);

    /** Lets grass and the like grow on dirt that a cave laid open. */
    void cover(int x, int y, int z, BlockState turf);
}
