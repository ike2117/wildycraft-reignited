package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** The silhouettes of the trees that each belong to one region of Gielinor. Each draws one tree into an empty plan. */
final class RegionShapes {
    private static final double TURN = 2 * Math.PI;
    /** Where the wind of the north blows to. */
    private static final double LEE_X = 0.86;
    private static final double LEE_Z = 0.5;

    /** How wide the layers of a magic tree's crown are, from the bottom up. */
    private static final double[] DOME = {0.93, 1, 1, 0.94, 0.83, 0.66, 0.4};

    private RegionShapes() {
    }

    // ---- Kandarin ----

    /** A maple: three ragged skirts of leaves one over the other, the lowest the widest, on a short stout trunk. */
    static void maple(TreePlan plan, RandomSource random) {
        int bare = 3 + random.nextInt(2);
        double size = 0.88 + random.nextDouble() * 0.2;
        plan.post(0, 0, bare + 7, 0);
        plan.roots(1, 90);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.limb(0, bare, 0, side.getStepX() * 2, bare + 1, side.getStepZ() * 2);
        }
        for (int tier = 0; tier < 3; tier++) {
            double wide = (4.4 - 0.95 * tier) * size;
            double x = random.nextDouble() - 0.5;
            double z = random.nextDouble() - 0.5;
            int y = bare + 1 + 3 * tier;
            plan.ring(x, y - 1, z, wide - 1.1, wide + 0.3, 0.5);
            plan.disc(x, y, z, wide, 0.15);
            plan.disc(x, y + 1, z, wide - 0.9, 0.15);
            plan.disc(x, y + 2, z, wide - 1.9, 0);
        }
        plan.disc(0, bare + 10, 0, 1.1, 0);
    }

    // ---- Tirannwn ----

    /** An evergreen of Isafdar: narrow and tall, in uneven skirts whose tips droop, almost down to the ground. */
    static void elvenPine(TreePlan plan, RandomSource random) {
        int top = 13 + random.nextInt(7);
        int bare = 2 + random.nextInt(2);
        double wide = 3.3 + random.nextDouble() * 0.8;
        plan.post(0, 0, top - 1, 0);
        plan.roots(1, 100);
        int y = bare;
        for (int tier = 0; tier < 8 && y < top - 1; tier++) {
            double left = 1 - (double) (y - bare) / (top - bare);
            double radius = 0.7 + (wide - 0.7) * left;
            double x = (random.nextDouble() - 0.5) * 0.9 * left;
            double z = (random.nextDouble() - 0.5) * 0.9 * left;
            plan.ring(x, y - 1, z, radius - 0.8, radius + 0.4, 0.62);
            plan.disc(x, y, z, radius, 0.3);
            plan.disc(x, y + 1, z, radius * 0.66, 0.2);
            y += 2 + (left > 0.45 && random.nextInt(2) == 0 ? 1 : 0);
        }
        plan.disc(0, top - 1, 0, 1.1, 0.3);
        plan.crown(0, top, 0);
        plan.crown(0, top + 1, 0);
    }

    /** Dead wood of Isafdar: a flared foot, and two or three long prongs that stand up from it like fingers. */
    static void elvenSnag(TreePlan plan, RandomSource random) {
        int fork = 3 + random.nextInt(3);
        double angle = random.nextDouble() * TURN;
        plan.post(0, 0, fork, 0);
        plan.foot(1);
        int prongs = 2 + random.nextInt(2);
        for (int i = 0; i < prongs; i++) {
            double out = 1.2 + 0.7 * random.nextDouble();
            double x = out * Math.cos(angle);
            double z = out * Math.sin(angle);
            int height = fork + 4 + random.nextInt(4) - i;
            plan.limb(0, fork, 0, x, fork + 2, z);
            plan.limb(x, fork + 2, z, x * 1.25, height, z * 1.25);
            angle += TURN / prongs + (random.nextDouble() - 0.5) * 0.6;
        }
    }

    /** A family of round-capped mushrooms, one of them higher than a player and the rest around its foot. */
    static void isafdarMushrooms(TreePlan plan, RandomSource random) {
        int height = 3 + random.nextInt(3);
        double wide = height > 4 ? 2.9 : 2.3;
        plan.post(0, 0, height + 1, 0);
        plan.ring(0, height, 0, wide - 0.9, wide, 0);
        plan.disc(0, height + 1, 0, wide - 0.4, 0);
        plan.disc(0, height + 2, 0, wide - 1.4, 0);
        double angle = random.nextDouble() * TURN;
        int young = 1 + random.nextInt(3);
        for (int i = 0; i < young; i++) {
            double out = 3.2 + 1.2 * random.nextDouble();
            int x = Mth.floor(out * Math.cos(angle) + 0.5);
            int z = Mth.floor(out * Math.sin(angle) + 0.5);
            int stem = random.nextInt(2);
            plan.root(x, stem, z);
            plan.disc(x, stem + 1, z, i == 0 ? 1.1 : 0.5, 0);
            angle += TURN * 0.3;
        }
    }

    /**
     * A magic tree: a stout trunk that spreads its roots wide, below a round dome of leaves whose edge hangs down in strands.
     */
    static void magicTree(TreePlan plan, RandomSource random) {
        int bare = 5 + random.nextInt(2);
        double wide = 4.4 + 0.5 * random.nextDouble();
        for (int i = 0; i < 4; i++) {
            plan.trunk(i & 1, bare + 3, i >> 1);
        }
        plan.roots(2, 100);
        for (int i = 0; i < 4; i++) {
            int along = random.nextInt(2);
            plan.root(i < 2 ? i * 5 - 2 : along, 0, i < 2 ? along : (i - 2) * 5 - 2);
        }
        for (int i = 0; i < 8; i++) {
            double angle = TURN * i / 8;
            int from = bare + i % 2 * 3;
            plan.limb(0.5, from, 0.5, 0.5 + 2.7 * Math.cos(angle), from + 2, 0.5 + 2.7 * Math.sin(angle));
        }
        for (int layer = 0; layer < DOME.length; layer++) {
            plan.disc(0.5, bare + 1 + layer, 0.5, wide * DOME[layer], 0.12);
        }
        plan.ring(0.5, bare, 0.5, wide * 0.7, wide * 0.95, 0.5);
        plan.ring(0.5, bare - 1, 0.5, wide * 0.8, wide * 0.92, 0.8);
    }

    // ---- Morytania ----

    /** A log that lies in the mire, mostly with the stub of a branch. */
    static void mireLog(TreePlan plan, RandomSource random) {
        plan.lying(Direction.from2DDataValue(random.nextInt(4)), 2 + random.nextInt(3));
        if (random.nextInt(3) > 0) {
            plan.wood(0, 1, 0, Direction.Axis.Y);
        }
    }

    /** A root that comes out of the mire, bends over and goes back in, with a thorn on its back. */
    static void mireRoot(TreePlan plan, RandomSource random) {
        Direction side = Direction.from2DDataValue(random.nextInt(4));
        int high = 1 + random.nextInt(2);
        int wide = 2 + random.nextInt(2);
        int x = side.getStepX();
        int z = side.getStepZ();
        plan.post(0, 0, high, 0);
        plan.limb(0, high, 0, x * wide, high, z * wide);
        plan.root(x * wide, high, z * wide);
        plan.wood(x, high + 1, z, Direction.Axis.Y);
        if (random.nextInt(2) == 0) {
            plan.limb(x * wide, high, z * wide, x * (wide + 1) + z, high + 1, z * (wide + 1) + x);
        }
    }

    /** A dead tree of the Haunted Woods: tall, with boughs that reach out and then claw at the sky. */
    static void hauntedTree(TreePlan plan, RandomSource random) {
        int height = 7 + random.nextInt(4);
        double lean = random.nextDouble() * 1.2;
        double angle = random.nextDouble() * TURN;
        double topX = lean * Math.cos(angle);
        double topZ = lean * Math.sin(angle);
        plan.limb(0, 0, 0, topX, height, topZ);
        plan.foot(1 + random.nextInt(2));
        int boughs = 4 + random.nextInt(3);
        for (int i = 0; i < boughs; i++) {
            double part = 0.5 + 0.5 * i / (boughs - 1);
            claw(plan, random, topX * part, height * part, topZ * part, angle, 2.6 - part);
            angle += TURN * (0.29 + 0.12 * random.nextDouble());
        }
        plan.limb(topX, height, topZ, topX, height + 2 + random.nextInt(3), topZ);
    }

    /** Outwards, then up, with a twig at the bend. */
    private static void claw(TreePlan plan, RandomSource random, double x, double y, double z, double angle, double reach) {
        double elbowX = x + (reach + 0.6) * Math.cos(angle);
        double elbowY = y + 0.6 + random.nextDouble();
        double elbowZ = z + (reach + 0.6) * Math.sin(angle);
        plan.limb(x, y, z, elbowX, elbowY, elbowZ);
        double tipX = elbowX + 0.9 * Math.cos(angle);
        double tipZ = elbowZ + 0.9 * Math.sin(angle);
        plan.limb(elbowX, elbowY, elbowZ, tipX, elbowY + 2.5 + 2 * random.nextDouble(), tipZ);
        if (random.nextInt(3) > 0) {
            double aside = angle + (random.nextBoolean() ? 1.3 : -1.3);
            plan.limb(elbowX, elbowY, elbowZ, elbowX + 1.7 * Math.cos(aside), elbowY + 1.6, elbowZ + 1.7 * Math.sin(aside));
        }
    }

    /** A swollen trunk that tapers like a bottle, below one or two small round crowns. */
    static void bottleTree(TreePlan plan, RandomSource random) {
        int height = 6 + random.nextInt(3);
        plan.post(0, 0, height, 0);
        plan.foot(4);
        for (int i = 0; i < 4; i++) {
            plan.root((i & 1) * 2 - 1, 1, (i & 2) - 1);
        }
        ball(plan, 0, height + 1, 0, 2.6);
        if (random.nextInt(3) > 0) {
            double angle = random.nextDouble() * TURN;
            double x = 2.8 * Math.cos(angle);
            double z = 2.8 * Math.sin(angle);
            plan.limb(0, 4, 0, x, 5, z);
            ball(plan, x, 6, z, 1.6);
        }
    }

    private static void ball(TreePlan plan, double x, int y, double z, double radius) {
        int half = Mth.ceil(radius);
        for (int dy = -half; dy <= half; dy++) {
            double left = radius * radius - dy * dy;
            if (left > 0) {
                plan.disc(x, y + dy, z, Math.sqrt(left) + 0.2, 0.1);
            }
        }
    }

    // ---- Karamja and the desert ----

    /** A tall palm of the jungle, nearly straight. */
    static void junglePalm(TreePlan plan, RandomSource random) {
        palm(plan, random, 8 + random.nextInt(10), 0.4 + 1.3 * random.nextDouble());
    }

    /** A palm of an oasis. */
    static void datePalm(TreePlan plan, RandomSource random) {
        palm(plan, random, 7 + random.nextInt(4), 0.8 + 1.4 * random.nextDouble());
    }

    /** A palm that leans far over the beach. */
    static void coastPalm(TreePlan plan, RandomSource random) {
        palm(plan, random, 5 + random.nextInt(4), 2.4 + 0.6 * random.nextDouble());
    }

    private static void palm(TreePlan plan, RandomSource random, int height, double lean) {
        double angle = random.nextDouble() * TURN;
        double x = lean * Math.cos(angle);
        double z = lean * Math.sin(angle);
        plan.roots(1, 30);
        plan.limb(0, 0, 0, x * 0.2, height * 0.4, z * 0.2);
        plan.limb(x * 0.2, height * 0.4, z * 0.2, x * 0.6, height * 0.75, z * 0.6);
        plan.limb(x * 0.6, height * 0.75, z * 0.6, x, height, z);
        int middleX = Mth.floor(x + 0.5);
        int middleZ = Mth.floor(z + 0.5);
        plan.crown(middleX, height + 1, middleZ);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            frond(plan, middleX, height, middleZ, side, random.nextInt(3) == 0);
            if (random.nextInt(4) > 0) {
                hangingFrond(plan, middleX, height, middleZ, side);
            }
        }
    }

    /**
     * One long narrow frond: out, to the side by a block if it is bent, and then down. Each block follows the one before, so
     * that the tip is no farther from the wood than leaves can live.
     */
    private static void frond(TreePlan plan, int x, int y, int z, Direction side, boolean bent) {
        Direction aside = side.getClockWise();
        int dx = side.getStepX();
        int dz = side.getStepZ();
        int bend = bent ? 1 : 0;
        plan.crown(x + dx, y, z + dz);
        plan.crown(x + dx * 2, y, z + dz * 2);
        int endX = x + aside.getStepX() * bend;
        int endZ = z + aside.getStepZ() * bend;
        plan.crown(endX + dx * 2, y, endZ + dz * 2);
        plan.crown(endX + dx * 3, y, endZ + dz * 3);
        plan.crown(endX + dx * 3, y - 1, endZ + dz * 3);
        if (!bent) {
            plan.crown(x + dx * 4, y - 1, z + dz * 4);
            plan.crown(x + dx * 4, y - 2, z + dz * 4);
        }
    }

    /** An old frond between two others, which hangs down. */
    private static void hangingFrond(TreePlan plan, int x, int y, int z, Direction side) {
        Direction next = side.getClockWise();
        int dx = side.getStepX() + next.getStepX();
        int dz = side.getStepZ() + next.getStepZ();
        plan.crown(x + dx, y, z + dz);
        plan.crown(x + dx, y - 1, z + dz);
        plan.crown(x + dx + side.getStepX(), y - 1, z + dz + side.getStepZ());
        plan.crown(x + dx + side.getStepX(), y - 2, z + dz + side.getStepZ());
    }

    /** A young palm: a rosette of fronds at eye level. */
    static void palmShrub(TreePlan plan, RandomSource random) {
        int height = random.nextInt(2);
        plan.post(0, 0, height, 0);
        plan.crown(0, height + 1, 0);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.crown(side.getStepX(), height + 1, side.getStepZ());
            plan.crown(side.getStepX() * 2, height + 1, side.getStepZ() * 2);
            if (random.nextInt(3) > 0) {
                plan.crown(side.getStepX() * 2, height, side.getStepZ() * 2);
                plan.crown(side.getStepX() * 3, height, side.getStepZ() * 3);
            }
        }
    }

    /** A mahogany: a thick trunk above the palms, below wide flat boughs. */
    static void mahogany(TreePlan plan, RandomSource random) {
        int height = 11 + random.nextInt(4);
        for (int i = 0; i < 4; i++) {
            plan.trunk(i & 1, height - 3 * i, i >> 1);
        }
        plan.roots(2, 90);
        double angle = random.nextDouble() * TURN;
        int limbs = 4;
        for (int i = 0; i < limbs; i++) {
            double x = 0.5 + 3.4 * Math.cos(angle);
            double z = 0.5 + 3.4 * Math.sin(angle);
            int y = height - 3 + i;
            plan.limb(0, y - 2, 0, x, y, z);
            plan.disc(x, y, z, 2.9, 0.4);
            plan.disc(x, y + 1, z, 2.1, 0.3);
            angle += TURN * 0.38;
        }
        plan.disc(0, height + 1, 0, 3.1, 0.3);
        plan.disc(0, height + 2, 0, 2, 0.2);
    }

    // ---- The north ----

    /** An old pine of the ice lands: a few broad shelves far apart, so that snow lies on all of them. Some have lost their tops. */
    static void arcticPine(TreePlan plan, RandomSource random) {
        int tiers = 3 + random.nextInt(3);
        int bare = 2 + random.nextInt(2);
        double angle = random.nextDouble() * TURN;
        double wide = 3.1 + 0.25 * tiers * random.nextDouble();
        int top = bare + 3 * tiers - 1;
        plan.post(0, 0, top, 0);
        plan.roots(1, 100);
        for (int tier = 0; tier < tiers; tier++) {
            double radius = 1 + (wide - 1) * (1 - (double) tier / tiers);
            // Each shelf reaches out to another side, and between two of them the trunk is bare.
            double x = Math.cos(angle) * 1.1;
            double z = Math.sin(angle) * 1.1;
            int y = bare + 3 * tier;
            plan.ring(x, y, z, radius - 0.6, radius + 0.45, 0.45);
            plan.disc(x, y + 1, z, radius, 0.2);
            angle += TURN * (0.36 + 0.2 * random.nextDouble());
        }
        if (random.nextInt(3) > 0) {
            plan.disc(0, top, 0, 1.1, 0);
            plan.crown(0, top + 1, 0);
            plan.crown(0, top + 2, 0);
        }
    }

    /** A pine that the wind has bent: its trunk leans, and all its shelves are on the side away from the wind. */
    static void windPine(TreePlan plan, RandomSource random) {
        int height = 6 + random.nextInt(4);
        double lean = 1.5 + 1.2 * random.nextDouble();
        plan.limb(0, 0, 0, LEE_X * lean * 0.3, height * 0.5, LEE_Z * lean * 0.3);
        plan.limb(LEE_X * lean * 0.3, height * 0.5, LEE_Z * lean * 0.3, LEE_X * lean, height, LEE_Z * lean);
        plan.roots(1, 100);
        int shelves = 3 + random.nextInt(2);
        for (int i = 0; i < shelves; i++) {
            double part = 0.45 + 0.55 * i / (shelves - 1);
            double bend = part * part * lean;
            double out = 2.4 - part;
            int y = Mth.floor(height * part + 0.5);
            double x = LEE_X * (bend + out);
            double z = LEE_Z * (bend + out);
            plan.limb(LEE_X * bend, y, LEE_Z * bend, x, y, z);
            plan.disc(x, y, z, 3 - 1.2 * part, 0.45);
            plan.disc(x - 0.5, y + 1, z, 1.9 - 0.9 * part, 0.3);
        }
    }

    // ---- Varlamore ----

    /** A tree of the savannah: a thick trunk, and one wide flat crown that all its boughs hold up. */
    static void umbrella(TreePlan plan, RandomSource random) {
        int height = 6 + random.nextInt(4);
        double wide = 4.6 + random.nextDouble() * 0.9;
        double angle = random.nextDouble() * TURN;
        double leanX = Math.cos(angle) * 0.9;
        double leanZ = Math.sin(angle) * 0.9;
        plan.limb(0, 0, 0, leanX, height - 3, leanZ);
        plan.foot(2);
        plan.limb(leanX, height - 3, leanZ, leanX, height + 1, leanZ);
        int boughs = 5;
        for (int i = 0; i < boughs; i++) {
            plan.limb(leanX, height - 3, leanZ, leanX + 3.2 * Math.cos(angle), height, leanZ + 3.2 * Math.sin(angle));
            angle += TURN / boughs;
        }
        plan.ring(leanX, height - 1, leanZ, wide - 1.2, wide + 0.1, 0.4);
        plan.disc(leanX, height, leanZ, wide, 0.25);
        plan.disc(leanX, height + 1, leanZ, wide - 1, 0.2);
        plan.disc(leanX, height + 2, leanZ, wide - 2.6, 0.2);
    }

    /** A cypress: a slim dark flame. */
    static void cypress(TreePlan plan, RandomSource random) {
        int height = 9 + random.nextInt(5);
        plan.post(0, 0, height - 1, 0);
        for (int y = 1; y < height; y++) {
            boolean slim = y == 1 || y > height * 0.72;
            plan.disc(0, y, 0, slim ? 1 : 1.5, slim ? 0 : 0.35);
        }
        plan.crown(0, height, 0);
        plan.crown(0, height + 1, 0);
    }
}
