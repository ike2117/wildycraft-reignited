package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorTints;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** The silhouettes of the trees that each belong to one region of Gielinor. Each draws one tree into an empty plan. */
final class RegionShapes {
    private static final double TURN = 2 * Math.PI;
    /** Where the wind of the north blows to. */
    private static final double LEE_X = GielinorTints.LEE_X;
    private static final double LEE_Z = GielinorTints.LEE_Z;

    /** How wide the layers of a magic tree's crown are, from the bottom up. */
    private static final double[] DOME = {0.93, 1, 1, 0.94, 0.83, 0.66, 0.4};
    /** The same for the upper part of an elder's, in blocks. */
    private static final double[] ELDER = {4.2, 4.9, 4.9, 4.3, 3.3, 1.9};
    /** The same for a maple: two rounded tiers. */
    private static final double[] MAPLE = {3.4, 4.3, 4.6, 4.2, 3.3, 3.5, 2.7, 1.5};

    private RegionShapes() {
    }

    // ---- Kandarin ----

    /** A maple: a broad round crown in two ragged tiers, on a short stout trunk. */
    static void maple(TreePlan plan, RandomSource random) {
        int bare = 3 + random.nextInt(2);
        double size = 0.86 + random.nextDouble() * 0.2;
        plan.post(0, 0, bare + 6, 0);
        plan.roots(1, 90);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.limb(0, bare, 0, side.getStepX() * 2, bare + 1, side.getStepZ() * 2);
        }
        double x = random.nextDouble() - 0.5;
        double z = random.nextDouble() - 0.5;
        for (int i = 0; i < MAPLE.length; i++) {
            // The upper tier leans to the other side than the lower.
            double aside = i < 4 ? 1 : -0.8;
            plan.disc(x * aside, bare + i, z * aside, MAPLE[i] * size, 0.25);
        }
        plan.ring(x, bare, z, 3.2 * size, 4.4 * size, 0.6);
    }

    // ---- Tirannwn ----

    /**
     * An elder of Isafdar: a thick trunk without a branch for as high as a house, then boughs that reach out wide and carry one
     * leafy roof. It is high enough to walk under, and its edge hangs down in strands.
     */
    static void elvenElder(TreePlan plan, RandomSource random) {
        int bare = 8 + random.nextInt(3);
        for (int i = 0; i < 4; i++) {
            plan.trunk(i & 1, bare + 8 - i, i >> 1);
        }
        plan.roots(2, 65);
        for (int i = random.nextInt(2); i < 4; i += 2) {
            int along = random.nextInt(2);
            plan.root(i < 2 ? i * 5 - 2 : along, 0, i < 2 ? along : (i - 2) * 5 - 2);
        }
        double angle = random.nextDouble() * TURN;
        for (int i = 0; i < 5; i++) {
            bough(plan, random, angle, bare);
            angle += TURN / 5 + (random.nextDouble() - 0.5) * 0.4;
        }
        for (int i = 0; i < 4; i++) {
            angle += TURN / 4;
            plan.limb(0.5, bare + 4, 0.5, 0.5 + 2.8 * Math.cos(angle), bare + 6, 0.5 + 2.8 * Math.sin(angle));
        }
        for (int layer = 0; layer < ELDER.length; layer++) {
            plan.disc(0.5, bare + 4 + layer, 0.5, ELDER[layer], 0.3);
        }
        plan.vine(Direction.from2DDataValue(random.nextInt(4)), 2 + random.nextInt(3), bare);
    }

    /** One of an elder's lower boughs, with the part of the roof that it carries. */
    private static void bough(TreePlan plan, RandomSource random, double angle, int bare) {
        double out = 3.5 + 0.5 * random.nextDouble();
        double x = 0.5 + out * Math.cos(angle);
        double z = 0.5 + out * Math.sin(angle);
        int y = bare + 2 + random.nextInt(2);
        plan.limb(0.5, bare - 1, 0.5, x, y, z);
        plan.ring(x, y - 2, z, 1.6, 2.4, 0.8);
        plan.ring(x, y - 1, z, 1.2, 2.7, 0.55);
        plan.disc(x, y, z, 2.8, 0.3);
        plan.disc(x, y + 1, z, 2.5, 0.2);
        plan.disc(x, y + 2, z, 1.6, 0.2);
    }

    /** An evergreen of Isafdar: a tall dark spire in uneven skirts whose tips droop, with room to walk below them. */
    static void elvenPine(TreePlan plan, RandomSource random) {
        spire(plan, random, 17 + random.nextInt(8), 4 + random.nextInt(2), 3.4 + random.nextDouble() * 0.8);
    }

    /** One of those at the edge of the forest, with skirts down to the ground, so that nobody looks in or out. */
    static void elvenWall(TreePlan plan, RandomSource random) {
        spire(plan, random, 14 + random.nextInt(7), 1, 3.6 + random.nextDouble() * 0.7);
    }

    private static void spire(TreePlan plan, RandomSource random, int top, int bare, double wide) {
        plan.post(0, 0, top - 1, 0);
        plan.roots(1, 100);
        int y = bare;
        for (int tier = 0; tier < 10 && y < top - 1; tier++) {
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

    /** Dead wood of Isafdar: two or three slim spires that rise from one foot, bend outwards and then stand up like fingers. */
    static void elvenSnag(TreePlan plan, RandomSource random) {
        int fork = 1 + random.nextInt(2);
        double angle = random.nextDouble() * TURN;
        plan.post(0, 0, fork, 0);
        plan.roots(1, 60);
        int spires = 2 + random.nextInt(2);
        for (int i = 0; i < spires; i++) {
            double x = (1.5 + 0.6 * random.nextDouble()) * Math.cos(angle);
            double z = (1.5 + 0.6 * random.nextDouble()) * Math.sin(angle);
            int bend = fork + 4 + random.nextInt(2);
            int top = bend + 5 - 2 * i + random.nextInt(3);
            plan.twig(0, fork, 0, x, bend, z);
            plan.twig(x, bend, z, x, top, z);
            angle += TURN / spires + (random.nextDouble() - 0.5) * 0.6;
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
            plan.sprout(x, stem, z);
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

    /** A log that lies in the mire. */
    static void mireLog(TreePlan plan, RandomSource random) {
        plan.lying(Direction.from2DDataValue(random.nextInt(4)), 1 + random.nextInt(3));
    }

    /** A root that comes out of the mire and goes back in two steps farther on. */
    static void mireRoot(TreePlan plan, RandomSource random) {
        Direction side = Direction.from2DDataValue(random.nextInt(4));
        int x = side.getStepX();
        int z = side.getStepZ();
        plan.post(0, 0, 1, 0);
        plan.wood(x, 1, z, side.getAxis());
        plan.root(x * 2, random.nextInt(2), z * 2);
        plan.wood(x * 2, 1, z * 2, side.getAxis());
    }

    /** A small dead tree: a slim trunk that forks into a few bare twigs, all of which point up. */
    static void deadwood(TreePlan plan, RandomSource random) {
        int height = 2 + random.nextInt(3);
        double angle = random.nextDouble() * TURN;
        double topX = 0.8 * Math.cos(angle);
        double topZ = 0.8 * Math.sin(angle);
        plan.roots(1, 25);
        plan.twig(0, 0, 0, topX, height, topZ);
        int forks = 2 + random.nextInt(2);
        for (int i = 0; i < forks; i++) {
            double part = i == 0 ? 1 : 0.5 + 0.5 * random.nextDouble();
            double out = 1.2 + 0.8 * random.nextDouble();
            double x = topX * part + out * Math.cos(angle);
            double z = topZ * part + out * Math.sin(angle);
            double y = height * part + 1;
            plan.twig(topX * part, height * part, topZ * part, x, y, z);
            plan.twig(x, y, z, x + 0.6 * Math.cos(angle), y + 1 + 2 * random.nextDouble(), z + 0.6 * Math.sin(angle));
            angle += TURN / forks + (random.nextDouble() - 0.5);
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

    /** A palm of an oasis. */
    static void datePalm(TreePlan plan, RandomSource random) {
        palm(plan, random, 6 + random.nextInt(4), 0.8 + 1.4 * random.nextDouble());
    }

    /** A palm that leans far over the beach. */
    static void coastPalm(TreePlan plan, RandomSource random) {
        palm(plan, random, 7 + random.nextInt(3), 2.4 + 0.6 * random.nextDouble());
    }

    /** A slim trunk that bends more the higher it is, and a star of fronds, no two crowns of which are alike. */
    private static void palm(TreePlan plan, RandomSource random, int height, double lean) {
        leaningPalm(plan, random, height, lean, random.nextDouble() * TURN);
    }

    /** The same towards an angle. */
    static void leaningPalm(TreePlan plan, RandomSource random, int height, double lean, double angle) {
        double x = lean * Math.cos(angle);
        double z = lean * Math.sin(angle);
        plan.limb(0, 0, 0, x * 0.2, height * 0.4, z * 0.2);
        plan.limb(x * 0.2, height * 0.4, z * 0.2, x * 0.6, height * 0.75, z * 0.6);
        plan.limb(x * 0.6, height * 0.75, z * 0.6, x, height, z);
        int middleX = Mth.floor(x + 0.5);
        int middleZ = Mth.floor(z + 0.5);
        plan.crown(middleX, height + 1, middleZ);
        // All of one crown turn the same way, or it would look torn.
        int turn = random.nextInt(3) - 1;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            frond(plan, middleX, height, middleZ, side, random.nextInt(5) == 0 ? 0 : turn, random.nextBoolean());
            if (random.nextInt(4) > 0) {
                shortFrond(plan, middleX, height, middleZ, side);
            }
        }
    }

    /**
     * One long narrow frond: out, to one side by a block if it turns, and then down. Each block follows the one before, so
     * that the tip is no farther from the wood than leaves can live.
     */
    private static void frond(TreePlan plan, int x, int y, int z, Direction side, int turn, boolean hangs) {
        Direction aside = side.getClockWise();
        int dx = side.getStepX();
        int dz = side.getStepZ();
        int endX = x + aside.getStepX() * turn;
        int endZ = z + aside.getStepZ() * turn;
        plan.crown(x + dx, y, z + dz);
        plan.crown(x + dx * 2, y, z + dz * 2);
        plan.crown(endX + dx * 2, y, endZ + dz * 2);
        plan.crown(endX + dx * 3, y, endZ + dz * 3);
        plan.crown(endX + dx * 3, y - 1, endZ + dz * 3);
        plan.crown(endX + dx * 4, y - 1, endZ + dz * 4);
        if (hangs && turn == 0) {
            plan.crown(endX + dx * 4, y - 2, endZ + dz * 4);
        }
    }

    /** A short one between two others, straight away from the trunk. */
    private static void shortFrond(TreePlan plan, int x, int y, int z, Direction side) {
        Direction next = side.getClockWise();
        int dx = side.getStepX() + next.getStepX();
        int dz = side.getStepZ() + next.getStepZ();
        plan.crown(x + dx, y, z + dz);
        plan.crown(x + dx + side.getStepX(), y, z + dz + side.getStepZ());
        plan.crown(x + dx + side.getStepX(), y - 1, z + dz + side.getStepZ());
        plan.crown(x + dx * 2, y - 1, z + dz * 2);
    }

    /** A young palm: a short trunk whose fronds arch out from its top and hang down at their tips, with short ones between them. */
    static void palmShrub(TreePlan plan, RandomSource random) {
        int top = 3 + random.nextInt(2);
        plan.post(0, 0, top - 1, 0);
        plan.crown(0, top, 0);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int dx = side.getStepX();
            int dz = side.getStepZ();
            plan.crown(dx, top, dz);
            plan.crown(dx * 2, top, dz * 2);
            plan.crown(dx * 2, top - 1, dz * 2);
            plan.crown(dx * 3, top - 1, dz * 3);
            if (random.nextInt(4) > 0) {
                plan.crown(dx * 3, top - 2, dz * 3);
            }
            if (random.nextInt(5) > 0) {
                Direction next = side.getClockWise();
                plan.crown(dx + next.getStepX(), top, dz + next.getStepZ());
                plan.crown(dx + next.getStepX(), top - 1, dz + next.getStepZ());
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

    /**
     * A pine of the ice lands: a slim cone in steps, each two blocks high and one narrower than the one below. So there is a
     * ledge all around it on which snow lies, with a fringe of needles between one and the next.
     */
    static void arcticPine(TreePlan plan, RandomSource random) {
        int tiers = 3 + random.nextInt(3);
        int bare = 1 + random.nextInt(2);
        double wide = 0.55 + 0.4 * random.nextDouble();
        int top = bare + 2 * tiers;
        plan.post(0, 0, top - 1, 0);
        plan.roots(1, 30);
        for (int tier = 0; tier < tiers; tier++) {
            double radius = wide + 0.95 * (tiers - tier - 1) * (tiers > 4 ? 0.85 : 1);
            int y = bare + 2 * tier;
            plan.disc(0, y, 0, radius + 0.35, 0.2);
            plan.disc(0, y + 1, 0, Math.max(1, radius - 0.6), 0);
        }
        plan.crown(0, top, 0);
        plan.crown(0, top + 1, 0);
    }

    /** A pine that the wind has bent: it leans a little, and its pads of needles are on the side away from the wind. */
    static void windPine(TreePlan plan, RandomSource random) {
        int height = 5 + random.nextInt(3);
        double lean = 0.8 + 0.7 * random.nextDouble();
        plan.twig(0, 0, 0, LEE_X * lean * 0.3, height * 0.5, LEE_Z * lean * 0.3);
        plan.twig(LEE_X * lean * 0.3, height * 0.5, LEE_Z * lean * 0.3, LEE_X * lean, height, LEE_Z * lean);
        plan.roots(1, 50);
        int pads = 4;
        for (int i = 0; i < pads; i++) {
            double part = 0.4 + 0.6 * i / (pads - 1);
            double out = part * part * lean + 1.1 - 0.3 * part;
            int y = Mth.floor(height * part + 0.5);
            plan.disc(LEE_X * out, y, LEE_Z * out, 3.1 - 1.2 * part, 0.3);
            plan.disc(LEE_X * (out - 0.4), y + 1, LEE_Z * (out - 0.4), 2 - 0.9 * part, 0.2);
        }
    }

    /** What the cold has left of a pine: a bare pole that leans with the wind, and broken boughs, all on the side away from it. */
    static void frostSnag(TreePlan plan, RandomSource random) {
        int height = 6 + random.nextInt(5);
        double lean = 0.6 + 0.9 * random.nextDouble();
        plan.roots(1, 60);
        plan.twig(0, 0, 0, LEE_X * lean * 0.35, height * 0.55, LEE_Z * lean * 0.35);
        plan.twig(LEE_X * lean * 0.35, height * 0.55, LEE_Z * lean * 0.35, LEE_X * lean, height, LEE_Z * lean);
        int boughs = 2 + random.nextInt(3);
        for (int i = 0; i < boughs; i++) {
            double part = 0.45 + 0.4 * i / boughs;
            double aside = (i % 2 == 0 ? 1 : -1) * (0.35 + 0.4 * random.nextDouble());
            double out = 1.5 + 1.1 * random.nextDouble();
            double x = LEE_X * lean * part;
            double z = LEE_Z * lean * part;
            plan.twig(x, height * part, z, x + out * (LEE_X - aside * LEE_Z), height * part + 0.8, z + out * (LEE_Z + aside * LEE_X));
        }
    }

    // ---- Varlamore ----

    /** A tree of the savannah: a tall trunk, and one wide flat crown that all its boughs hold up. */
    static void umbrella(TreePlan plan, RandomSource random) {
        int height = 8 + random.nextInt(4);
        double wide = 4.4 + random.nextDouble();
        double angle = random.nextDouble() * TURN;
        double leanX = Math.cos(angle) * 0.9;
        double leanZ = Math.sin(angle) * 0.9;
        plan.twig(0, 0, 0, leanX, height - 2, leanZ);
        plan.foot(1);
        plan.twig(leanX, height - 2, leanZ, leanX, height, leanZ);
        int boughs = 5;
        for (int i = 0; i < boughs; i++) {
            plan.twig(leanX, height - 2, leanZ, leanX + 3.2 * Math.cos(angle), height, leanZ + 3.2 * Math.sin(angle));
            angle += TURN / boughs;
        }
        plan.disc(leanX, height, leanZ, wide, 0.35);
        plan.disc(leanX, height + 1, leanZ, wide - 1.3, 0.25);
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
