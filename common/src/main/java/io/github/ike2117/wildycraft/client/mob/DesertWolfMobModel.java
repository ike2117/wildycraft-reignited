package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelDesertWolf. */
public final class DesertWolfMobModel extends WildyMobModel {
    public DesertWolfMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("wolfHeadMain", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -2.0F, 6, 6, 4).texOffs(16, 14).addBox(-3.0F, -5.0F, 0.0F, 2, 2, 1).texOffs(16, 14).addBox(1.0F, -5.0F, 0.0F, 2, 2, 1).texOffs(0, 10).addBox(-1.5F, 0.0F, -5.0F, 3, 3, 4),
                PartPose.offsetAndRotation(-1.0F, 13.5F, -7.0F, 0, 0, 0));
        root.addOrReplaceChild("wolfBody", CubeListBuilder.create().texOffs(18, 14).addBox(-4.0F, -2.0F, -3.0F, 6, 9, 6),
                PartPose.offsetAndRotation(0.0F, 14.0F, 2.0F, 0, 0, 0));
        root.addOrReplaceChild("wolfMane", CubeListBuilder.create().texOffs(21, 0).addBox(-4.0F, -3.0F, -3.0F, 8, 6, 7),
                PartPose.offsetAndRotation(-1.0F, 14.0F, -3.0F, 0, 0, 0));
        root.addOrReplaceChild("wolfLeg1", CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2),
                PartPose.offsetAndRotation(-2.5F, 16.0F, 7.0F, 0, 0, 0));
        root.addOrReplaceChild("wolfLeg2", CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2),
                PartPose.offsetAndRotation(0.5F, 16.0F, 7.0F, 0, 0, 0));
        root.addOrReplaceChild("wolfLeg3", CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2),
                PartPose.offsetAndRotation(-2.5F, 16.0F, -4.0F, 0, 0, 0));
        root.addOrReplaceChild("wolfLeg4", CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2),
                PartPose.offsetAndRotation(0.5F, 16.0F, -4.0F, 0, 0, 0));
        root.addOrReplaceChild("wolfTail", CubeListBuilder.create().texOffs(9, 18).addBox(-1.0F, 0.0F, -1.0F, 2, 8, 2),
                PartPose.offsetAndRotation(-1.0F, 12.0F, 8.0F, 0, 0, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart wolfHeadMain = part(root(), "wolfHeadMain");
        ModelPart wolfBody = part(root(), "wolfBody");
        ModelPart wolfMane = part(root(), "wolfMane");
        ModelPart wolfLeg1 = part(root(), "wolfLeg1");
        ModelPart wolfLeg2 = part(root(), "wolfLeg2");
        ModelPart wolfLeg3 = part(root(), "wolfLeg3");
        ModelPart wolfLeg4 = part(root(), "wolfLeg4");
        ModelPart wolfTail = part(root(), "wolfTail");
        wolfHeadMain.xRot = anim.headPitch / (180F / (float)Math.PI);
        wolfHeadMain.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        wolfTail.xRot = 0.628F;
        wolfBody.xRot = wolfMane.xRot = 1.5708F;
        wolfTail.yRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        wolfLeg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        wolfLeg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        wolfLeg3.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        wolfLeg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
