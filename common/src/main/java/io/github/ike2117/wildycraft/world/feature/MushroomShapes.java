package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.util.RandomSource;

/** The silhouettes of Fossil Island's giant mushrooms. Caps are hollow, so one looks up at their gills. */
final class MushroomShapes {
    private static final double TURN = 2 * Math.PI;

    private MushroomShapes() {
    }

    /** The tallest: a swollen foot, a wide flat cap, and a smaller pointed one on top of it. */
    static void tall(TreePlan plan, RandomSource random) {
        int height = 9 + random.nextInt(5);
        double wide = 4.6 + random.nextDouble();
        foot(plan);
        plan.post(0, 0, height + 4, 0);
        plan.ring(0, height - 1, 0, wide - 1.1, wide + 0.3, 0.15);
        plan.disc(0, height, 0, wide, 0);
        plan.disc(0, height + 1, 0, wide - 1.6, 0.1);
        plan.ring(0, height + 4, 0, 1.6, 2.7, 0);
        plan.disc(0, height + 5, 0, 2.3, 0);
        plan.disc(0, height + 6, 0, 1.2, 0);
        plan.crown(0, height + 7, 0);
    }

    /** A pointed bell on a bent stem. */
    static void bell(TreePlan plan, RandomSource random) {
        int height = 5 + random.nextInt(5);
        double angle = random.nextDouble() * TURN;
        double x = 1.4 * Math.cos(angle);
        double z = 1.4 * Math.sin(angle);
        double wide = height > 6 ? 3.7 : 2.8;
        plan.limb(0, 0, 0, x, height, z);
        plan.ring(x, height - 1, z, wide - 1.1, wide, 0.1);
        plan.ring(x, height, z, wide - 1.6, wide - 0.2, 0);
        plan.disc(x, height + 1, z, wide - 1, 0);
        plan.disc(x, height + 2, z, wide - 1.9, 0);
        plan.disc(x, height + 3, z, 0.6, 0);
    }

    /** A small umbrella at eye level. */
    static void small(TreePlan plan, RandomSource random) {
        int height = 2 + random.nextInt(3);
        plan.post(0, 0, height, 0);
        plan.ring(0, height, 0, 0.5, 2.3, 0);
        plan.disc(0, height + 1, 0, 1.2, 0);
    }

    /** A mushtree: a stem that winds up from a hollow foot, and a saucer with a turned-up edge. */
    static void mushtree(TreePlan plan, RandomSource random) {
        int height = 8 + random.nextInt(3);
        double angle = random.nextDouble() * TURN;
        double x = 1.6 * Math.cos(angle);
        double z = 1.6 * Math.sin(angle);
        foot(plan);
        plan.limb(0, 0, 0, x, height * 0.5, z);
        plan.limb(x, height * 0.5, z, 0, height, 0);
        plan.disc(0, height + 1, 0, 4.4, 0);
        plan.ring(0, height + 2, 0, 3.4, 5.6, 0.2);
        plan.disc(0, height + 2, 0, 1.8, 0);
    }

    /** A sulliuscep: thick stalks from one root, each with a cap of its own, and all of one flesh. */
    static void cluster(TreePlan plan, RandomSource random) {
        double angle = random.nextDouble() * TURN;
        plan.trunk(0, 1, 0);
        plan.pad(0, 0, 1.5);
        for (int i = 0; i < 3; i++) {
            double x = 2.4 * Math.cos(angle);
            double z = 2.4 * Math.sin(angle);
            int height = 3 + 2 * i;
            stalk(plan, x, z, height);
            plan.disc(x, height, z, 2.3, 0.2);
            plan.disc(x, height + 1, z, 1.5, 0);
            angle += TURN / 3;
        }
    }

    private static void stalk(TreePlan plan, double x, double z, int height) {
        plan.pad(x * 0.45, z * 0.45, 1.1);
        for (int y = 1; y < height; y++) {
            double out = Math.min(1, 0.45 + 0.35 * y);
            plan.disc(x * out, y, z * out, y < 2 ? 1.1 : 0.7, 0);
        }
    }

    private static void foot(TreePlan plan) {
        plan.root(1, 1, 0);
        plan.root(-1, 1, 0);
        plan.root(0, 1, 1);
        plan.root(0, 2, -1);
        plan.root(1, 0, 1);
        plan.root(-1, 0, -1);
    }
}
