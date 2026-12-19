package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
//? if <26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.entity.Mob;
*///?}

/**
 * Base of the ported 1.7.10 mob models. Subclasses bake their boxes into a root part, look parts up with
 * {@link #part}, and pose them in {@link #applyPose} from a {@link MobAnimState}; this class adapts that to each
 * Minecraft version's model API. Poses reset to the baked ones before every {@link #applyPose}.
 */
//? if >=26.1 {
public abstract class WildyMobModel extends EntityModel<WildyMobRenderState> {
    protected WildyMobModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(WildyMobRenderState state) {
        super.setupAnim(state);
        applyPose(state.anim);
    }
//?} else {
/*public abstract class WildyMobModel extends EntityModel<Mob> {
    protected final ModelPart root;
    /^* Filled by {@link WildyMobRenderer} before each render; the five setupAnim arguments are added here. ^/
    final MobAnimState anim = new MobAnimState();

    protected WildyMobModel(ModelPart root) {
        this.root = root;
    }

    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(Mob entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        this.anim.limbSwing = limbSwing;
        this.anim.limbSwingAmount = limbSwingAmount;
        this.anim.ageInTicks = ageInTicks;
        this.anim.netHeadYaw = netHeadYaw;
        this.anim.headPitch = headPitch;
        this.root.getAllParts().forEach(ModelPart::resetPose);
        applyPose(this.anim);
    }

    //? if >=1.21 {
    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        this.root.render(poseStack, buffer, light, overlay, color);
    }
    //?} else {
    /^@Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float red,
                               float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, light, overlay, red, green, blue, alpha);
    }
    ^///?}
*///?}

    /** Poses the parts for one frame, as the 1.7.10 model's setRotationAngles and setLivingAnimations did. */
    protected abstract void applyPose(MobAnimState anim);

    /** The direct or nested child of {@code parent} named {@code name}. */
    protected static ModelPart part(ModelPart parent, String name) {
        return parent.getChild(name);
    }

    /** 1.7.10 Techne's setRotation helper. */
    protected static void setRotation(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }
}
