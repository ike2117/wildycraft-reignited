package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelChinchompa. */
public final class ChinchompaMobModel extends WildyMobModel {
    public ChinchompaMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(0, 0).addBox(-2F, -1.5F, 0F, 4, 3, 5),
                PartPose.offsetAndRotation(0F, 21.5F, -2F, 0F, 0F, 0F));
        root.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(18, 0).addBox(-1.5F, -1.5F, -3F, 3, 3, 3),
                PartPose.offsetAndRotation(0F, 21F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg1", CubeListBuilder.create().texOffs(0, 8).addBox(0F, 0F, -0.5F, 1, 2, 1),
                PartPose.offsetAndRotation(1F, 22F, 2.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Ear1", CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, -2.5F, -1F, 1, 1, 1),
                PartPose.offsetAndRotation(0F, 21F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("Ear2", CubeListBuilder.create().texOffs(40, 0).addBox(0.5F, -2.5F, -1F, 1, 1, 1),
                PartPose.offsetAndRotation(0F, 21F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg2", CubeListBuilder.create().texOffs(0, 8).addBox(-1F, 0F, -0.5F, 1, 2, 1),
                PartPose.offsetAndRotation(-1F, 22F, 2.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg3", CubeListBuilder.create().texOffs(0, 8).addBox(0F, 0F, -0.5F, 1, 2, 1),
                PartPose.offsetAndRotation(1F, 22F, -1.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg4", CubeListBuilder.create().texOffs(0, 8).addBox(-1F, 0F, -0.5F, 1, 2, 1),
                PartPose.offsetAndRotation(-1F, 22F, -1.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Tail", CubeListBuilder.create().texOffs(30, 0).addBox(-1F, -1F, 0F, 2, 2, 1),
                PartPose.offsetAndRotation(0F, 21F, 3F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart Head = part(root(), "Head");
        ModelPart Leg1 = part(root(), "Leg1");
        ModelPart Ear1 = part(root(), "Ear1");
        ModelPart Ear2 = part(root(), "Ear2");
        ModelPart Leg2 = part(root(), "Leg2");
        ModelPart Leg3 = part(root(), "Leg3");
        ModelPart Leg4 = part(root(), "Leg4");
        Head.xRot = anim.headPitch / (180F / (float)Math.PI);
        Head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        Ear1.xRot = Head.xRot;
        Ear1.yRot = Head.yRot;
        Ear2.xRot = Head.xRot;
        Ear2.yRot = Head.yRot;
        Leg1.xRot = (float) Math.cos(anim.limbSwing * 1.6662F) * 1.4F * anim.limbSwingAmount;
        Leg2.xRot = (float) Math.cos(anim.limbSwing * 1.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        Leg3.xRot = (float) Math.cos(anim.limbSwing * 1.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        Leg4.xRot = (float) Math.cos(anim.limbSwing * 1.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
