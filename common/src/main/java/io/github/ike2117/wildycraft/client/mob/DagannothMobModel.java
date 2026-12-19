package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelDagannoth. */
public final class DagannothMobModel extends WildyMobModel {
    public DagannothMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24, 0).addBox(-4F, -8F, -1F, 7, 6, 5),
                PartPose.offsetAndRotation(-0.5F, 2F, -3.5F, 0F, 3.141593F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(14, 17).addBox(-4F, 0F, -2F, 8, 14, 4),
                PartPose.offsetAndRotation(0F, 0F, -4F, -0.5585054F, 3.141593F, 0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(1, 24).addBox(0F, -2F, -2F, 3, 10, 3),
                PartPose.offsetAndRotation(-4F, 2F, -4F, -0.0349066F, -3.141593F, 0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(1, 24).addBox(-1F, -2F, -2F, 3, 10, 3),
                PartPose.offsetAndRotation(6F, 2F, -4F, -0.0349066F, 3.141593F, 0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(24, 37).addBox(-2F, 0F, -2F, 3, 7, 4),
                PartPose.offsetAndRotation(-3F, 12F, 2F, 0.8726646F, 3.141593F, 0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(24, 37).addBox(-2F, 0F, -2F, 3, 7, 4),
                PartPose.offsetAndRotation(3F, 12F, 2F, 0.8726646F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(44, 34).addBox(-0.5F, 13F, -0.5F, 3, 1, 1),
                PartPose.offsetAndRotation(0F, 0F, -4F, -0.0174533F, -1.628836F, -0.7330383F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(25, 51).addBox(-2F, -6F, 0F, 3, 3, 9),
                PartPose.offsetAndRotation(3F, 13F, 2F, -2.181662F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape3", CubeListBuilder.create().texOffs(25, 51).addBox(-2F, -7F, 0F, 3, 3, 9),
                PartPose.offsetAndRotation(-3F, 12F, 2F, -2.181662F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape4", CubeListBuilder.create().texOffs(1, 2).addBox(-2.5F, -6F, 4F, 4, 4, 5),
                PartPose.offsetAndRotation(-0.5F, 2F, -3.5F, 0F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape5", CubeListBuilder.create().texOffs(2, 53).addBox(-3F, 11F, 0F, 5, 1, 5),
                PartPose.offsetAndRotation(3F, 12F, 2F, 0F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape6", CubeListBuilder.create().texOffs(2, 53).addBox(-3F, 11F, 0F, 5, 1, 5),
                PartPose.offsetAndRotation(-3F, 12F, 2F, 0F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape7", CubeListBuilder.create().texOffs(39, 22).addBox(0F, 0F, 0F, 3, 1, 10),
                PartPose.offsetAndRotation(1.5F, 7F, 3.666667F, 1.012291F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape8", CubeListBuilder.create().texOffs(45, 14).addBox(0F, 2F, -6F, 0, 5, 1),
                PartPose.offsetAndRotation(0F, 0F, -4F, 2.164828F, -0.0154911F, 0F));
        root.addOrReplaceChild("Shape9", CubeListBuilder.create().texOffs(52, 10).addBox(0F, 2F, -4F, 0, 8, 1),
                PartPose.offsetAndRotation(0F, 0F, -4F, 2.155327F, 0.0174533F, 0F));
        root.addOrReplaceChild("Shape10", CubeListBuilder.create().texOffs(59, 13).addBox(0F, 2F, 1F, 0, 5, 1),
                PartPose.offsetAndRotation(0F, 0F, -4F, -2.146755F, 3.141593F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart rightarm = part(root(), "rightarm");
        ModelPart leftarm = part(root(), "leftarm");
        ModelPart rightleg = part(root(), "rightleg");
        ModelPart leftleg = part(root(), "leftleg");
        ModelPart Shape2 = part(root(), "Shape2");
        ModelPart Shape3 = part(root(), "Shape3");
        ModelPart Shape4 = part(root(), "Shape4");
        ModelPart Shape5 = part(root(), "Shape5");
        ModelPart Shape6 = part(root(), "Shape6");
        head.yRot = -3.1415926F + anim.netHeadYaw / (180F / (float)Math.PI);
        head.xRot = -anim.headPitch / (180F / (float)Math.PI);
        Shape4.yRot = head.yRot;
        Shape4.xRot = head.xRot;
        rightarm.xRot = 3.1415926F/6;
        leftarm.xRot = 3.1415926F/6;
        rightleg.xRot = 0.8726646F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftleg.xRot = 0.8726646F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightleg.yRot = 3.141593F;
        leftleg.yRot = 3.141593F;
        Shape2.yRot = leftleg.yRot;
        Shape2.xRot = -2.181662F - 0.8726646F+ leftleg.xRot;
        Shape5.yRot = leftleg.yRot;
        Shape5.xRot = -0.8726646F + leftleg.xRot;
        Shape3.yRot = rightleg.yRot;
        Shape3.xRot = -2.181662F - 0.8726646F+ rightleg.xRot;
        Shape6.yRot = rightleg.yRot;
        Shape6.xRot = -0.8726646F + rightleg.xRot;
    }
}
