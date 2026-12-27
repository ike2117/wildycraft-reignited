package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/**
 * The trees of Morytania's Haunted Woods. Each dead one stands on splayed roots, and its few boughs part low and keep well away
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
        // What hangs in it is little, so that the shape stays clear.
        if (random.nextInt(2) == 0) {
            plan.vine(Direction.from2DDataValue(random.nextInt(4)), 3, 6);
        }
        plan.shreds(4, 7);
        if (random.nextInt(3) == 0) {
            plan.web(5, 9);
        }
    }

    /** The oldest tree of the woods: three heavy limbs on one foot, that each part into claws high above all others. */
    static void patriarch(TreePlan plan, RandomSource random) {
        for (int i = 0; i < 4; i++) {
            plan.trunk(i & 1, 2, i >> 1);
        }
        plan.roots(2, 100);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.root(side.getStepX() * 3, 0, side.getStepZ() * 3);
        }
        double turn = random.nextDouble() * TURN;
        for (int i = 0; i < 3; i++) {
            double angle = turn + TURN * i / 3 + (random.nextDouble() - 0.5) * 0.4;
            double x = 0.5 + 2.6 * Math.cos(angle);
            double z = 0.5 + 2.6 * Math.sin(angle);
            int elbow = 6 + random.nextInt(2);
            int top = 11 + 2 * i;
            plan.twig(0.5, 2, 0.5, x, elbow, z);
            plan.twig(x, elbow, z, x + 0.5 * Math.cos(angle), top, z + 0.5 * Math.sin(angle));
            for (int side = -1; side <= 1; side += 2) {
                finger(plan, random, new double[] {x, top, z}, angle + side * 1.1, 2.3, 2 + (side + 1) / 2, 2 + random.nextInt(3));
            }
            finger(plan, random, new double[] {x, elbow + 1, z}, angle + 0.5, 2.6, 2, 2 + random.nextInt(2));
        }
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 2, 10);
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 5, 13);
        plan.shreds(5, 12);
        plan.web(4, 9);
    }

    /** A crooked tree on arched roots that is not quite dead: its flat dark roof takes the light from the ground around it. */
    static void gloomTree(TreePlan plan, RandomSource random) {
        double turn = random.nextDouble() * TURN;
        double x = 1.2 * Math.cos(turn);
        double z = 1.2 * Math.sin(turn);
        plan.foot(2);
        plan.twig(0, 0, 0, x, 3, z);
        plan.twig(x, 3, z, 0, 6, 0);
        int boughs = 4 + random.nextInt(2);
        for (int i = 0; i < boughs; i++) {
            double angle = turn + TURN * i / boughs + (random.nextDouble() - 0.5) * 0.5;
            double out = 3.2 + 1.2 * random.nextDouble();
            int top = 7 + random.nextInt(2);
            double endX = out * Math.cos(angle);
            double endZ = out * Math.sin(angle);
            plan.twig(0, 5 + i % 2, 0, endX, top, endZ);
            plan.disc(endX, top + 1, endZ, 2.2, 0.4);
            plan.disc(endX, top, endZ, 3, 0.35);
        }
        plan.disc(0, 8, 0, 3.2, 0.3);
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 2, 6);
        plan.shreds(4, 22);
    }

    /** A tree that a storm has thrown over: the torn foot stands on edge, and the trunk lies away from it. */
    static void deadfall(TreePlan plan, RandomSource random) {
        Direction along = Direction.from2DDataValue(random.nextInt(4));
        Direction side = along.getClockWise();
        plan.lying(along, 3 + random.nextInt(2));
        plan.post(0, 0, 2 + random.nextInt(2), 0);
        for (int turn = -1; turn <= 1; turn += 2) {
            plan.root(side.getStepX() * turn, random.nextInt(2), side.getStepZ() * turn);
            plan.wood(side.getStepX() * turn, 2, side.getStepZ() * turn, side.getAxis());
        }
        if (random.nextInt(2) == 0) {
            plan.sprout(-2 * along.getStepX(), 1, -2 * along.getStepZ());
        }
        plan.shreds(1, 40);
        if (random.nextInt(3) == 0) {
            plan.web(1, 2);
        }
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

    /** A tall trunk with fingers that leave it one above the other, all around, and sweep up. */
    private static void hand(TreePlan plan, RandomSource random, double turn) {
        int palm = 6 + random.nextInt(3);
        double x = 0.7 * Math.cos(turn);
        double z = 0.7 * Math.sin(turn);
        plan.twig(0, 0, 0, x, palm, z);
        int fingers = 3 + random.nextInt(2);
        for (int i = 0; i < fingers; i++) {
            double angle = turn + TURN * i / fingers + (random.nextDouble() - 0.5) * 0.4;
            double out = 2.2 + 0.7 * random.nextDouble();
            // From one point, they would run together into a club of wood.
            double part = (double) (palm - i) / palm;
            finger(plan, random, new double[] {x * part, palm - i, z * part}, angle, out, 3 + random.nextInt(2), 2 + random.nextInt(3));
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
        int crotch = 5 + random.nextInt(2);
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

    /** A trunk that leans far over, with claws at its end that curl up again and one that stands up behind. */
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
            plan.twig(tipX, top + 1 - Math.abs(side), tipZ, tipX + 0.8 * Math.cos(angle), top + 3 - Math.abs(side) + random.nextInt(2),
                    tipZ + 0.8 * Math.sin(angle));
        }
        finger(plan, random, new double[] {x, bend, z}, turn + Math.PI, 2.6, 2, 3 + random.nextInt(3));
    }
}
