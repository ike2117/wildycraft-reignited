package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelWarTortoise. */
public final class WarTortoiseMobModel extends WildyMobModel {
    public WarTortoiseMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(16, 30).addBox(-12F, -13F, -14F, 24, 5, 30),
                PartPose.offsetAndRotation(0F, 18F, 3F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(29, 0).addBox(-10F, -17F, -15F, 16, 4, 22),
                PartPose.offsetAndRotation(2F, 18F, 8F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(111, 85).addBox(-0.5F, -0.5F, 0F, 2, 2, 6),
                PartPose.offsetAndRotation(-0.5F, 11F, 21F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(2, 76).addBox(-3F, -4F, -6.5F, 8, 8, 9),
                PartPose.offsetAndRotation(-1F, 11F, -14.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(38, 69).addBox(-13F, -13F, -4F, 28, 34, 8),
                PartPose.offsetAndRotation(-1F, 14F, 0F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(60, 114).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(-11F, 18F, 18F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(60, 114).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(11F, 18F, 18F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(60, 114).addBox(-2F, 0F, -3F, 4, 6, 4),
                PartPose.offsetAndRotation(-11F, 18F, -9F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(60, 114).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(11F, 18F, -9F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart body = part(root(), "body");
        ModelPart leg1 = part(root(), "leg1");
        ModelPart leg2 = part(root(), "leg2");
        ModelPart leg3 = part(root(), "leg3");
        ModelPart leg4 = part(root(), "leg4");
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        body.xRot = ((float)Math.PI / 2F);
        leg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg3.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg1.visible = leg2.visible = leg3.visible = leg4.visible = !anim.flagA;
        root().y = anim.flagA ? 4 : 0;
    }
}
