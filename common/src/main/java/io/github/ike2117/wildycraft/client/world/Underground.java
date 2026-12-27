package io.github.ike2117.wildycraft.client.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * How far the camera is underground, for {@link DistantFog}: in the dark of a cave or a cellar, or deep in a ravine. It never jumps while
 * the camera moves on, so that nothing pops at the mouth of a cave. This allocates nothing. Only for the render thread.
 */
final class Underground {
    /** With so much light from the sky, out of 15, a place is all dark, and with so much it is still outside. */
    private static final float DARK = 1;
    private static final float LIGHT = 8;
    /** So far below the ground the dark counts in full. A house stands on top of it. */
    private static final float COVER = 4;
    /** Between so many blocks below its rims a ravine begins to count, and counts in full. */
    private static final float RAVINE = 12;
    private static final float DEEP = 20;
    /** How far to each side a rim is looked for. A valley is wider, and a cliff has a rim on one side only. */
    private static final int RIM = 16;
    private static final int[] SIDES_X = {RIM, 0, 11, 11};
    private static final int[] SIDES_Z = {0, RIM, 11, -11};
    private static final int CORNERS = 8;

    private final BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();

    /** From 0 above the ground to 1 in a cave. */
    float at(Level level, FogMap map, Vec3 eye) {
        float ravine = step((rims(map, eye) - (float) eye.y - RAVINE) / (DEEP - RAVINE));
        float cover = step((map.ground(eye.x, eye.z) - (float) eye.y) / COVER);
        if (ravine >= 1 || cover <= 0) {
            return ravine;
        }
        return Math.max(ravine, cover * step((LIGHT - light(level, eye)) / (LIGHT - DARK)));
    }

    /** How high the ground is on both sides of a place, along the line across it where that is the highest. */
    private static float rims(FogMap map, Vec3 eye) {
        float highest = 0;
        for (int i = 0; i < SIDES_X.length; i++) {
            float one = map.ground(eye.x + SIDES_X[i], eye.z + SIDES_Z[i]);
            float other = map.ground(eye.x - SIDES_X[i], eye.z - SIDES_Z[i]);
            highest = Math.max(highest, Math.min(one, other));
        }
        return highest;
    }

    /** The light from the sky between the middles of the eight blocks around a place. Those in the walls have none, and do not count. */
    private float light(Level level, Vec3 eye) {
        int west = Mth.floor(eye.x - 0.5);
        int down = Mth.floor(eye.y - 0.5);
        int north = Mth.floor(eye.z - 0.5);
        float sum = 0;
        float weights = 0;
        for (int i = 0; i < CORNERS; i++) {
            spot.set(west + (i & 1), down + (i >> 1 & 1), north + (i >> 2));
            BlockState state = level.getBlockState(spot);
            if (state.canOcclude()) {
                continue;
            }
            double weight = (1 - Math.abs(eye.x - 0.5 - spot.getX())) * (1 - Math.abs(eye.y - 0.5 - spot.getY()))
                    * (1 - Math.abs(eye.z - 0.5 - spot.getZ()));
            sum += (float) weight * level.getBrightness(LightLayer.SKY, spot);
            weights += (float) weight;
        }
        return weights > 0 ? sum / weights : 0;
    }

    private static float step(float part) {
        float in = Mth.clamp(part, 0, 1);
        return in * in * (3 - 2 * in);
    }
}
