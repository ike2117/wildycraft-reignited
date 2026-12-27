package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The part 1.6.4's caves and ravines have in common: a point that wanders through the rock and hollows out an ellipsoid
 * at each step. One instance is one walk, used by one thread.
 *
 * <p>The numbers here and in {@link ClassicCaves} and {@link ClassicRavines} decide where every cave is. The test
 * {@code gielinor.classic_carvers} compares the result with that of the 1.6.4 game, block for block.
 */
final class ClassicTunnel {
    /** How many chunks away a tunnel may start. */
    static final int RANGE = 8;
    private static final int REACH = RANGE * 16 - 16;
    /** 1.6.4 generated terrain 128 blocks high, and left the top alone. */
    static final int HEIGHT = 128;
    private static final int TOP = 120;
    /** Below this, a tunnel holds lava. The block written is one above the one tested, so lava reaches Y=10. */
    private static final int LAVA_TOP = 10;
    /** Tunnels have a flat floor: nothing is dug below this part of the ellipsoid. */
    private static final double FLOOR = -0.7;

    private static final BlockState AIR = Blocks.CAVE_AIR.defaultBlockState();
    private static final BlockState LAVA = Blocks.LAVA.defaultBlockState();

    private final CarveArea area;
    private final double middleX;
    private final double middleZ;
    /** For ravines, how far the wall stands back at each height. Null for caves. */
    private final float[] ledges;

    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private float yawTurn;
    private float pitchTurn;

    private int minX;
    private int maxX;
    private int minY;
    private int maxY;
    private int minZ;
    private int maxZ;

    ClassicTunnel(CarveArea area, double x, double y, double z, float yaw, float pitch, float[] ledges) {
        this.area = area;
        this.middleX = area.minBlockX() + 8;
        this.middleZ = area.minBlockZ() + 8;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.ledges = ledges;
    }

    /** A new walk from here, turned aside. */
    ClassicTunnel branch(float side) {
        return new ClassicTunnel(area, x, y, z, yaw + side, pitch / 3.0F, null);
    }

    /** How many steps a new walk takes. */
    static int length(RandomSource random) {
        return REACH - random.nextInt(REACH / 4);
    }

    /** The radius at a step: narrow at both ends of a walk. */
    static double radius(int step, int length, float width) {
        return 1.5 + LegacyTrig.sin(step * (float) Math.PI / length) * width;
    }

    void advance() {
        float level = LegacyTrig.cos(pitch);
        float climb = LegacyTrig.sin(pitch);
        x += LegacyTrig.cos(yaw) * level;
        y += climb;
        z += LegacyTrig.sin(yaw) * level;
    }

    /** Bends the walk. {@code level} pulls it back to horizontal, and the other two dampen the turning. */
    void turn(RandomSource random, float level, float gain, float pitchDamping, float yawDamping) {
        pitch *= level;
        pitch += pitchTurn * gain;
        yaw += yawTurn * gain;
        pitchTurn *= pitchDamping;
        yawTurn *= yawDamping;
        pitchTurn += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
        yawTurn += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
    }

    /** Whether the rest of the walk could still come to this chunk. */
    boolean canReach(int step, int length, float width) {
        double dx = x - middleX;
        double dz = z - middleZ;
        double left = length - step;
        double margin = width + 2.0F + 16.0F;
        return dx * dx + dz * dz - left * left <= margin * margin;
    }

    boolean touchesChunk(double radius) {
        double margin = 16.0 + radius * 2.0;
        return x >= middleX - margin && z >= middleZ - margin && x <= middleX + margin && z <= middleZ + margin;
    }

    /** Hollows out the ellipsoid around the current position, or returns false because there is water at its edge. */
    boolean dig(double radius, double height) {
        minX = Math.max(Mth.floor(x - radius) - area.minBlockX() - 1, 0);
        maxX = Math.min(Mth.floor(x + radius) - area.minBlockX() + 1, 16);
        minY = Math.max(Mth.floor(y - height) - 1, 1);
        maxY = Math.min(Mth.floor(y + height) + 1, TOP);
        minZ = Math.max(Mth.floor(z - radius) - area.minBlockZ() - 1, 0);
        maxZ = Math.min(Mth.floor(z + radius) - area.minBlockZ() + 1, 16);
        if (touchesWater()) {
            return false;
        }
        for (int column = minX; column < maxX; column++) {
            double nx = (column + area.minBlockX() + 0.5 - x) / radius;
            for (int row = minZ; row < maxZ; row++) {
                double nz = (row + area.minBlockZ() + 0.5 - z) / radius;
                double across = nx * nx + nz * nz;
                if (across < 1.0) {
                    digColumn(column, row, across, height);
                }
            }
        }
        return true;
    }

    /** Looks at the sides, the top and the bottom of the box around the ellipsoid, not inside it. */
    private boolean touchesWater() {
        for (int column = minX; column < maxX; column++) {
            for (int row = minZ; row < maxZ; row++) {
                boolean side = column == minX || column == maxX - 1 || row == minZ || row == maxZ - 1;
                if (waterInColumn(column, row, side)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean waterInColumn(int column, int row, boolean side) {
        int bottom = Math.max(minY - 1, 0);
        for (int level = Math.min(maxY + 1, HEIGHT - 1); level >= bottom; level--) {
            if (area.get(column, level, row).is(Blocks.WATER)) {
                return true;
            }
            if (!side && level >= minY) {
                level = minY;
            }
        }
        return false;
    }

    private void digColumn(int column, int row, double across, double height) {
        BlockState turf = null;
        for (int level = maxY - 1; level >= minY; level--) {
            double ny = (level + 0.5 - y) / height;
            if (!inside(across, ny, level)) {
                continue;
            }
            BlockState state = area.get(column, level + 1, row);
            if (isTurf(state)) {
                turf = state;
            }
            if (!area.carvable(column, level + 1, row, state)
                    || !area.dig(column, level + 1, row, level < LAVA_TOP ? LAVA : AIR)) {
                continue;
            }
            if (turf != null && level >= LAVA_TOP && area.get(column, level, row).is(Blocks.DIRT)) {
                area.cover(column, level, row, turf);
            }
        }
    }

    private boolean inside(double across, double ny, int level) {
        if (ledges != null) {
            return across * ledges[level] + ny * ny / 6.0 < 1.0;
        }
        return ny > FLOOR && across + ny * ny < 1.0;
    }

    /** The blocks that grow back on dirt where a tunnel has taken the ground away. 1.6.4 knew only grass. */
    private static boolean isTurf(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MOSS_BLOCK);
    }
}
