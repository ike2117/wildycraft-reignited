package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.LandPlace.Measure;
import net.minecraft.util.Mth;

/**
 * Finds out whether one comes from a place into another land without getting wet. Lands have patches in each other where they touch, and without this they would
 * also have some on the far bank of a river, where that land is nowhere else. For one thread.
 */
final class DryWay {
    /** A way goes on in steps of so many blocks, up to about as far as lands mix. */
    private static final int STEP = 10;
    private static final int STEPS = 18;
    /** After so many steps it looks again which way that is, as borders bend. */
    private static final int STRAIGHT = 5;
    /** Which way the other land is shows in how much there is of it so many blocks to each side. */
    private static final int LOOK = 16;
    /**
     * The ground is under water where the size of the weirdness is below the first of these, and below the second at the coast, which is so many blocks wide.
     * Where the sign of the weirdness changes and its size is below the last, there was a river in between.
     */
    private static final double RIVER = 0.085;
    private static final double MOUTH = 0.11;
    private static final double COAST = 30;
    private static final double BESIDE_RIVER = 0.2;

    private final GielinorLands lands;
    private final LandPlace ahead;
    private double stepX;
    private double stepZ;

    DryWay(GielinorLands lands) {
        this.lands = lands;
        this.ahead = new LandPlace(lands);
    }

    /** Whether the way from a place to where there is more of a region leads to land that is the region's own, over dry ground. */
    boolean leadsTo(LandPlace place, GielinorRegion region) {
        double x = place.blockX();
        double z = place.blockZ();
        double last = place.get(Measure.WEIRDNESS);
        for (int i = 0; i < STEPS; i++) {
            if (i % STRAIGHT == 0 && !aim(x, z, region)) {
                return false;
            }
            x += stepX;
            z += stepZ;
            double weirdness = moveTo(x, z).get(Measure.WEIRDNESS);
            if (isWater(last * weirdness < 0)) {
                return false;
            }
            if (lands.climateRegion(ahead) == region) {
                return true;
            }
            last = weirdness;
        }
        return false;
    }

    /** Turns to where there is more of a region. False if it is nowhere near. */
    private boolean aim(double x, double z, GielinorRegion region) {
        double east = moveTo(x + LOOK, z).share(region) - moveTo(x - LOOK, z).share(region);
        double south = moveTo(x, z + LOOK).share(region) - moveTo(x, z - LOOK).share(region);
        double steep = Math.sqrt(east * east + south * south);
        stepX = STEP * east / steep;
        stepZ = STEP * south / steep;
        return steep > 0;
    }

    private LandPlace moveTo(double x, double z) {
        return ahead.moveTo(Mth.floor(x), Mth.floor(z));
    }

    /** Whether there is a river or the sea ahead, or a river behind the last step. A dry pass in the mountains counts as well, as it is a valley like a river's. */
    private boolean isWater(boolean isOver) {
        double inland = ahead.inland();
        double wet = isOver ? BESIDE_RIVER : inland < COAST ? MOUTH : RIVER;
        return inland < 0 || ahead.get(Measure.HEIGHT) < wet;
    }
}
