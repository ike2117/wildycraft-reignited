package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;

/** Minecraft 1.6.4's ravines. See {@link ClassicCaves} about the random draws. */
public final class ClassicRavines {
    private static final int MAX_STEPS = ClassicTunnel.RANGE * 16;
    private static final double STRETCH = 3.0;

    private ClassicRavines() {
    }

    /** How many ravines start in a chunk: one in {@code rarity} has one. */
    public static int count(RandomSource random, int rarity) {
        return random.nextInt(rarity) == 0 ? 1 : 0;
    }

    /**
     * Digs what reaches {@code area} of the ravine that starts in the chunk whose lowest corner is given. {@link #count}
     * has to draw from {@code random} first.
     */
    public static boolean carve(CarveArea area, RandomSource random, int startX, int startZ) {
        double x = startX + random.nextInt(16);
        double y = random.nextInt(random.nextInt(40) + 8) + 20;
        double z = startZ + random.nextInt(16);
        float yaw = random.nextFloat() * (float) Math.PI * 2.0F;
        float pitch = (random.nextFloat() - 0.5F) * 2.0F / 8.0F;
        float width = (random.nextFloat() * 2.0F + random.nextFloat()) * 2.0F;
        RandomSource own = new LegacyRandomSource(random.nextLong());
        int length = ClassicTunnel.length(own);
        return walk(own, new ClassicTunnel(area, x, y, z, yaw, pitch, ledges(own)), width, length);
    }

    /** Steps in the walls: how far they stand back at each height, constant over a few blocks. */
    private static float[] ledges(RandomSource random) {
        float[] ledges = new float[ClassicTunnel.HEIGHT];
        float ledge = 1.0F;
        for (int y = 0; y < ledges.length; y++) {
            if (y == 0 || random.nextInt(3) == 0) {
                ledge = 1.0F + random.nextFloat() * random.nextFloat();
            }
            ledges[y] = ledge * ledge;
        }
        return ledges;
    }

    private static boolean walk(RandomSource random, ClassicTunnel walk, float width, int length) {
        boolean carved = false;
        for (int step = 0; step < Math.min(length, MAX_STEPS); step++) {
            double base = ClassicTunnel.radius(step, length, width);
            double radius = base * (random.nextFloat() * 0.25 + 0.75);
            double height = base * STRETCH * (random.nextFloat() * 0.25 + 0.75);
            walk.advance();
            walk.turn(random, 0.7F, 0.05F, 0.8F, 0.5F);
            if (random.nextInt(4) == 0) {
                continue;
            }
            if (!walk.canReach(step, length, width)) {
                return carved;
            }
            if (walk.touchesChunk(radius)) {
                carved |= walk.dig(radius, height);
            }
        }
        return carved;
    }
}
