package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** The palms of Karamja's jungle, and what grows below them. */
final class JungleShapes {
    private static final double TURN = 2 * Math.PI;

    private JungleShapes() {
    }

    /** A tall palm, a bent one, two that share a foot, or a young one. Vines climb about half of them. */
    static void palm(TreePlan plan, RandomSource random) {
        int kind = random.nextInt(10);
        double angle = random.nextDouble() * TURN;
        int height;
        if (kind < 3) {
            height = 8 + random.nextInt(6);
            RegionShapes.leaningPalm(plan, random, height, 0.4 + random.nextDouble(), angle);
        } else if (kind < 6) {
            height = 7 + random.nextInt(4);
            RegionShapes.leaningPalm(plan, random, height, 1.8 + random.nextDouble(), angle);
        } else if (kind < 8) {
            height = 8 + random.nextInt(6);
            RegionShapes.leaningPalm(plan, random, height, 1.4 + random.nextDouble(), angle);
            RegionShapes.leaningPalm(plan, random, height - 3 - random.nextInt(2), 2.2 + 0.6 * random.nextDouble(), angle + 2.6);
        } else {
            height = 4 + random.nextInt(2);
            RegionShapes.leaningPalm(plan, random, height, 0.9, angle);
        }
        if (random.nextInt(2) == 0) {
            climb(plan, random, height - 2);
        }
    }

    /** Vines on one or two sides, up to different heights. */
    private static void climb(TreePlan plan, RandomSource random, int highest) {
        Direction side = Direction.from2DDataValue(random.nextInt(4));
        plan.vine(side, random.nextInt(2), Mth.clamp(3 + random.nextInt(6), 2, highest));
        if (random.nextBoolean()) {
            plan.vine(side.getClockWise(), 2, Mth.clamp(4 + random.nextInt(6), 2, highest));
        }
    }

    /** A young tree in the shade: a crooked stem no thicker than an arm, with loose tufts of leaves over a player's head. */
    static void sapling(TreePlan plan, RandomSource random) {
        int height = 4 + random.nextInt(3);
        double angle = random.nextDouble() * TURN;
        double x = 1.2 * Math.cos(angle);
        double z = 1.2 * Math.sin(angle);
        plan.twig(0, 0, 0, x * 0.3, height - 2, z * 0.3);
        plan.twig(x * 0.3, height - 2, z * 0.3, x, height, z);
        tuft(plan, x, height, z, 1.6);
        double outX = -1.7 * Math.cos(angle + 0.6);
        double outZ = -1.7 * Math.sin(angle + 0.6);
        plan.twig(x * 0.3, height - 2, z * 0.3, outX, height - 1, outZ);
        tuft(plan, outX, height - 1, outZ, 1.2);
        if (random.nextInt(3) == 0) {
            plan.vine(Direction.from2DDataValue(random.nextInt(4)), 1, height - 1);
        }
    }

    private static void tuft(TreePlan plan, double x, int y, double z, double radius) {
        plan.disc(x, y, z, radius, 0.45);
        plan.disc(x, y + 1, z, radius - 0.6, 0.2);
    }

    /** A bush with a lopsided crown, as high as a player. */
    static void bush(TreePlan plan, RandomSource random) {
        double angle = random.nextDouble() * TURN;
        double x = 0.6 * Math.cos(angle);
        double z = 0.6 * Math.sin(angle);
        plan.post(0, 0, 0, 0);
        plan.disc(x, 0, z, 1.1, 0.5);
        // Wide enough that some of it is always whole.
        plan.disc(x, 1, z, 1.3 + 0.3 * random.nextDouble(), 0.4);
        if (random.nextInt(3) == 0) {
            plan.disc(x, 2, z, 0.6, 0);
        }
    }
}
