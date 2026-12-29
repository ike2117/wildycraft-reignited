package io.github.ike2117.wildycraft.client.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.teleport.HomeFigure.Limb;
import io.github.ike2117.wildycraft.client.teleport.HomeFigure.Pose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * Puts a {@link HomeFigure} on the real model of a player and on whatever they wear. In a model y counts down and z back,
 * and the neck is the origin, so the whole model is moved to the neck and turned with the ribs.
 */
public final class HomePose {
    /** How far the game moves a model up before it draws it, in pixels: 1.501 blocks. */
    private static final double RAISED = 24.016;
    private static final float WAIST = 6;
    private static final float ELBOW = 4;
    private static final float KNEE = 6;
    private static final float WIDE = 1;
    private static final float SLIM = 0.5F;
    private static final int BRIGHTEST = 14;

    private final HomeFigure figure = new HomeFigure();
    private final Quaternionf root = new Quaternionf();
    private final Quaterniond unribs = new Quaterniond();
    private final Matrix3f axes = new Matrix3f();
    private final Vector3f angles = new Vector3f();
    private final Vector3d scratch = new Vector3d();
    private final Vector3d place = new Vector3d();
    private final LimbBend head = new LimbBend();
    private final LimbBend body = new LimbBend();
    private final LimbBend rightArm = new LimbBend();
    private final LimbBend leftArm = new LimbBend();
    private final LimbBend rightLeg = new LimbBend();
    private final LimbBend leftLeg = new LimbBend();
    private double x;
    private double y;
    private double z;
    private float scale = 1;
    private float yaw;
    private boolean slim;

    HomeFigure figure() {
        return figure;
    }

    /** Takes the pose at a time in one of the two tracks. {@code glow} and {@code white} go from 0 to 1. */
    void set(boolean here, double time, float anchorYaw, boolean slimArms, boolean leftHanded, double glow, double white) {
        figure.set(here, time, slimArms, leftHanded);
        yaw = anchorYaw * (float) (Math.PI / 180);
        slim = slimArms;
        unribs.set(figure.ribs).conjugate();
        int light = (int) Math.round(BRIGHTEST * Math.min(1, glow));
        head.straight();
        body.bend(WAIST, 1, (float) -figure.get(Pose.SPINE), (float) figure.get(Pose.SPINE + 1));
        bend(rightArm, figure.rightArm, ELBOW, 1);
        bend(leftArm, figure.leftArm, ELBOW, 1);
        double longer = 1 + figure.get(Pose.LEG) / HomeFigure.UPPER_LEG;
        bend(rightLeg, figure.rightLeg, KNEE, longer);
        bend(leftLeg, figure.leftLeg, KNEE, longer);
        head.light(light, (float) white);
        body.light(light, (float) white);
        rightArm.light(light, (float) white);
        leftArm.light(light, (float) white);
        rightLeg.light(light, (float) white);
        leftLeg.light(light, (float) white);
    }

    private static void bend(LimbBend bend, Limb limb, float joint, double longer) {
        double pitch = Math.atan2(-limb.low.dot(limb.front), limb.low.dot(limb.down));
        bend.bend(joint, (float) (limb.stretch() * longer), (float) pitch, 0);
    }

    /** Where the middle of the circle is in the world, and how large its player is. */
    void anchor(double atX, double atY, double atZ, float size) {
        x = atX;
        y = atY;
        z = atZ;
        scale = size;
    }

    /** The light on the player in the given light of the world. */
    public int light(int packed) {
        return head.light(packed);
    }

    /** Replaces the turns that the game gives a whole player. The stack is where the game draws them, with their size, and that is where in the world. */
    public void applyRoot(PoseStack stack, double feetX, double feetY, double feetZ) {
        stack.translate((x - feetX) / scale, (y - feetY) / scale, (z - feetZ) / scale);
        stack.mulPose(root.rotationY((float) (figure.get(Pose.TURN) - yaw)));
        double pixel = HomeFigure.PIXEL;
        stack.translate(figure.neck.x * pixel, figure.neck.y * pixel, figure.neck.z * pixel);
        stack.mulPose(root.set(figure.ribs));
        stack.translate(0, -RAISED * pixel, 0);
        stack.mulPose(root.rotationY((float) Math.PI));
    }

    public void applyModel(HumanoidModel<?> model) {
        rest(model.head, head);
        model.head.xRot = (float) figure.get(Pose.HEAD);
        model.head.yRot = (float) -figure.get(Pose.HEAD + 1);
        rest(model.body, body);
        limb(model.rightArm, rightArm, figure.rightArm, slim ? -SLIM : -WIDE);
        limb(model.leftArm, leftArm, figure.leftArm, slim ? SLIM : WIDE);
        limb(model.rightLeg, rightLeg, figure.rightLeg, 0);
        limb(model.leftLeg, leftLeg, figure.leftLeg, 0);
        //? if <26.1 {
        /*model.hat.copyFrom(model.head);
        *///?}
    }

    private static void rest(ModelPart part, LimbBend bend) {
        part.setPos(0, 0, 0);
        part.setRotation(0, 0, 0);
        BentPart.of(part).wildycraft$setBend(bend);
    }

    /** {@code middle} is how far the middle of the limb is from the point it turns about, along x. */
    private void limb(ModelPart part, LimbBend bend, Limb limb, float middle) {
        axis(0, limb.side, 1);
        axis(1, limb.down, 1);
        axis(2, limb.front, -1);
        axes.getEulerAnglesZYX(angles);
        unribs.transform(place.set(limb.root).sub(figure.neck));
        part.setPos((float) place.x - axes.m00 * middle, (float) -place.y - axes.m01 * middle, (float) -place.z - axes.m02 * middle);
        part.setRotation(angles.x, angles.y, angles.z);
        BentPart.of(part).wildycraft$setBend(bend);
    }

    private void axis(int column, Vector3d way, int sign) {
        unribs.transform(scratch.set(way)).mul(sign);
        axes.setColumn(column, (float) scratch.x, (float) -scratch.y, (float) -scratch.z);
    }
}
