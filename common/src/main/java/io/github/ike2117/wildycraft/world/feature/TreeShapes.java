package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** The silhouettes of Gielinor's trees. Each draws one tree into an empty plan. */
final class TreeShapes {
    private static final double TURN = 2 * Math.PI;
    /** Leaves inside a crown that nobody sees are left out, this far from its edge. */
    private static final double SHELL = 2.3;
    /** The radius of a crown from its lowest layer up. */
    private static final double[] CONE = {2.5, 3.7, 2.7, 3.2, 2.1, 2.6, 1.5, 1.9, 0.9, 0.5};
    private static final double[] DOME = {3.3, 4.8, 3.8, 3.4, 4.2, 3.1, 2.7, 3.2, 2.0, 1.0};
    /** How far a willow's strands hang down. */
    private static final int[] HANGING = {1, 2, 3, 4, 6, 7, 8};
    private static final double[] LOBE = {2.3, 3.2, 3.0, 2.7, 1.7};

    private TreeShapes() {
    }

    /** The most common tree there is: a pointed crown on a bare trunk with roots. */
    static void common(TreePlan plan, RandomSource random) {
        int bare = 3 + random.nextInt(2);
        plan.post(0, 0, bare + 5, 0);
        plan.roots(1, 75);
        double size = 0.92 + random.nextDouble() * 0.22;
        for (int i = 0; i < CONE.length; i++) {
            crown(plan, 0, bare + i, 0, CONE[i] * size, i == 0 || i > 5);
        }
    }

    /** A low, round bush, which one can look over. */
    static void shrub(TreePlan plan, RandomSource random) {
        plan.post(0, 0, 0, 0);
        double wide = 1.2 + random.nextDouble() * 1.1;
        double lean = random.nextDouble() - 0.5;
        plan.disc(lean, 0, -lean, wide, 0.4);
        plan.disc(lean, 1, -lean, wide - 0.7, 0.2);
    }

    /** A stout trunk below a round crown in three shaggy tiers. */
    static void oak(TreePlan plan, RandomSource random) {
        int bare = 3 + random.nextInt(2);
        plan.post(0, 0, bare + 6, 0);
        plan.roots(1, 100);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (random.nextInt(3) > 0) {
                plan.limb(0, bare + 1, 0, side.getStepX() * 2, bare + 2, side.getStepZ() * 2);
            }
        }
        for (int i = 0; i < DOME.length; i++) {
            crown(plan, 0, bare + i, 0, DOME[i], i == 0 || i > 7);
        }
    }

    /** An old oak with several crowns on wide limbs, high enough to walk under. */
    static void greatOak(TreePlan plan, RandomSource random) {
        thick(plan, 6);
        plan.roots(2, 85);
        double angle = random.nextDouble() * TURN;
        int limbs = 4 + random.nextInt(2);
        for (int i = 0; i < limbs; i++) {
            double x = 0.5 + 3.8 * Math.cos(angle);
            double z = 0.5 + 3.8 * Math.sin(angle);
            int y = 6 + random.nextInt(3);
            plan.limb(0.5, 4 + random.nextInt(2), 0.5, x, y + 1, z);
            lobe(plan, x, y, z);
            angle += TURN / limbs;
        }
        plan.post(0, 6, 11, 0);
        lobe(plan, 0.5, 9, 0.5);
        lobe(plan, 0.5, 11, 0.5);
    }

    /** A leaning trunk with three crowns at different heights, from which long strands hang down. */
    static void willow(TreePlan plan, RandomSource random) {
        double angle = random.nextDouble() * TURN;
        double leanX = Math.cos(angle);
        double leanZ = Math.sin(angle);
        plan.roots(1, 100);
        plan.limb(0, 0, 0, leanX, 4, leanZ);
        for (int i = 0; i < 3; i++) {
            double x = leanX + 3 * Math.cos(angle);
            double z = leanZ + 3 * Math.sin(angle);
            int top = 10 - 2 * i + random.nextInt(2);
            plan.limb(leanX, 4, leanZ, x, top - 1, z);
            veil(plan, random, x, top, z);
            angle += TURN / 3 + (random.nextDouble() - 0.5) * 0.5;
        }
    }

    private static void veil(TreePlan plan, RandomSource random, double x, int top, double z) {
        plan.disc(x, top, z, 1.5, 0.2);
        plan.disc(x, top - 1, z, 2.4, 0.2);
        int middleX = Mth.floor(x + 0.5);
        int middleZ = Mth.floor(z + 0.5);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                int length = distance > 1.9 && distance < 2.5 ? HANGING[random.nextInt(HANGING.length)]
                        : distance >= 1 && distance < 1.9 ? 1 + random.nextInt(2) : 0;
                strand(plan, middleX + dx, Math.max(1, top - 1 - length), top - 2, middleZ + dz);
            }
        }
    }

    private static void strand(TreePlan plan, int x, int from, int to, int z) {
        for (int y = from; y <= to; y++) {
            plan.crown(x, y, z);
        }
    }

    /** A thick old trunk with flat pads of needles on separate limbs. */
    static void yew(TreePlan plan, RandomSource random) {
        thick(plan, 7);
        plan.roots(2, 100);
        plan.post(0, 7, 12, 0);
        double angle = random.nextDouble() * TURN;
        for (int i = 0; i < 5; i++) {
            double out = 4.2 - 0.45 * i;
            double x = 0.5 + out * Math.cos(angle);
            double z = 0.5 + out * Math.sin(angle);
            int y = 5 + i + random.nextInt(2);
            plan.limb(0.5, y - 2, 0.5, x, y, z);
            plan.disc(x, y, z, 2.8, 0.5);
            plan.disc(x, y + 1, z, 1.9, 0.4);
            angle += TURN * 0.38;
        }
        plan.disc(0, 11, 0, 2.4, 0.4);
        plan.disc(0, 12, 0, 2.9, 0.5);
        plan.disc(0, 13, 0, 1.8, 0.4);
        plan.disc(0, 14, 0, 0.8, 0);
    }

    /** A dead tree: a short trunk that splits into claws. */
    static void snag(TreePlan plan, RandomSource random) {
        int fork = 2 + random.nextInt(3);
        plan.post(0, 0, fork, 0);
        plan.roots(1, 55);
        double angle = random.nextDouble() * TURN;
        int claws = 2 + random.nextInt(3);
        for (int i = 0; i < claws; i++) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            int elbow = fork + random.nextInt(2);
            int tip = elbow + 1 + random.nextInt(3);
            plan.limb(0, fork, 0, 1.6 * cos, elbow, 1.6 * sin);
            plan.limb(1.6 * cos, elbow, 1.6 * sin, 2.4 * cos, tip, 2.4 * sin);
            angle += TURN / claws + (random.nextDouble() - 0.5) * 0.7;
        }
        if (random.nextBoolean()) {
            plan.post(0, fork, fork + 2 + random.nextInt(2), 0);
        }
    }

    /** What is left of a tree that was blown over. */
    static void stump(TreePlan plan, RandomSource random) {
        plan.post(0, 0, random.nextInt(2), 0);
        plan.roots(1, 60);
        boolean alongX = random.nextBoolean();
        int side = random.nextBoolean() ? 1 : -1;
        int length = 3 + random.nextInt(3);
        for (int i = 2; i < 2 + length; i++) {
            plan.wood(alongX ? i * side : 0, 0, alongX ? 0 : i * side, alongX ? Direction.Axis.X : Direction.Axis.Z);
        }
    }

    /** A tall, slender trunk below a flat parasol. */
    static void teak(TreePlan plan, RandomSource random) {
        int height = 9 + random.nextInt(4);
        plan.post(0, 0, height, 0);
        plan.roots(1, 80);
        double angle = random.nextDouble() * TURN;
        for (int i = 0; i < 3; i++) {
            double x = 3 * Math.cos(angle);
            double z = 3 * Math.sin(angle);
            plan.limb(0, height - 3, 0, x, height - 1, z);
            plan.disc(x, height, z, 2.4, 0.3);
            plan.disc(x, height + 1, z, 1.4, 0.3);
            angle += TURN / 3;
        }
        plan.disc(0, height + 1, 0, 2.6, 0.3);
        plan.disc(0, height + 2, 0, 1.4, 0.3);
    }

    /** A palm that leans, with fronds that rise a little and then droop. */
    static void palm(TreePlan plan, RandomSource random) {
        double angle = random.nextDouble() * TURN;
        int height = 7 + random.nextInt(4);
        double x = 2.2 * Math.cos(angle);
        double z = 2.2 * Math.sin(angle);
        plan.limb(0, 0, 0, x * 0.35, height * 0.55, z * 0.35);
        plan.limb(x * 0.35, height * 0.55, z * 0.35, x, height, z);
        plan.disc(x, height + 1, z, 1.1, 0);
        int fronds = 7;
        for (int i = 0; i < fronds; i++) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            for (int out = 1; out <= 4; out++) {
                int y = height + (out < 3 ? 1 : 3 - out);
                plan.crown(Mth.floor(x + out * cos + 0.5), y, Mth.floor(z + out * sin + 0.5));
            }
            angle += TURN / fronds;
        }
    }

    private static void thick(TreePlan plan, int height) {
        for (int i = 0; i < 4; i++) {
            plan.post(i & 1, 0, height - (i == 0 ? 0 : i), i >> 1);
        }
    }

    private static void lobe(TreePlan plan, double x, int y, double z) {
        for (int i = 0; i < LOBE.length; i++) {
            crown(plan, x, y + i, z, LOBE[i], i == 0 || i > 2);
        }
    }

    private static void crown(TreePlan plan, double x, int y, double z, double radius, boolean full) {
        plan.ring(x, y, z, full ? 0 : Math.max(0, radius - SHELL), radius, 0.3);
    }
}
