package io.github.ike2117.wildycraft.world.carver;

/**
 * Minecraft 1.6.4's sine table. {@code Mth} looked angles up the same way until 26.1 changed the index arithmetic, which
 * is enough to send a tunnel elsewhere. With a table of its own, caves are the same on every version.
 */
final class LegacyTrig {
    private static final int SIZE = 65536;
    private static final float INDEX_PER_RADIAN = 10430.378F;
    private static final float QUARTER_TURN = 16384.0F;
    private static final float[] SINES = sines();

    private LegacyTrig() {
    }

    private static float[] sines() {
        float[] sines = new float[SIZE];
        for (int i = 0; i < SIZE; i++) {
            sines[i] = (float) Math.sin(i * Math.PI * 2.0 / SIZE);
        }
        return sines;
    }

    static float sin(float radians) {
        return SINES[(int) (radians * INDEX_PER_RADIAN) & SIZE - 1];
    }

    static float cos(float radians) {
        return SINES[(int) (radians * INDEX_PER_RADIAN + QUARTER_TURN) & SIZE - 1];
    }
}
