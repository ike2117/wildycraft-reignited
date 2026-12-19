package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelPackYak. */
public final class PackYakMobModel extends WildyMobModel {
    public PackYakMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(3, 52).addBox(-4F, -5F, -3F, 8, 6, 6),
                PartPose.offsetAndRotation(0F, 6F, -8F, 0.4348865F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(41, 87).addBox(-6F, -10F, -9F, 12, 28, 12),
                PartPose.offsetAndRotation(0F, 5F, 2F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(17, 102).addBox(-2F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(-4F, 12F, 16F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(17, 102).addBox(-2F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(4F, 12F, 16F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(17, 102).addBox(-2F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(-4F, 12F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(17, 102).addBox(-2F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(4F, 12F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("horn1", CubeListBuilder.create().texOffs(20, 34).addBox(-4F, -13F, 1.5F, 2, 10, 2),
                PartPose.offsetAndRotation(0F, 5F, -7F, 1.466077F, 0F, 0F));
        root.addOrReplaceChild("horn2", CubeListBuilder.create().texOffs(20, 34).addBox(2F, -13F, 1.5F, 2, 10, 2),
                PartPose.offsetAndRotation(0F, 5F, -7F, 1.466077F, 0F, 0F));
        root.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(4, 69).addBox(-2F, 0F, -2F, 4, 7, 3),
                PartPose.offsetAndRotation(0F, 6F, -8F, -1.13591F, 0F, 0F));
        root.addOrReplaceChild("fur", CubeListBuilder.create().texOffs(33, 41).addBox(-8F, -4F, -9F, 16, 14, 25),
                PartPose.offsetAndRotation(0F, 5F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("pack", CubeListBuilder.create().texOffs(51, 0).addBox(-12F, -3F, 2F, 5, 8, 8),
                PartPose.offsetAndRotation(0F, 5F, 2F, -0.1487144F, 0.1942582F, 0.3346075F));
        root.addOrReplaceChild("white_stripe", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -6F, -8F, 8, 4, 17),
                PartPose.offsetAndRotation(0F, 5F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("pack2", CubeListBuilder.create().texOffs(77, 0).addBox(-11F, -2F, -10F, 5, 8, 8),
                PartPose.offsetAndRotation(0F, 5F, 2F, 0.0743572F, 3.085825F, 0.4461433F));
        root.addOrReplaceChild("rope", CubeListBuilder.create().texOffs(51, 18).addBox(-7F, -5F, 9F, 13, 1, 1),
                PartPose.offsetAndRotation(0F, 5F, 2F, 0F, 0F, 0F));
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
        ModelPart horn1 = part(root(), "horn1");
        ModelPart horn2 = part(root(), "horn2");
        ModelPart snout = part(root(), "snout");
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        horn1.xRot = head.xRot + 1.0311905F;
        horn1.yRot = head.yRot;
        horn2.xRot = head.xRot + 1.0311905F;
        horn2.yRot = head.yRot;
        snout.xRot = head.xRot -1.57079F;
        snout.yRot = head.yRot;
        body.xRot = ((float)Math.PI / 2F);
        leg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg3.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg1.visible = leg2.visible = leg3.visible = leg4.visible = !anim.flagA;
        root().y = anim.flagA ? 8 : 0;
    }
}
