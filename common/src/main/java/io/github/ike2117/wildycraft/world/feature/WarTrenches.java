package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The trenches of the old war. They follow the line on which the noise of the scars is {@link Battlefield#FRONT}, in zigzags, with
 * earth thrown up before them and a step behind, by which one gets out anywhere. Shells have filled them in here and there.
 */
final class WarTrenches {
    private static final long SALT = 0x5452454E43483031L;
    /** Farther than this from the front the noise needs no closer look. */
    private static final double NEAR = 0.16;
    /** The least that the noise changes from one block to the next: where it is flatter, a trench would be a pit. */
    private static final double FLATTEST = 0.005;
    private static final int LEG = 9;
    private static final double HALF = 1.5;
    private static final double STEP = 2.5;
    private static final double BANK = 4.5;
    private static final double STAKES = 5.5;
    private static final int DEPTH = 2;
    /** Other heights in the noises: one says which parts of the front had trenches, the other where they are filled in. */
    private static final int LINES = 5_000;
    private static final double FEWEST = -0.2;
    private static final int BREACHES = 12_000;
    private static final double BREACHED = 0.42;
    private static final double OFF_LAVA = 3;

    private WarTrenches() {
    }

    static boolean column(Battlefield field, double scar, int x, int z) {
        if (Math.abs(scar - Battlefield.FRONT) > NEAR || field.isVolcanic(x, z) || field.scarAt(x, LINES, z) < FEWEST) {
            return false;
        }
        double steepX = (field.scar(x + 2, z) - field.scar(x - 2, z)) / 4;
        double steepZ = (field.scar(x, z + 2) - field.scar(x, z - 2)) / 4;
        double steep = Math.sqrt(steepX * steepX + steepZ * steepZ);
        int jog = Math.floorMod(Math.floorDiv(x, LEG) + Math.floorDiv(z, LEG), 2) * 2 - 1;
        double off = (scar - Battlefield.FRONT) / Math.max(steep, FLATTEST) + jog;
        if (steep < FLATTEST || Math.abs(off) > STAKES || field.bends.getValue(x, BREACHES, z) > BREACHED
                || !field.isUntouched(x, z) || field.lava.isNear(x, z, OFF_LAVA)) {
            return false;
        }
        int bare = field.ground.bare(x, z);
        if (Math.abs(off) < HALF) {
            return field.sink(x, z, bare - DEPTH, GroundBlocks.SCORCHED);
        }
        if (off < 0) {
            return off > -STEP && field.sink(x, z, bare - 1, Blocks.SMOOTH_BASALT);
        }
        if (off < BANK) {
            // Two blocks high in the middle, with a step on both sides.
            boolean crest = off > STEP && off < BANK - 1;
            return field.raise(x, z, crest ? 2 : 1, GielinorBlocks.FORINTHRY_CINDER.get());
        }
        return stake(field, x, z);
    }

    private static boolean stake(Battlefield field, int x, int z) {
        RandomSource random = field.random(SALT, x, z);
        if (random.nextInt(7) > 0) {
            return false;
        }
        Block log = (random.nextInt(4) == 0 ? GielinorBlocks.BLEACHED_LOG : GielinorBlocks.CHARRED_LOG).get();
        return field.raise(x, z, Mth.clamp(random.nextInt(4), 1, 3), log);
    }
}
