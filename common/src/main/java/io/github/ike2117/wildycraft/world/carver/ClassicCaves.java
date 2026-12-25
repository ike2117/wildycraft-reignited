package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;

/**
 * Minecraft 1.6.4's caves: few systems, but large ones, of rooms and tunnels that cross and branch. 1.7 cut their
 * number, and 1.18 replaced most of them.
 *
 * <p>The order of the random draws matters as much as the numbers. {@code random} has to be seeded for the source chunk
 * and behave like {@link java.util.Random}.
 */
public final class ClassicCaves {
    private static final int MAX_CAVES = 40;
    private static final int MAX_STEPS = ClassicTunnel.RANGE * 16;
    private static final float FULL_TURN = (float) Math.PI * 2.0F;
    private static final float QUARTER_TURN = (float) Math.PI / 2.0F;

    private ClassicCaves() {
    }

    /** How many caves start in a chunk. Most have none: one in {@code rarity} gets a chance. */
    public static int count(RandomSource random, int rarity) {
        int count = random.nextInt(random.nextInt(random.nextInt(MAX_CAVES) + 1) + 1);
        return random.nextInt(rarity) == 0 ? count : 0;
    }

    /** Digs what reaches {@code area} of the caves that start in the chunk whose lowest corner is given. */
    public static boolean carve(CarveArea area, RandomSource random, int startX, int startZ, int rarity) {
        int count = count(random, rarity);
        boolean carved = false;
        for (int i = 0; i < count; i++) {
            double x = startX + random.nextInt(16);
            double y = random.nextInt(random.nextInt(120) + 8);
            double z = startZ + random.nextInt(16);
            int tunnels = 1;
            if (random.nextInt(4) == 0) {
                long seed = random.nextLong();
                carved |= room(area, seed, x, y, z, 1.0F + random.nextFloat() * 6.0F);
                tunnels += random.nextInt(4);
            }
            for (int tunnel = 0; tunnel < tunnels; tunnel++) {
                float yaw = random.nextFloat() * FULL_TURN;
                float pitch = (random.nextFloat() - 0.5F) * 2.0F / 8.0F;
                float width = random.nextFloat() * 2.0F + random.nextFloat();
                if (random.nextInt(10) == 0) {
                    width *= random.nextFloat() * random.nextFloat() * 3.0F + 1.0F;
                }
                carved |= tunnel(random.nextLong(), new ClassicTunnel(area, x, y, z, yaw, pitch, null), width);
            }
        }
        return carved;
    }

    /** A flat, round hall: the middle step of a walk, taken once. */
    private static boolean room(CarveArea area, long seed, double x, double y, double z, float width) {
        RandomSource random = new LegacyRandomSource(seed);
        ClassicTunnel walk = new ClassicTunnel(area, x, y, z, 0.0F, 0.0F, null);
        int length = ClassicTunnel.length(random);
        random.nextInt(length / 2);
        float level = random.nextInt(6) == 0 ? 0.92F : 0.7F;
        for (int step = length / 2; step < Math.min(length, MAX_STEPS); step++) {
            double radius = ClassicTunnel.radius(step, length, width);
            walk.advance();
            walk.turn(random, level, 0.1F, 0.9F, 0.75F);
            if (!walk.canReach(step, length, width)) {
                return false;
            }
            // Water stops a room from being dug here, but not from being tried a step further on.
            if (walk.touchesChunk(radius) && walk.dig(radius, radius * 0.5)) {
                return true;
            }
        }
        return false;
    }

    private static boolean tunnel(long seed, ClassicTunnel walk, float width) {
        RandomSource random = new LegacyRandomSource(seed);
        int length = ClassicTunnel.length(random);
        int fork = random.nextInt(length / 2) + length / 4;
        int end = width > 1.0F ? fork : length;
        Walk result = walk(random, walk, width, 0, length, end);
        if (!result.reached) {
            return result.carved;
        }
        // The two branches are too narrow to fork again.
        boolean carved = result.carved;
        for (float side : new float[]{-QUARTER_TURN, QUARTER_TURN}) {
            long branchSeed = random.nextLong();
            float branchWidth = random.nextFloat() * 0.5F + 0.5F;
            carved |= branch(branchSeed, walk.branch(side), branchWidth, fork, length);
        }
        return carved;
    }

    private static boolean branch(long seed, ClassicTunnel walk, float width, int from, int length) {
        RandomSource random = new LegacyRandomSource(seed);
        random.nextInt(length / 2);
        return walk(random, walk, width, from, length, length).carved;
    }

    private record Walk(boolean carved, boolean reached) {
    }

    /**
     * Walks to the step {@code fork} and moves on to it without digging there. {@code reached} is false if the walk ended
     * earlier or has no fork, which is when {@code fork} is its length.
     */
    private static Walk walk(RandomSource random, ClassicTunnel walk, float width, int from, int length, int fork) {
        float level = random.nextInt(6) == 0 ? 0.92F : 0.7F;
        boolean carved = false;
        for (int step = from; step < Math.min(length, MAX_STEPS); step++) {
            double radius = ClassicTunnel.radius(step, length, width);
            walk.advance();
            walk.turn(random, level, 0.1F, 0.9F, 0.75F);
            if (step == fork) {
                return new Walk(carved, true);
            }
            if (random.nextInt(4) == 0) {
                continue;
            }
            if (!walk.canReach(step, length, width)) {
                return new Walk(carved, false);
            }
            if (walk.touchesChunk(radius)) {
                carved |= walk.dig(radius, radius);
            }
        }
        return new Walk(carved, false);
    }
}
