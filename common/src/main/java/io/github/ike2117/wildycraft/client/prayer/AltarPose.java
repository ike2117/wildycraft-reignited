package io.github.ike2117.wildycraft.client.prayer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** Reusable sample shared by the avatar and its equipment, or sampled separately for a hand. */
public final class AltarPose {
    static final int OFFER_TICKS = 28;
    static final int RESTORE_TICKS = 36;
    private boolean offering;
    private float anticipation;
    private float action;

    static float smooth(float t) {
        float u = Mth.clamp(t, 0.0F, 1.0F);
        return u * u * (3 - 2 * u);
    }

    void set(boolean offer, float time, float fade) {
        offering = offer;
        float weight = fade * (1 - smooth(offer ? (time - 20) / (OFFER_TICKS - 20) : (time - 26) / (RESTORE_TICKS - 26)));
        float extend = smooth((time - (offer ? 4 : 6)) / 6);
        anticipation = smooth(time / (offer ? 4 : 6)) * (1 - extend) * weight;
        action = extend * weight;
    }

    public float weight() {
        return anticipation + action;
    }

    public boolean offering() {
        return offering;
    }

    /** How far the restore gesture moves the head, body and arms forward (model units); 0 when there is no gesture. */
    public float forwardShift() {
        return weight() <= 0 || offering ? 0 : 2.5F * bow();
    }

    private float bow() {
        return offering ? action : action + anticipation * 0.45F;
    }

    public void applyModel(HumanoidModel<?> model) {
        if (weight() <= 0) {
            return;
        }
        float bow = bow();
        float drop = action * (offering ? 0.75F : 6.5F);
        float forward = forwardShift();
        model.head.z -= forward;
        model.body.z -= forward;
        model.rightArm.z -= forward;
        model.leftArm.z -= forward;
        model.head.y += drop;
        model.body.y += drop;
        model.head.xRot += ((offering ? 0.30F : 0.68F) - model.head.xRot) * bow;
        model.body.xRot += ((offering ? 0.18F : 0.28F) - model.body.xRot) * bow;
        arm(model.rightArm, 1, drop);
        arm(model.leftArm, -1, drop);
        if (offering) {
            model.rightLeg.xRot += (-0.10F - model.rightLeg.xRot) * action;
            model.leftLeg.xRot += (0.10F - model.leftLeg.xRot) * action;
        } else {
            // Keep the far lower corner of each 12 x 4 leg on the floor at model y=24.
            float angle = 1.35F * action;
            float hip = 24 - 12 * (float) Math.cos(angle) - 2 * (float) Math.sin(angle);
            tuck(model.rightLeg, angle, hip);
            tuck(model.leftLeg, angle, hip);
        }
        //? if <26.1 {
        /*// Before 26.1 the hat layer is a sibling of the head that vanilla copied before this ran.
        model.hat.copyFrom(model.head);
        *///?}
    }

    private void tuck(ModelPart leg, float angle, float hip) {
        leg.xRot = leg.xRot * (1 - action) + angle;
        leg.y += hip - 12;
        leg.z -= action;
    }

    private void arm(ModelPart arm, int side, float drop) {
        arm.y += drop;
        float pull = offering ? anticipation : 0;
        arm.xRot += (-0.75F - arm.xRot) * pull + ((offering ? -1.60F : -1.21F) - arm.xRot) * action;
        arm.yRot += (-0.35F * side - arm.yRot) * pull + ((offering ? -0.24F : -0.42F) * side - arm.yRot) * action;
        arm.zRot += ((offering ? 0.04F : 0.08F) * side - arm.zRot) * action;
    }

    public void applyHand(PoseStack stack, Quaternionf rotation, int side) {
        if (weight() <= 0) {
            return;
        }
        float w = offering ? action : action + anticipation * 0.35F;
        stack.translate((offering ? -0.09F : -0.16F) * side * w, 0.10F * w,
                offering ? 0.06F * anticipation - 0.28F * w : -0.12F * w);
        stack.mulPose(rotation.rotationX((offering ? -0.15F : -0.22F) * w)
                .rotateZ((offering ? 0.06F : 0.15F) * side * w));
    }
}
