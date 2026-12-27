package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * The walls of the Fremennik's mountains: nearly black rock in broad slanting masses, and old ice that hangs down over it in long
 * tongues, like frozen falls. In the middle of the widest it is blue.
 */
public final class GlacialCliff {
    private static final SimplexNoise NOISE = new SimplexNoise(RandomSource.create(20_041_108));
    /** How many blocks wide the masses of rock are, along X, Y and Z. They are flat on their side, and so is the ice. */
    private static final double WIDE = 1 / 38.0;
    private static final double HIGH = 1 / 60.0;
    /** How far a mass moves sideways for each block of height. */
    private static final double SLANT = 0.55;
    /** The same for the ice, which hangs down a wall in long tongues. */
    private static final double ICE = 1 / 21.0;
    private static final double ICE_HIGH = 1 / 130.0;
    private static final double ICE_SLANT = 0.14;
    private static final double ROUGH = 1 / 6.0;
    /** There is ice where its noise is higher than the first of these, and it is blue where it is higher than the other. */
    private static final double TONGUE = 0.47;
    private static final double CORE = 0.74;
    private static final double APART = 211;

    private GlacialCliff() {
    }

    public static BlockState at(int x, int y, int z) {
        double alongX = x + SLANT * y;
        double alongZ = z - SLANT * y;
        double rough = NOISE.getValue(x * ROUGH, y * ROUGH, z * ROUGH);
        double ice = NOISE.getValue((x + ICE_SLANT * y) * ICE + APART, y * ICE_HIGH, z * ICE) + 0.12 * rough;
        if (ice > TONGUE) {
            return (ice > CORE ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState();
        }
        return rock(NOISE.getValue(alongX * WIDE, y * HIGH, alongZ * WIDE) + 0.16 * rough).defaultBlockState();
    }

    private static Block rock(double mass) {
        if (mass > 0.42) {
            return Blocks.ANDESITE;
        }
        if (mass > 0.12) {
            return Blocks.TUFF;
        }
        return mass > -0.45 ? Blocks.DEEPSLATE : Blocks.COBBLED_DEEPSLATE;
    }
}
