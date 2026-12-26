package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * What stands and lies in Mort Myre. Nothing leaves less than two blocks of room below it, so that one gets through, and nothing
 * but crowns is farther out than 4: rocks may be that close.
 */
final class MireShapes {
    private static final double TURN = 2 * Math.PI;
    /** Strands end above a person's head. */
    private static final int HEADROOM = 2;
    private static final double NEAR = 4.5;
    private static final int OVER_ROCKS = 5;

    private MireShapes() {
    }

    /** A rotten log of three to five blocks that lies across the way, often with what is left of a bough. */
    static void log(TreePlan plan, RandomSource random) {
        Direction along = Direction.from2DDataValue(random.nextInt(4));
        Direction side = along.getClockWise();
        plan.lying(along, 2 + random.nextInt(3));
        int stub = random.nextInt(3);
        for (int y = 1; y <= stub; y++) {
            plan.wood(0, y, 0, Direction.Axis.Y);
        }
        if (random.nextInt(2) == 0) {
            plan.root(side.getStepX(), 0, side.getStepZ());
        }
    }

    /** An arch of root that one can walk under, or a low one to climb over. */
    static void root(TreePlan plan, RandomSource random) {
        Direction side = Direction.from2DDataValue(random.nextInt(4));
        boolean high = random.nextInt(3) > 0;
        int top = high ? 2 : 1;
        int out = high ? 3 : 2;
        plan.post(0, 0, top, 0);
        plan.root(side.getStepX() * out, 1, side.getStepZ() * out);
        for (int i = 1; i <= out; i++) {
            plan.wood(side.getStepX() * i, top, side.getStepZ() * i, side.getAxis());
        }
        if (high && random.nextInt(4) == 0) {
            plan.web(1, 1);
        }
    }

    /** A crooked dead trunk that forks into a few bare twigs, with a vine up one side. */
    static void snag(TreePlan plan, RandomSource random) {
        int height = 4 + random.nextInt(3);
        double angle = random.nextDouble() * TURN;
        double elbowX = 1.3 * Math.cos(angle);
        double elbowZ = 1.3 * Math.sin(angle);
        double back = angle + 2 + random.nextDouble();
        double topX = elbowX + 1.2 * Math.cos(back);
        double topZ = elbowZ + 1.2 * Math.sin(back);
        plan.roots(1, 50);
        plan.twig(0, 0, 0, elbowX, height / 2, elbowZ);
        plan.twig(elbowX, height / 2, elbowZ, topX, height, topZ);
        plan.twig(elbowX, height / 2, elbowZ, elbowX + 1.8 * Math.cos(angle), height / 2 + 1, elbowZ + 1.8 * Math.sin(angle));
        for (int side = -1; side <= 1; side += 2) {
            double turned = back + side;
            double x = topX + 1.7 * Math.cos(turned);
            double z = topZ + 1.7 * Math.sin(turned);
            plan.twig(topX, height, topZ, x, height + 1, z);
            plan.twig(x, height + 1, z, x + 0.5 * Math.cos(turned), height + 2 + random.nextInt(2), z + 0.5 * Math.sin(turned));
        }
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 1, height - 1);
        plan.shreds(2, 14);
    }

    /** A gaunt willow that leans low over the bog, with tattered strands of leaves. */
    static void willow(TreePlan plan, RandomSource random) {
        double angle = random.nextDouble() * TURN;
        double leanX = 1.8 * Math.cos(angle);
        double leanZ = 1.8 * Math.sin(angle);
        plan.roots(1, 100);
        plan.limb(0, 0, 0, 0.4 * leanX, 3, 0.4 * leanZ);
        plan.limb(0.4 * leanX, 3, 0.4 * leanZ, leanX, 5, leanZ);
        for (int i = 0; i < 3; i++) {
            bough(plan, random, new double[] {leanX, 5, leanZ}, angle, 2.8, 6 + random.nextInt(3), false);
            angle += TURN / 3 + (random.nextDouble() - 0.5) * 0.7;
        }
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 1, 4);
        plan.shreds(3, 16);
    }

    /** The oldest willow of the swamp: a thick hollow foot, and heavy boughs all around that nearly sweep the ground. */
    static void patriarch(TreePlan plan, RandomSource random) {
        for (int i = 0; i < 4; i++) {
            plan.trunk(i & 1, 5, i >> 1);
        }
        plan.roots(2, 100);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.root(side.getStepX() * 3, 0, side.getStepZ() * 3);
        }
        double angle = random.nextDouble() * TURN;
        plan.limb(0.5, 5, 0.5, 0.5 + Math.cos(angle), 10, 0.5 + Math.sin(angle));
        for (int i = 0; i < 5; i++) {
            int top = 8 + 2 * (i % 2) + random.nextInt(2);
            bough(plan, random, new double[] {0.5, 5, 0.5}, angle, 4, top, true);
            angle += TURN / 5 + (random.nextDouble() - 0.5) * 0.3;
        }
        leaves(plan, random, 0.5 + Math.cos(angle), 11, 0.5 + Math.sin(angle), true);
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 1, 7);
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 3, 9);
        plan.shreds(3, 20);
        plan.web(3, 7);
    }

    /** A limb that goes up and out and then hangs down again, with leaves on it. */
    private static void bough(TreePlan plan, RandomSource random, double[] from, double angle, double out, int top, boolean alone) {
        double x = from[0] + out * Math.cos(angle);
        double z = from[2] + out * Math.sin(angle);
        plan.limb(from[0], from[1], from[2], x, top, z);
        plan.limb(x, top, z, x + 1.4 * Math.cos(angle), top - 2, z + 1.4 * Math.sin(angle));
        leaves(plan, random, x, top, z, alone);
    }

    /** A torn cap of leaves, and strands of all lengths below its edge. They stay above any rocks, which only a tree that is alone has none of. */
    private static void leaves(TreePlan plan, RandomSource random, double x, int top, double z, boolean alone) {
        plan.disc(x, top + 1, z, 1.4, 0.4);
        plan.disc(x, top, z, 2.3, 0.4);
        int middleX = Mth.floor(x + 0.5);
        int middleZ = Mth.floor(z + 0.5);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int length = random.nextInt(5) < 2 ? 1 + random.nextInt(alone ? 7 : 4) : 0;
                int lowest = alone || Math.hypot(middleX + dx, middleZ + dz) < NEAR ? HEADROOM : OVER_ROCKS;
                for (int y = top - 1; dx * dx + dz * dz < 6 && y >= Math.max(lowest, top - length); y--) {
                    plan.crown(middleX + dx, y, middleZ + dz);
                }
            }
        }
    }
}
