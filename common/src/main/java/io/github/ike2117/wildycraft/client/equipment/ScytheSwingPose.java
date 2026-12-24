package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;

/** The pole pivots at the dominant wrist, independently of the forearm. Angles here are in radians. */
public final class ScytheSwingPose {
    static final int DURATION = 28;
    // Model coordinates in pixels, then shaft heading, inclination from vertical, edge roll,
    // torso turn, supporting grip, counterbalance and the first-person wrist and roll.
    private record Key(int tick, float x, float y, float z, float yaw, float tilt, float edge,
            float turn, float grip, float release, float viewX, float viewY, float viewRoll) {
    }

    private static final Key IDLE = new Key(0, -6, 9, -5, .23F, .09F, 0, 0, 0, 0, .575F, -.29F, 0);
    private static final Key CARRY = new Key(0, -7, 10, -3, .09F, 1.34F, -.16F, 0, 0, 0, .46F, -.34F, .19F);
    private static final Key[] KEYS = {
            IDLE,
            new Key(2, -2, 6, -8, -.4F, .48F, 0, .14F, .85F, 0, .35F, -.29F, -.1F),
            new Key(3, -2, 5, -8, .48F, .36F, -.4F, .36F, 1, 0, .25F, -.26F, -.35F),
            new Key(5, -11, 3, 0, 1.95F, 1.22F, -2.07F, .99F, 1, 0, .22F, -.215F, -1.19F),
            new Key(6, -11, 3, 0, 1.98F, 1.27F, -2.04F, 1.04F, 1, 0, .24F, -.215F, -1.21F),
            new Key(8, -3, 6, -9, .23F, 1.49F, -1.57F, .02F, 1, 0, .14F, -.29F, -.32F),
            new Key(10, 5, 7, -8, -1.18F, 1.7F, -1.46F, -.92F, .65F, .26F, -.16F, -.33F, .70F),
            new Key(13, 7, 8, -6, -1.59F, 1.79F, -1.37F, -1.16F, 0, 1, -.19F, -.30F, .81F),
            new Key(16, 6, 8, -7, -1.43F, 1.63F, -1.19F, -.94F, .13F, .75F, -.18F, -.31F, .78F),
            new Key(20, 1, 6, -9, -.86F, .94F, -.55F, -.36F, 1, 0, -.1F, -.30F, .64F),
            new Key(23, -3, 5, -8, .09F, .22F, -.2F, -.06F, 1, 0, .3F, -.27F, .03F),
            new Key(25, -5, 7, -7, .29F, .08F, 0, .05F, .3F, 0, .48F, -.34F, -.09F),
            new Key(DURATION, -6, 9, -5, .23F, .09F, 0, 0, 0, 0, .575F, -.29F, 0)
    };
    private final Quaternionf rotation = new Quaternionf();
    private int side;
    private float x, y, z, yaw, tilt, edge, turn, grip, release, viewX, viewY, viewRoll, stride, brace, carry;

    public void clear() {
        side = 0;
    }

    private static float smooth(float t) {
        float u = Mth.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    void set(float time, boolean right, float speed) {
        side = right ? 1 : -1;
        stride = smooth(speed * 2.6F);
        brace = smooth(time / 5) * smooth((DURATION - time) / 9);
        carry = stride * (1 - smooth(time / 2) + smooth((time - 24) / 4));
        if (time <= 0) {
            between(IDLE, CARRY, stride);
            return;
        }
        for (int i = 1; i < KEYS.length; i++) {
            Key a = KEYS[i - 1];
            Key b = KEYS[i];
            if (time <= b.tick) {
                float f = (time - a.tick) / (b.tick - a.tick);
                // Keep angular momentum through the center of the cut.
                between(a, b, a.tick == 6 || a.tick == 8 ? f : smooth(f));
                if (carry > 0) {
                    blendCarry();
                }
                return;
            }
        }
        between(IDLE, CARRY, stride);
    }

    /** Moves this pose towards another one of the same player, eased. */
    void blend(ScytheSwingPose other, float weight) {
        float f = smooth(weight);
        x = Mth.lerp(f, x, other.x);
        y = Mth.lerp(f, y, other.y);
        z = Mth.lerp(f, z, other.z);
        yaw = Mth.lerp(f, yaw, other.yaw);
        tilt = Mth.lerp(f, tilt, other.tilt);
        edge = Mth.lerp(f, edge, other.edge);
        turn = Mth.lerp(f, turn, other.turn);
        grip = Mth.lerp(f, grip, other.grip);
        release = Mth.lerp(f, release, other.release);
        viewX = Mth.lerp(f, viewX, other.viewX);
        viewY = Mth.lerp(f, viewY, other.viewY);
        viewRoll = Mth.lerp(f, viewRoll, other.viewRoll);
        brace = Mth.lerp(f, brace, other.brace);
        carry = Mth.lerp(f, carry, other.carry);
    }

    private void blendCarry() {
        x = Mth.lerp(carry, x, CARRY.x);
        y = Mth.lerp(carry, y, CARRY.y);
        z = Mth.lerp(carry, z, CARRY.z);
        tilt = Mth.lerp(carry, tilt, CARRY.tilt);
        yaw = Mth.lerp(carry, yaw, CARRY.yaw);
        edge = Mth.lerp(carry, edge, CARRY.edge);
        viewX = Mth.lerp(carry, viewX, CARRY.viewX);
        viewY = Mth.lerp(carry, viewY, CARRY.viewY);
        viewRoll = Mth.lerp(carry, viewRoll, CARRY.viewRoll);
    }

    private void between(Key a, Key b, float f) {
        x = Mth.lerp(f, a.x, b.x);
        y = Mth.lerp(f, a.y, b.y);
        z = Mth.lerp(f, a.z, b.z);
        yaw = Mth.lerp(f, a.yaw, b.yaw);
        tilt = Mth.lerp(f, a.tilt, b.tilt);
        edge = Mth.lerp(f, a.edge, b.edge);
        turn = Mth.lerp(f, a.turn, b.turn);
        grip = Mth.lerp(f, a.grip, b.grip);
        release = Mth.lerp(f, a.release, b.release);
        viewX = Mth.lerp(f, a.viewX, b.viewX);
        viewY = Mth.lerp(f, a.viewY, b.viewY);
        viewRoll = Mth.lerp(f, a.viewRoll, b.viewRoll);
    }

    public void applyModel(HumanoidModel<?> model) {
        if (side == 0) {
            return;
        }
        float twist = side * turn;
        model.body.yRot = twist;
        model.body.xRot += .12F * stride + .24F * brace;
        ModelPart main = side > 0 ? model.rightArm : model.leftArm;
        main.x = -side * 5 * Mth.cos(twist);
        main.z = side * 5 * Mth.sin(twist);
        aim(main, side * x, y, z, 1);
        ModelPart other = side > 0 ? model.leftArm : model.rightArm;
        other.x = -main.x;
        other.z = -main.z;
        other.xRot = Mth.lerp(release, other.xRot, .96F);
        float below = 5.6F * Mth.sin(tilt);
        aim(other, side * (x + below * Mth.sin(yaw)), y + 5.6F * Mth.cos(tilt), z + below * Mth.cos(yaw), grip);
        model.leftLeg.xRot -= side * (.08F * (1 - stride) + .27F * brace);
        model.rightLeg.xRot += side * (.08F * (1 - stride) + .27F * brace);
        model.leftLeg.zRot -= .16F * brace;
        model.rightLeg.zRot += .16F * brace;
    }

    private static void aim(ModelPart arm, float tx, float ty, float tz, float weight) {
        float dx = tx - arm.x;
        float dy = ty - arm.y;
        float dz = tz - arm.z;
        arm.yRot = Mth.lerp(weight, arm.yRot, (float) Math.atan2(-dx, -dz));
        arm.xRot = Mth.lerp(weight, arm.xRot, (float) Math.atan2(-Math.sqrt(dx * dx + dz * dz), dy));
        arm.zRot *= 1 - weight;
    }

    public void wrist(PoseStack stack, HumanoidArm hand, ModelPart arm) {
        if (side == 0 || (hand == HumanoidArm.RIGHT) != (side > 0)) {
            return;
        }
        stack.translate(-side / 16F, .5F, 0);
        // Undo the arm's Euler rotation, then cancel ItemInHandLayer's fixed tool transform about the palm.
        rotation.rotationZYX(arm.zRot, arm.yRot, arm.xRot).conjugate();
        rotation.rotateY(side * yaw).rotateX(tilt).rotateY(side * edge - Mth.HALF_PI).rotateX(Mth.PI);
        stack.mulPose(rotation.rotateY(-Mth.PI).rotateX(Mth.HALF_PI));
        stack.translate(side / 16F, -.625F, .125F);
    }

    // As the pole points directly ahead, tip the camera-space model into the horizontal cutting plane.
    private float drive() {
        return brace * smooth((tilt - 1) * 2) * smooth(1 - Math.abs(viewRoll) / 1.28F);
    }

    private float pitch() {
        return -.12F - .18F * tilt - .14F * carry - .24F * drive() + .50F * smooth(viewRoll) * brace;
    }

    // Give the follow-through and wide sprite room on narrow displays, moving both wrists with the pole.
    private float depth() {
        return -.27F - .22F * grip - .29F * smooth(viewRoll) * brace;
    }

    public void applyFirstPerson(PoseStack stack) {
        if (side == 0) {
            return;
        }
        stack.translate(side * (viewX - .56F), viewY + .52F, depth());
        // Open the blade toward the camera during follow-through so the vial clears the shaft.
        float face = -.98F - .26F * edge + .26F * drive() + .63F * smooth(viewRoll) * brace;
        stack.mulPose(rotation.rotationZ(side * viewRoll).rotateX(pitch()).rotateY(side * face));
    }

    public boolean reaching() {
        return side != 0 && grip > .001F;
    }

    /** The tip of the unscaled vanilla arm is at local Y=10 pixels. Keep it on the haft and aim
     * each shoulder down and out of frame. Slide the support grip up from below the screen. */
    public void arm(PoseStack stack, boolean support) {
        float follow = smooth(viewRoll);
        float offset = support ? .32F : .045F + .09F * follow;
        float dx = viewX + offset * Mth.sin(viewRoll) * Mth.cos(pitch());
        float dy = viewY - offset * Mth.cos(viewRoll) * Mth.cos(pitch());
        float dz = depth() - offset * Mth.sin(pitch());
        if (support) {
            // Let go as the lower haft moves toward the dominant elbow. Rejoin as it returns upright.
            dy -= .85F * (1 - grip * (1 - smooth(viewRoll * 3)));
        }
        int sign = support ? -side : side;
        stack.translate(side * (dx - .56F), dy + .52F, dz + .045F);
        float spread = support ? .98F : .66F - .60F * follow;
        stack.mulPose(rotation.rotationTo(0, 1, 0, -sign * spread, .76F, -.68F));
        stack.translate(sign * .375F, -.595F, 0);
    }
}
