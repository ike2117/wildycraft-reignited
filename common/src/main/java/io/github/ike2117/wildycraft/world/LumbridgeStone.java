package io.github.ike2117.wildycraft.world;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The stones of Lumbridge Castle for what is built beside it, in about the shares that {@code tools/gielinor/lumbridge_castle.py} has. Kinds change in
 * patches, as single stones at random look like noise. Which one it is follows from the place alone.
 */
final class LumbridgeStone {
    private static final int SEED = 11;

    private LumbridgeStone() {
    }

    /** A number from 0 to 1 for a place, and another one for each salt. */
    static double luck(int x, int y, int z, int salt) {
        long mixed = x * 73_856_093L ^ y * 19_349_663L ^ z * 83_492_791L ^ (SEED * 7919L + salt) * 0x9E3779B97F4A7C15L;
        mixed = (mixed ^ mixed >>> 30) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
        return ((mixed ^ mixed >>> 31) >>> 11) * 0x1.0p-53;
    }

    /** The same, but close places have close numbers. */
    static double noise(int x, int y, int z, double size, int salt) {
        double px = x / size;
        double py = y / size;
        double pz = z / size;
        int i = (int) Math.floor(px);
        int j = (int) Math.floor(py);
        int k = (int) Math.floor(pz);
        double total = 0;
        for (int corner = 0; corner < 8; corner++) {
            int a = corner & 1;
            int b = corner >> 1 & 1;
            int c = corner >> 2;
            total += luck(i + a, j + b, k + c, salt) * share(px - i, a) * share(py - j, b) * share(pz - k, c);
        }
        return total;
    }

    private static double share(double part, int end) {
        return end == 1 ? part : 1 - part;
    }

    static BlockState masonry(int x, int y, int z) {
        double luck = luck(x, y, z, 1);
        if (y <= -4) {
            return state(luck < 0.42 ? Blocks.MOSSY_COBBLESTONE : luck < 0.75 ? Blocks.COBBLESTONE : Blocks.MOSSY_STONE_BRICKS);
        }
        if (y < 1 + 3 * noise(x, y, z, 3, 5)) {
            return state(luck < 0.42 ? Blocks.COBBLESTONE : luck < 0.58 ? Blocks.MOSSY_COBBLESTONE : luck < 0.83 ? Blocks.STONE_BRICKS : Blocks.ANDESITE);
        }
        return state(luck < 0.86 ? Blocks.STONE_BRICKS : luck < 0.94 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE);
    }

    static BlockState paving(int x, int y, int z) {
        double patch = noise(x, y, z, 3, 9);
        double luck = luck(x, y, z, 2);
        if (patch > 0.6) {
            return state(luck < 0.57 ? Blocks.ANDESITE : luck < 0.86 ? Blocks.COBBLESTONE : Blocks.GRAVEL);
        }
        if (patch < 0.36) {
            return state(luck < 0.38 ? Blocks.MOSSY_COBBLESTONE : luck < 0.75 ? Blocks.COBBLESTONE : Blocks.GRAVEL);
        }
        return state(luck < 0.4 ? Blocks.STONE_BRICKS : luck < 0.7 ? Blocks.COBBLESTONE : luck < 0.9 ? Blocks.ANDESITE : Blocks.STONE);
    }

    /** The frayed edge of a path. */
    static BlockState verge(int x, int y, int z) {
        return state(luck(x, y, z, 3) < 0.75 ? Blocks.GRAVEL : Blocks.COBBLESTONE);
    }

    private static BlockState state(Block block) {
        return block.defaultBlockState();
    }
}
