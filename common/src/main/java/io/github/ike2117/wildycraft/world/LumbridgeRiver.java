package io.github.ike2117.wildycraft.world;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The River Lum where it passes Lumbridge Castle, in the east of the origin in every world. It runs where weirdness is zero, like all rivers. Farther out its
 * weirdness goes over into the noise's own, and a line on which that is zero cannot just end. So the Lum goes on as one of the world's rivers.
 */
final class LumbridgeRiver {
    /** The bank that the castle's quay stands at. */
    private static final double BANK = 26;
    /** The river's width. In one world of so many it is too wide for a bridge, and there is a dock. */
    private static final double WIDE = 41;
    private static final double WIDEST = 104;
    private static final int ONE_IN = 5;
    private static final long SALT = 0x4C554DL;
    /** From these distances from the origin on, it gives way to the noise's rivers, and has done so. */
    private static final double FROM = 165;
    static final double END = 460;
    /** It is straight at the castle and the bridge, and bends from so many blocks to the north and south on. */
    private static final double STRAIGHT = 62;
    private static final double BENT = 160;
    private static final double BEND = 140;
    private static final double BEND_AT = 230_000;
    private static final double FINER = 3;
    /** The largest weirdness on its banks, and how far from the water that has seven tenths of it. */
    private static final double BESIDE = 0.32;
    private static final double RISING = 115;
    /** Blocks from the line in its middle to where its bed begins to rise, and to where its banks are as high as the land. */
    private static final double BED = 8;
    private static final double TOP = 34;
    private static final double BED_HEIGHT = 56;

    private final NormalNoise borders;
    /** Half of what this river is wider than usual. */
    private final double wider;

    LumbridgeRiver(long seed, NormalNoise borders) {
        this.borders = borders;
        this.wider = Math.floorMod(LandCells.hash(seed ^ SALT, 0, 0), ONE_IN) == 0 ? (WIDEST - WIDE) / 2 : 0;
    }

    /** Whether it is too wide for a bridge. */
    boolean isWide() {
        return wider > 0;
    }

    /** 1 at the castle, 0 where the noise's own rivers begin. */
    private static double strength(double far) {
        return 1 - GielinorClimate.smoothstep(FROM, END, far);
    }

    /** How far to the east of the river's middle a position is, as if it were no wider than usual. Negative in the west. */
    private double across(double x, double z) {
        double bent = GielinorClimate.smoothstep(STRAIGHT, BENT, Math.abs(z));
        double bend = bent <= 0 ? 0 : bent * BEND * Mth.clamp(borders.getValue(0, BEND_AT, z * FINER), -1, 1);
        double middle = BANK + WIDE / 2 + wider + bend;
        double off = x - middle;
        return Math.copySign(Math.max(0, Math.abs(off) - wider), off);
    }

    /** The weirdness of a position, from what the noise has there. */
    double weirdness(double x, double z, double far, double noise) {
        if (far >= END) {
            return noise;
        }
        double across = across(x, z);
        // Negative at the castle, as woods grow where it is high.
        return Mth.lerp(strength(far), noise, BESIDE * across / Math.sqrt(across * across + RISING * RISING));
    }

    /** The height offset with the river's bed in it. */
    double shape(double x, double z, double far, double offset) {
        if (far >= END) {
            return offset;
        }
        double banks = Mth.lerp(GielinorClimate.smoothstep(BED, TOP, Math.abs(across(x, z))), GielinorClimate.offsetOf(BED_HEIGHT), offset);
        return Mth.lerp(strength(far), offset, Math.min(offset, banks));
    }
}
