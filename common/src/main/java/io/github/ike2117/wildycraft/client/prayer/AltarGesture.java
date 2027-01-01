package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.prayer.net.PrayerAltarAnimationPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3d;
//? if >=26.1 {
import org.jspecify.annotations.Nullable;
//?} else {
/*import org.jetbrains.annotations.Nullable;
*///?}

/** One player's gesture at an altar, reused for the next one. */
final class AltarGesture {
    private static final double MOST_MOVED = 0.15;
    /** Breaking off, the player stands up at once and the light goes out a little later. */
    private static final int RISE_TICKS = 3;
    private static final int DIM_TICKS = 7;

    private final Vector3d altar = new Vector3d();
    private final Vector3d start = new Vector3d();
    private @Nullable Player player;
    private ItemStack offered = ItemStack.EMPTY;
    private AltarStyle style = AltarStyle.A;
    private long order;
    private int age;
    private int cancelled;
    private boolean offering;
    private boolean saved;

    void start(Player actor, PrayerAltarAnimationPayload payload, long serial) {
        player = actor;
        order = serial;
        age = 0;
        cancelled = -1;
        offering = payload.offering();
        saved = payload.saved();
        offered = offering ? payload.offered() : ItemStack.EMPTY;
        style = AltarStyle.chosen(offering);
        start.set(actor.getX(), actor.getY(), actor.getZ());
        BlockPos at = payload.altar();
        altar.set(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
    }

    void clear() {
        player = null;
        offered = ItemStack.EMPTY;
    }

    @Nullable Player player() {
        return player;
    }

    boolean isActive() {
        return player != null;
    }

    long order() {
        return order;
    }

    AltarStyle style() {
        return style;
    }

    boolean offering() {
        return offering;
    }

    ItemStack offered() {
        return offered;
    }

    Vector3d altar() {
        return altar;
    }

    /** One tick; false once it is over. */
    boolean advance(Player actor) {
        if (cancelled < 0 && age < AltarMotion.ticks(offering) && isInterrupted(actor)) {
            cancelled = age + 1;
        }
        age++;
        return cancelled >= 0 ? age < cancelled + DIM_TICKS : age < AltarScene.ticks(offering);
    }

    private boolean isInterrupted(Player actor) {
        double dx = actor.getX() - start.x;
        double dz = actor.getZ() - start.z;
        return dx * dx + dz * dz > MOST_MOVED * MOST_MOVED || !actor.onGround() || actor.swinging
                || actor.isUsingItem() || actor.isSwimming() || actor.isPassenger() || actor.getPose() != Pose.STANDING;
    }

    private float fade(float time, int over) {
        return cancelled < 0 ? 1 : 1 - AltarMotion.smooth(time - cancelled, 0, over);
    }

    void sample(Entity actor, float partial, AltarPose pose) {
        float time = Math.max(0, age + partial);
        float at = cancelled < 0 ? time : Math.min(time, cancelled);
        float facing = 0;
        if (actor instanceof LivingEntity body) {
            float towards = (float) Math.toDegrees(Math.atan2(start.x - altar.x, altar.z - start.z));
            facing = Mth.wrapDegrees(towards - Mth.rotLerp(partial, body.yBodyRotO, body.yBodyRot));
        }
        pose.set(offering, at, fade(time, RISE_TICKS), facing, AltarScene.light(offering, time) * fade(time, DIM_TICKS));
    }

    void stage(float partial, AltarScene scene) {
        float time = Math.max(0, age + partial);
        scene.set(offering, saved, time, fade(time, DIM_TICKS), start.x - altar.x, start.y - altar.y, start.z - altar.z);
    }
}
