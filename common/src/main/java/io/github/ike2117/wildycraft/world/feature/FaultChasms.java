package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.Seams;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Dry chasms in the badlands, too wide to jump across. One wall is sheer and the other a slope of scree, by which one gets out
 * again. Every so often the floor climbs to the surface, where rubble has made a bridge, and also where two chasms meet.
 */
final class FaultChasms {
    private static final long SALT = 0x4641554C54533031L;
    private static final int CELL = 56;
    private static final int SHUT = 15;
    /** How far a noise bends them, in blocks. More would make their slopes too steep in places. */
    private static final double BEND = 4;
    private static final int BEND_Z = 5_000;
    private static final double DEEPEST = 6.4;
    private static final double HALF = 1.9;
    private static final double LIP = 1.3;
    /** Blocks along a chasm from one bridge to the next, and how fast its floor falls away from one. */
    private static final double BRIDGES = 34;
    private static final double FALL = 0.65;
    private static final double SCREE = 0.85;
    private static final double OFF_LAVA = 4;
    /** Where the deepest parts glow: above this value of a noise. */
    private static final double GLOWS = 0.25;

    private final Battlefield field;
    private final Seams seams;

    FaultChasms(Battlefield field) {
        this.field = field;
        seams = new Seams(field.level.getSeed() ^ SALT, CELL, SHUT);
    }

    /** Digs a column, or gives it the wall of the chasm beside it. Returns false if it is not at a chasm. */
    boolean column(double scar, int x, int z) {
        double deep = DEEPEST * Battlefield.fade(Battlefield.BADLANDS, Battlefield.BADLANDS - 0.1, scar);
        if (deep < 1) {
            return false;
        }
        double bentX = x + BEND * field.bends.getValue(x, 0, z);
        double bentZ = z + BEND * field.bends.getValue(x, BEND_Z, z);
        double off = seams.at(bentX, bentZ) - HALF;
        if (off > DEEPEST / SCREE) {
            return false;
        }
        double toBridge = Math.abs(seams.along(bentX, bentZ) % BRIDGES - BRIDGES / 2);
        deep = Math.min(deep, FALL * (Math.min(toBridge, seams.toCrossing()) - 1));
        boolean sheer = seams.isLeft();
        int wall = Mth.floor(deep + 0.5);
        if (wall < 1 || field.lava.isNear(x, z, OFF_LAVA)) {
            return false;
        }
        if (sheer && off > 0) {
            return off < LIP && field.face(x, z, wall + 1, Blocks.SMOOTH_BASALT);
        }
        int depth = Mth.floor(deep - SCREE * Math.max(0, off) + 0.5);
        return depth > 0 && field.sink(x, z, field.ground.bare(x, z) - depth, floor(x, z, off, depth));
    }

    private Block floor(int x, int z, double off, int depth) {
        if (off > 0) {
            return Blocks.SMOOTH_BASALT;
        }
        boolean glows = off < 1 - HALF && depth > 4 && field.bends.getValue(x, 0, z) > GLOWS;
        return glows ? Blocks.MAGMA_BLOCK : GroundBlocks.SCORCHED;
    }
}
