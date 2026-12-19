package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelSpiritWolf. */
public final class SpiritWolfMobModel extends WildyMobModel {
    public SpiritWolfMobModel() {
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
        wolfTail.xRot = anim.customFloat;
        if (anim.flagB)
        {
        wolfTail.yRot = 0.0F;
        }
        else
        {
        wolfTail.yRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        }
        if (anim.flagA)
        {
        wolfMane.x = -1.0F; wolfMane.y = 16.0F; wolfMane.z = -3.0F;
        wolfMane.xRot = ((float)Math.PI * 2F / 5F);
        wolfMane.yRot = 0.0F;
        wolfBody.x = 0.0F; wolfBody.y = 18.0F; wolfBody.z = 0.0F;
        wolfBody.xRot = ((float)Math.PI / 4F);
        wolfTail.x = -1.0F; wolfTail.y = 21.0F; wolfTail.z = 6.0F;
        wolfLeg1.x = -2.5F; wolfLeg1.y = 22.0F; wolfLeg1.z = 2.0F;
        wolfLeg1.xRot = ((float)Math.PI * 3F / 2F);
        wolfLeg2.x = 0.5F; wolfLeg2.y = 22.0F; wolfLeg2.z = 2.0F;
        wolfLeg2.xRot = ((float)Math.PI * 3F / 2F);
        wolfLeg3.xRot = 5.811947F;
        wolfLeg3.x = -2.49F; wolfLeg3.y = 17.0F; wolfLeg3.z = -4.0F;
        wolfLeg4.xRot = 5.811947F;
        wolfLeg4.x = 0.51F; wolfLeg4.y = 17.0F; wolfLeg4.z = -4.0F;
        }
        else
        {
        wolfBody.x = 0.0F; wolfBody.y = 14.0F; wolfBody.z = 2.0F;
        wolfBody.xRot = ((float)Math.PI / 2F);
        wolfMane.x = -1.0F; wolfMane.y = 14.0F; wolfMane.z = -3.0F;
        wolfMane.xRot = wolfBody.xRot;
        wolfTail.x = -1.0F; wolfTail.y = 12.0F; wolfTail.z = 8.0F;
        wolfLeg1.x = -2.5F; wolfLeg1.y = 16.0F; wolfLeg1.z = 7.0F;
        wolfLeg2.x = 0.5F; wolfLeg2.y = 16.0F; wolfLeg2.z = 7.0F;
        wolfLeg3.x = -2.5F; wolfLeg3.y = 16.0F; wolfLeg3.z = -4.0F;
        wolfLeg4.x = 0.5F; wolfLeg4.y = 16.0F; wolfLeg4.z = -4.0F;
        wolfLeg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        wolfLeg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        wolfLeg3.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        wolfLeg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        }
    }
}
