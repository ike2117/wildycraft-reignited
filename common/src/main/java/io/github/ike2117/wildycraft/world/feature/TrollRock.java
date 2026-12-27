package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The rock of Trollheim: broad bands of drab olive and grey with thin dark and brown ones between them, over and over from the
 * foot of the mountains to their peaks. A band is nearly level and goes on from one slope to the next, crags included.
 */
public final class TrollRock {
    private static final SimplexNoise NOISE = new SimplexNoise(RandomSource.create(20_050_131));
    private static final double WIDE = 1 / 90.0;
    /** How many blocks a band rises and falls on its way. */
    private static final double BEND = 3.5;
    /** The bands from the bottom up, one entry for each block of height. */
    private static final Block[] BANDS = bands();

    private TrollRock() {
    }

    private static Block[] bands() {
        // Tuff lies between the darkest and the lightest. More than one block of the brown would look like a desert's clay.
        Block[] kinds = {Blocks.TUFF, Blocks.DRIPSTONE_BLOCK, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.ANDESITE, Blocks.TUFF,
            Blocks.STONE, Blocks.DEEPSLATE};
        int[] thickness = {6, 1, 4, 2, 2, 4, 3, 3, 1};
        Block[] bands = new Block[26];
        int y = 0;
        for (int i = 0; i < kinds.length; i++) {
            for (int j = 0; j < thickness[i]; j++) {
                bands[y++] = kinds[i];
            }
        }
        return bands;
    }

    public static BlockState at(int x, int y, int z) {
        int level = y + Mth.floor(BEND * NOISE.getValue(x * WIDE, z * WIDE) + 0.5);
        return BANDS[Math.floorMod(level, BANDS.length)].defaultBlockState();
    }
}
