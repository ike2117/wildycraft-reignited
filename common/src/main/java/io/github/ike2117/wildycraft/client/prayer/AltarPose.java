package io.github.ike2117.wildycraft.client.prayer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.teleport.BentLimb;
import io.github.ike2117.wildycraft.client.teleport.BentPart;
import io.github.ike2117.wildycraft.client.teleport.LimbBend;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * Reusable sample shared by the avatar and its equipment, or sampled separately for a hand. The limbs bend at the knees, elbows
 * and waist, as in the home teleport, and are placed from the floor up, so that knees and feet rest on it.
 */
public final class AltarPose {
    private static final float NECK = 24;
    private static final float WAIST = 6;
    private static final float SHOULDER_X = 5;
    private static final float SHOULDER_Y = 2;
    private static final float HIP_X = 1.9F;
    private static final float UPPER_ARM = 4;
    private static final float LOWER_ARM = 6;
    private static final float HALF_LEG = 6;
    private static final int BRIGHTEST = 13;
    /** The gesture takes over from what the player did before, and hands back to it. */
    private static final float BLEND_IN = 3;
    private static final float BLEND_OUT = 4;

    private final double[] k = new double[AltarMotion.SIZE];
    private final BentLimb limb = new BentLimb();
    private final LimbBend head = new LimbBend();
    private final LimbBend body = new LimbBend();
    private final LimbBend rightArm = new LimbBend();
    private final LimbBend leftArm = new LimbBend();
    private final LimbBend rightLeg = new LimbBend();
    private final LimbBend leftLeg = new LimbBend();
    private final Vector3d target = new Vector3d();
    private final Vector3d pole = new Vector3d();
    private final Matrix3f axes = new Matrix3f();
    private final Vector3f angles = new Vector3f();
    private final Quaternionf rotation = new Quaternionf();
    private boolean offering;
    private float weight;
    private float time;
    private float turn;
    private float glow;

    void clear() {
        weight = 0;
        glow = 0;
        turn = 0;
    }

    /**
     * @param fade   1, or less as the gesture breaks off
     * @param facing how far the body has to turn to face the altar, in degrees
     * @param light  how much light falls on the player, from 0 to 1
     */
    void set(boolean offer, float at, float fade, float facing, float light) {
        offering = offer;
        time = at;
        int end = AltarMotion.ticks(offer);
        weight = fade * AltarMotion.smooth(at / BLEND_IN) * (1 - AltarMotion.smooth((at - end + BLEND_OUT) / BLEND_OUT));
        turn = facing * fade * AltarMotion.smooth(at, 0, 6) * (1 - AltarMotion.smooth(at, end - 8, end));
        glow = light;
        if (weight > 0) {
            AltarMotion.sample(offer, at, k);
        }
    }

    public float weight() {
        return weight;
    }

    public boolean offering() {
        return offering;
    }

    /** The light on a hand in first person, in the given light of the world. */
    public int light(int packed) {
        head.light(Math.round(BRIGHTEST * glow), 0);
        return head.light(packed);
    }

    /** Turns the whole player towards the altar. The stack is at the feet, before the game turns them their own way. */
    public void applyRoot(PoseStack stack) {
        if (weight > 0) {
            stack.mulPose(rotation.rotationY(-turn * Mth.DEG_TO_RAD));
        }
    }

    public void applyModel(HumanoidModel<?> model) {
        if (weight <= 0) {
            return;
        }
        double lean = k[AltarMotion.LEAN];
        double ribs = lean + k[AltarMotion.SPINE];
        double waistY = k[AltarMotion.PELVIS_Y] + WAIST * Math.cos(lean);
        double waistZ = k[AltarMotion.PELVIS_Z] + WAIST * Math.sin(lean);
        double neckY = waistY + WAIST * Math.cos(ribs);
        double neckZ = waistZ + WAIST * Math.sin(ribs);
        head.straight();
        body.bend(WAIST, 1, (float) -k[AltarMotion.SPINE] * weight, 0);
        place(model.head, head, 0, neckY, neckZ, (float) k[AltarMotion.HEAD], 0, 0);
        place(model.body, body, 0, neckY, neckZ, (float) ribs, 0, 0);
        double shoulderY = neckY - SHOULDER_Y * Math.cos(ribs);
        double shoulderZ = neckZ - SHOULDER_Y * Math.sin(ribs);
        arm(model.rightArm, rightArm, -1, shoulderY, shoulderZ);
        arm(model.leftArm, leftArm, 1, shoulderY, shoulderZ);
        leg(model.rightLeg, rightLeg, -1, k[AltarMotion.RIGHT_Y], k[AltarMotion.RIGHT_Z]);
        leg(model.leftLeg, leftLeg, 1, k[AltarMotion.LEFT_Y], k[AltarMotion.LEFT_Z]);
        //? if <26.1 {
        /*// Before 26.1 the hat layer is a sibling of the head that vanilla copied before this ran.
        model.hat.copyFrom(model.head);
        *///?}
    }

    private void arm(ModelPart part, LimbBend bend, int side, double shoulderY, double shoulderZ) {
        limb.root.set(side * SHOULDER_X, shoulderY, shoulderZ);
        target.set(side * k[AltarMotion.HAND_X], k[AltarMotion.HAND_Y], k[AltarMotion.HAND_Z]);
        float circling = offering ? AltarMotion.circling(time) : 0;
        if (circling > 0) {
            double circle = AltarMotion.circle(time, side);
            target.add(0, 1.5 * circling * Math.sin(circle), 1.1 * circling * Math.cos(circle));
        }
        pole.set(side * k[AltarMotion.ELBOW_OUT], -1, -0.5);
        limb.solve(target, pole, UPPER_ARM, LOWER_ARM, 0, -1);
        limb(part, bend, UPPER_ARM);
    }

    private void leg(ModelPart part, LimbBend bend, int side, double footY, double footZ) {
        limb.root.set(side * HIP_X, k[AltarMotion.PELVIS_Y], k[AltarMotion.PELVIS_Z]);
        target.set(side * HIP_X, footY, footZ);
        pole.set(0, 0.25, 1);
        limb.solve(target, pole, HALF_LEG, HALF_LEG, 0, 1);
        limb(part, bend, HALF_LEG);
    }

    private void limb(ModelPart part, LimbBend bend, float joint) {
        double pitch = Math.atan2(-limb.low.dot(limb.front), limb.low.dot(limb.down));
        bend.bend(joint, (float) limb.stretch(), (float) pitch * weight, 0);
        axis(0, limb.side, 1);
        axis(1, limb.down, 1);
        axis(2, limb.front, -1);
        axes.getEulerAnglesZYX(angles);
        place(part, bend, limb.root.x, limb.root.y, limb.root.z, angles.x, angles.y, angles.z);
    }

    /** In a model y counts down and z back. */
    private void axis(int column, Vector3d way, int sign) {
        axes.setColumn(column, (float) way.x * sign, (float) -way.y * sign, (float) -way.z * sign);
    }

    private void place(ModelPart part, LimbBend bend, double x, double y, double z, float pitch, float yaw, float roll) {
        part.x = Mth.lerp(weight, part.x, (float) x);
        part.y = Mth.lerp(weight, part.y, NECK - (float) y);
        part.z = Mth.lerp(weight, part.z, (float) -z);
        part.xRot = Mth.lerp(weight, part.xRot, pitch);
        part.yRot = Mth.lerp(weight, part.yRot, yaw);
        part.zRot = Mth.lerp(weight, part.zRot, roll);
        bend.light(Math.round(BRIGHTEST * glow), 0);
        BentPart.of(part).wildycraft$setBend(bend);
    }

    /** Moves what a hand holds along with its forearm. The stack is at the arm, as the game would hold something there. */
    public void holdItem(PoseStack stack, HumanoidArm arm) {
        if (weight > 0) {
            (arm == HumanoidArm.RIGHT ? rightArm : leftArm).follow(stack);
        }
    }

    // ---- First person ----

    /** What the hands held sinks out of view to make room for the gesture, and comes back after it. */
    public void lowerHand(PoseStack stack) {
        if (weight > 0) {
            int end = AltarMotion.ticks(offering);
            float low = AltarMotion.smooth(time, 0, 4.5) * (1 - AltarMotion.smooth(time, end - 7, end));
            stack.translate(0, -1.1F * low * Math.min(1, weight * 2), 0);
        }
    }

    /** Whether the two arms of the gesture are in view. */
    public boolean handsShow() {
        return weight > 0 && time > 1.5F;
    }

    /** From the camera to where the game draws an arm that hangs from a shoulder. {@code side} is 1 for the right one. */
    public void applyArm(PoseStack stack, int side) {
        int end = AltarMotion.ticks(offering);
        float in = AltarMotion.smooth(time, 1.5, offering ? 5 : 9);
        float out = AltarMotion.smooth(time, end - (offering ? 8 : 11), end - 2);
        float shown = in * (1 - out) * Math.min(1, weight * 2);
        if (offering) {
            float reach = AltarMotion.smooth(time, 5, 10.5);
            float open = AltarMotion.smooth(time, 11, 14);
            float circling = AltarMotion.circling(time);
            double circle = AltarMotion.circle(time, side);
            stack.translate(side * (0.20F + 0.02F * reach + 0.12F * open),
                    -0.42F + 0.02F * reach + 0.05F * open - 0.75F * (1 - shown) + 0.055F * circling * Mth.sin((float) circle),
                    -0.62F - 0.42F * reach + 0.06F * open - 0.05F * circling * Mth.cos((float) circle));
            aim(stack, -side * (0.16F - 0.12F * open), 0.34F - 0.06F * reach + 0.16F * open, -1);
        } else {
            float bow = AltarMotion.smooth(time, 16, 21) * (1 - AltarMotion.smooth(time, 25, 29));
            stack.translate(side * (0.085F + 0.16F * (1 - in)), -0.30F - 0.04F * bow - 0.8F * (1 - shown), -0.80F);
            aim(stack, -side * 0.34F, 1, -0.30F - 0.18F * bow);
        }
        stack.translate(side * 0.375F, -0.595F, 0);
    }

    /** Turns an arm that points up so that its fist points this way. */
    private void aim(PoseStack stack, float x, float y, float z) {
        stack.mulPose(rotation.rotationTo(0, 1, 0, x, y, z));
    }
}
