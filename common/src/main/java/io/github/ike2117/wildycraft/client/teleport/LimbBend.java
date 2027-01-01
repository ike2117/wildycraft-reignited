package io.github.ike2117.wildycraft.client.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** How a straight part of a model bends at one joint, in the part's own space in skin pixels, and the light on it. */
public final class LimbBend {
    /** The front and back of a sharp bend would come out thinner than the limb. They are widened up to this much. */
    private static final float WIDEST = 1.28F;
    private static final float PIXELS = 16;
    private static final int BLOCK_LIGHT = 0xFFFF;
    private static final int LIGHT_SHIFT = 4;
    /**
     * What is worn on this limb, each in a part of its own that bends. The game may only draw it later, after the same thing
     * was drawn on somebody else, so nobody shares these. They are as many as there are plates to wear.
     */
    private final Map<ModelPart, ModelPart> worn = new IdentityHashMap<>();
    private final Quaternionf lower = new Quaternionf();
    private final Quaternionf half = new Quaternionf();
    private float joint;
    private float stretch = 1;
    private float widen = 1;
    private int glow;
    private float white;

    ModelPart worn(ModelPart plates) {
        ModelPart bent = worn.get(plates);
        if (bent == null) {
            bent = new ModelPart(List.of(), Map.of("worn", plates));
            worn.put(plates, bent);
        }
        BentPart.of(bent).wildycraft$setBend(this);
        return bent;
    }

    /** For a part without a joint. */
    public void straight() {
        bend(Float.MAX_VALUE, 1, 0, 0);
    }

    /** Everything below {@code y} turns about the joint there: about y first, then about x. */
    public void bend(float y, float longer, float pitch, float yaw) {
        joint = y;
        stretch = longer;
        lower.rotationX(pitch).rotateY(yaw);
        half.identity().slerp(lower, 0.5F);
        widen = Math.min(WIDEST, 1 / Math.max(0.05F, Mth.cos(pitch / 2)));
    }

    /** At least so much light from blocks, of 15, and how far the part is dissolved in white, from 0 to 1. */
    public void light(int least, float whiteness) {
        glow = least << LIGHT_SHIFT;
        white = whiteness;
    }

    public int light(int packed) {
        return packed & ~BLOCK_LIGHT | Math.max(packed & BLOCK_LIGHT, glow);
    }

    public int overlay(int packed) {
        return white <= 0 ? packed : OverlayTexture.pack(OverlayTexture.u(white), OverlayTexture.v(false));
    }

    /** Takes the stack, which is at the limb, along with what is below the joint: what a hand holds. */
    public void follow(PoseStack stack) {
        float y = joint * stretch / PIXELS;
        stack.translate(0, y, 0);
        stack.mulPose(lower);
        stack.translate(0, -y, 0);
    }

    float joint() {
        return joint;
    }

    /** Where a point of the straight part goes. {@code below} says on which side of the joint it counts if it is not right on it. */
    void move(Vector3f point, boolean below, boolean onJoint) {
        if (onJoint) {
            half.transform(point.set(point.x, 0, point.z * widen)).add(0, joint * stretch, 0);
        } else if (below) {
            lower.transform(point.set(point.x, (point.y - joint) * stretch, point.z)).add(0, joint * stretch, 0);
        } else if (point.y > 0) {
            point.y *= stretch;
        }
    }

    void turn(Vector3f normal, boolean below) {
        if (below) {
            lower.transform(normal);
        }
    }
}
