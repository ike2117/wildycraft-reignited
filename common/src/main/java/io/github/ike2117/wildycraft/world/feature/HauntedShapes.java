package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/**
 * The dead trees of Morytania's Haunted Woods. Each stands on splayed roots, and its few boughs part low and keep well away
 * from each other, so that there is sky between them: it should look like a hand that claws at the air.
 */
final class HauntedShapes {
    private static final double TURN = 2 * Math.PI;

    private HauntedShapes() {
    }

    static void tree(TreePlan plan, RandomSource random) {
        int shape = random.nextInt(10);
        double angle = random.nextDouble() * TURN;
        if (shape < 5) {
            hand(plan, random, angle);
        } else if (shape < 8) {
            fork(plan, random, angle);
        } else {
            hook(plan, random, angle);
        }
        claws(plan, random);
    }

    /** Roots that creep over the ground to most sides, one of them farther than the others. */
    private static void claws(TreePlan plan, RandomSource random) {
        int spared = random.nextInt(4);
        int longest = (spared + 1 + random.nextInt(3)) % 4;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side.get2DDataValue() != spared) {
                plan.root(side.getStepX(), 0, side.getStepZ());
            }
            if (side.get2DDataValue() == longest) {
                plan.root(side.getStepX() * 2, 0, side.getStepZ() * 2);
            }
        }
    }

    /** A trunk that opens into fingers, which spread and then rise, each to a height of its own. */
    private static void hand(TreePlan plan, RandomSource random, double turn) {
        int palm = 4 + random.nextInt(3);
        double x = 0.7 * Math.cos(turn);
        double z = 0.7 * Math.sin(turn);
        plan.twig(0, 0, 0, x, palm, z);
        int fingers = 3 + random.nextInt(2);
        for (int i = 0; i < fingers; i++) {
            double angle = turn + TURN * i / fingers + (random.nextDouble() - 0.5) * 0.4;
            double out = 3 + 0.8 * random.nextDouble();
            finger(plan, random, new double[] {x, palm, z}, angle, out, 2 + random.nextInt(2), 3 + random.nextInt(4));
        }
        // A thumb below the others, between two of them.
        if (random.nextInt(3) > 0) {
            finger(plan, random, new double[] {x * 0.6, palm - 2, z * 0.6}, turn + TURN / (2 * fingers), 2.8, 1, 1 + random.nextInt(2));
        }
    }

    /** From a point on the trunk out and up to a joint, and from there up to a tip that bends out a little more. */
    private static void finger(TreePlan plan, RandomSource random, double[] from, double angle, double out, int up, int tip) {
        double x = from[0] + out * Math.cos(angle);
        double z = from[2] + out * Math.sin(angle);
        double y = from[1] + up;
        plan.twig(from[0], from[1], from[2], x, y, z);
        double bent = angle + (random.nextDouble() - 0.5);
        plan.twig(x, y, z, x + 0.9 * Math.cos(bent), y + tip, z + 0.9 * Math.sin(bent));
        if (tip > 2 && random.nextInt(2) == 0) {
            // A nail that points away from the tree, so that it never closes the gap to the next finger.
            plan.twig(x, y + 1, z, x + 2 * Math.cos(angle), y + 2, z + 2 * Math.sin(angle));
        }
    }

    /** Two heavy limbs, one lower than the other, that each split again near the top. */
    private static void fork(TreePlan plan, RandomSource random, double turn) {
        int crotch = 3 + random.nextInt(2);
        plan.post(0, 0, crotch, 0);
        for (int i = 0; i < 2; i++) {
            double angle = turn + Math.PI * i + (random.nextDouble() - 0.5) * 0.6;
            double x = 2.6 * Math.cos(angle);
            double z = 2.6 * Math.sin(angle);
            double y = crotch + 2 + i;
            plan.twig(0, crotch, 0, x, y, z);
            double top = y + 2 + random.nextInt(2);
            plan.twig(x, y, z, x, top, z);
            for (int side = -1; side <= 1; side += 2) {
                finger(plan, random, new double[] {x, top, z}, angle + side * 0.95, 2.1, 1 + (side + 1) / 2, 2 + random.nextInt(3));
            }
        }
    }

    /** A trunk that leans far over, with claws that hang from its end and one that stands up behind. */
    private static void hook(TreePlan plan, RandomSource random, double turn) {
        int bend = 5 + random.nextInt(2);
        double x = 1.4 * Math.cos(turn);
        double z = 1.4 * Math.sin(turn);
        plan.twig(0, 0, 0, x, bend, z);
        double endX = 3.8 * Math.cos(turn);
        double endZ = 3.8 * Math.sin(turn);
        int top = bend + 3;
        plan.twig(x, bend, z, endX, top, endZ);
        for (int side = -1; side <= 1; side++) {
            double angle = turn + side * 1.15;
            double tipX = endX + 2.2 * Math.cos(angle);
            double tipZ = endZ + 2.2 * Math.sin(angle);
            plan.twig(endX, top, endZ, tipX, top + 1 - Math.abs(side), tipZ);
            plan.twig(tipX, top + 1 - Math.abs(side), tipZ, tipX, top - 1.0 - random.nextInt(2), tipZ);
        }
        finger(plan, random, new double[] {x, bend, z}, turn + Math.PI, 2.6, 2, 3 + random.nextInt(3));
    }
}
