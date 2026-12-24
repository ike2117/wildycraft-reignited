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
    // torso turn, supporting grip and counterbalance, and the same motion as first person shows it.
    private record Key(int tick, float x, float y, float z, float yaw, float tilt, float edge,
            float turn, float grip, float release, View view) {
    }

    // Camera space: the wrist in blocks, then how far the pole points to the off-hand side of straight ahead, its
    // inclination from vertical and the turn of the blade about it. Last, how far the forearm has swung upright.
    private record View(float x, float y, float z, float yaw, float tilt, float face, float arm) {
    }

    private static final Key IDLE = new Key(0, -6, 9, -5, .23F, .09F, 0, 0, 0, 0,
            new View(.575F, -.29F, -.27F, 0, .1362F, -.98F, 0));
    private static final Key CARRY = new Key(0, -7, 10, -3, .09F, 1.34F, -.16F, 0, 0, 0,
            new View(.46F, -.34F, -.27F, .332F, .5331F, -1.3191F, .0946F));
    private static final Key[] KEYS = {
            IDLE,
            new Key(2, -2, 6, -8, -.4F, .48F, 0, .14F, .85F, 0,
                    new View(.40F, -.31F, -.40F, -.3F, .45F, -.8F, 0)),
            new Key(3, -2, 5, -8, .48F, .36F, -.4F, .36F, 1, 0,
                    new View(.36F, -.33F, -.42F, -.65F, .72F, -.45F, 0)),
            new Key(5, -11, 3, 0, 1.95F, 1.22F, -2.07F, .99F, 1, 0,
                    new View(.33F, -.36F, -.44F, -1.15F, 1.08F, .3F, 0)),
            new Key(6, -11, 3, 0, 1.98F, 1.27F, -2.04F, 1.04F, 1, 0,
                    new View(.33F, -.36F, -.44F, -1.2F, 1.12F, .32F, 0)),
            new Key(8, -3, 6, -9, .23F, 1.49F, -1.57F, .02F, 1, 0,
                    new View(.17F, -.39F, -.36F, -.25F, 1.2F, -.08F, 0)),
            new Key(10, 5, 7, -8, -1.18F, 1.7F, -1.46F, -.92F, .65F, .26F,
                    new View(-.10F, -.37F, -.42F, .85F, 1.17F, -.12F, .8F)),
            new Key(13, 7, 8, -6, -1.59F, 1.79F, -1.37F, -1.16F, 0, 1,
                    new View(-.18F, -.33F, -.55F, 1.15F, 1.05F, -.1F, 1)),
            new Key(16, 6, 8, -7, -1.43F, 1.63F, -1.19F, -.94F, .13F, .75F,
                    new View(-.17F, -.33F, -.55F, 1.05F, 1, -.15F, 1)),
            new Key(20, 1, 6, -9, -.86F, .94F, -.55F, -.36F, 1, 0,
                    new View(-.05F, -.31F, -.49F, .6F, .65F, -.45F, .7F)),
            new Key(23, -3, 5, -8, .09F, .22F, -.2F, -.06F, 1, 0,
                    new View(.3F, -.28F, -.49F, .1F, .25F, -.85F, 0)),
            new Key(25, -5, 7, -7, .29F, .08F, 0, .05F, .3F, 0,
                    new View(.48F, -.34F, -.34F, 0, .14F, -.98F, 0)),
            new Key(DURATION, IDLE.x, IDLE.y, IDLE.z, IDLE.yaw, IDLE.tilt, 0, 0, 0, 0, IDLE.view)
    };
    private final Quaternionf rotation = new Quaternionf();
    private int side;
    private float x, y, z, yaw, tilt, edge, turn, grip, release, stride, brace;
    private float viewX, viewY, viewZ, viewYaw, viewTilt, viewFace, viewArm;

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
        float carry = stride * (1 - smooth(time / 2) + smooth((time - 24) / 4));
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
                    blendCarry(carry);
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
        viewZ = Mth.lerp(f, viewZ, other.viewZ);
        viewYaw = Mth.lerp(f, viewYaw, other.viewYaw);
        viewTilt = Mth.lerp(f, viewTilt, other.viewTilt);
        viewFace = Mth.lerp(f, viewFace, other.viewFace);
        viewArm = Mth.lerp(f, viewArm, other.viewArm);
        brace = Mth.lerp(f, brace, other.brace);
    }

    private void blendCarry(float carry) {
        x = Mth.lerp(carry, x, CARRY.x);
        y = Mth.lerp(carry, y, CARRY.y);
        z = Mth.lerp(carry, z, CARRY.z);
        tilt = Mth.lerp(carry, tilt, CARRY.tilt);
        yaw = Mth.lerp(carry, yaw, CARRY.yaw);
        edge = Mth.lerp(carry, edge, CARRY.edge);
        viewX = Mth.lerp(carry, viewX, CARRY.view.x);
        viewY = Mth.lerp(carry, viewY, CARRY.view.y);
        viewZ = Mth.lerp(carry, viewZ, CARRY.view.z);
        viewYaw = Mth.lerp(carry, viewYaw, CARRY.view.yaw);
        viewTilt = Mth.lerp(carry, viewTilt, CARRY.view.tilt);
        viewFace = Mth.lerp(carry, viewFace, CARRY.view.face);
        viewArm = Mth.lerp(carry, viewArm, CARRY.view.arm);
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
        viewX = Mth.lerp(f, a.view.x, b.view.x);
        viewY = Mth.lerp(f, a.view.y, b.view.y);
        viewZ = Mth.lerp(f, a.view.z, b.view.z);
        viewYaw = Mth.lerp(f, a.view.yaw, b.view.yaw);
        viewTilt = Mth.lerp(f, a.view.tilt, b.view.tilt);
        viewFace = Mth.lerp(f, a.view.face, b.view.face);
        viewArm = Mth.lerp(f, a.view.arm, b.view.arm);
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

    /** Swings the pole round level like the body does in third person, reaching over the target with the blade ahead. */
    public void applyFirstPerson(PoseStack stack) {
        if (side == 0) {
            return;
        }
        stack.translate(side * (viewX - .56F), viewY + .52F, viewZ);
        stack.mulPose(rotation.rotationY(side * viewYaw).rotateX(-viewTilt).rotateY(side * viewFace));
    }

    public boolean reaching() {
        return side != 0 && grip > .001F;
    }

    /** The tip of the unscaled vanilla arm is at local Y=10 pixels. Keep it on the haft and aim
     * each shoulder down and out of frame. Slide the support grip up from below the screen. */
    public void arm(PoseStack stack, boolean support) {
        float offset = support ? .32F : .045F + .09F * viewArm;
        float level = offset * Mth.sin(viewTilt);
        float dx = viewX + level * Mth.sin(viewYaw);
        float dy = viewY - offset * Mth.cos(viewTilt);
        float dz = viewZ + level * Mth.cos(viewYaw);
        if (support) {
            // Let go as the lower haft moves toward the dominant elbow. Rejoin as it returns upright.
            dy -= .85F * (1 - grip * (1 - smooth(viewArm * 3)));
        }
        int sign = support ? -side : side;
        stack.translate(side * (dx - .56F), dy + .52F, dz + .045F);
        float spread = support ? .98F : .66F - .60F * viewArm;
        stack.mulPose(rotation.rotationTo(0, 1, 0, -sign * spread, .76F, -.68F));
        stack.translate(sign * .375F, -.595F, 0);
    }
}
