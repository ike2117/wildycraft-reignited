package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelGargoyle. */
public final class GargoyleMobModel extends WildyMobModel {
    public GargoyleMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition leftJoint = root.addOrReplaceChild("leftJoint", CubeListBuilder.create(), PartPose.offset(2F, 2F, 5F));
        leftJoint.addOrReplaceChild("leftwing", CubeListBuilder.create().texOffs(20, 100).addBox(0F, -0.5F, -3.5F, 8, 0, 8),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0F, 0F, -0.8901179F));
        leftJoint.addOrReplaceChild("leftwing2", CubeListBuilder.create().texOffs(60, 100).addBox(0.3F, 0F, -6.5F, 18, 0, 16),
                PartPose.offsetAndRotation(4.5F, -6.3F, 0.0F, 0F, 0F, -0.8901179F));
        PartDefinition rightJoint = root.addOrReplaceChild("rightJoint", CubeListBuilder.create(), PartPose.offset(-2F, 2F, 5F));
        rightJoint.addOrReplaceChild("rightwing", CubeListBuilder.create().texOffs(20, 100).addBox(0.1F, 0.3F, -3.5F, 8, 0, 8),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0F, 0F, -2.251475F));
        rightJoint.addOrReplaceChild("rightwing2", CubeListBuilder.create().texOffs(60, 100).addBox(0.3F, 0F, -6.5F, 18, 0, 16),
                PartPose.offsetAndRotation(-4.5F, -6.3F, 0.0F, 0F, 0F, -2.251475F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(84, 7).addBox(-3F, -6F, -5F, 6, 6, 7),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.4712389F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(85, 29).addBox(-4F, 0F, -2F, 8, 12, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.8551081F, 0F, 0F));
        root.addOrReplaceChild("rightuparm", CubeListBuilder.create().texOffs(119, 34).addBox(-3F, -1.5F, -1F, 3, 7, 3),
                PartPose.offsetAndRotation(-4.0F, 2.0F, 1.0F, 0F, 0F, 0.3490659F));
        root.addOrReplaceChild("leftuparm", CubeListBuilder.create().texOffs(119, 34).addBox(0F, -1.5F, -1F, 3, 7, 3),
                PartPose.offsetAndRotation(4.0F, 2.0F, 1.0F, 0F, 0F, -0.3490659F));
        root.addOrReplaceChild("rightthigh", CubeListBuilder.create().texOffs(87, 49).addBox(-1.5F, 0F, -1.5F, 3, 8, 3),
                PartPose.offsetAndRotation(-2.5F, 6.4F, 8.8F, -0.0523599F, 0F, 0F));
        root.addOrReplaceChild("leftthigh", CubeListBuilder.create().texOffs(87, 49).addBox(-1.5F, 0F, -1.5F, 3, 8, 3),
                PartPose.offsetAndRotation(2.5F, 6.4F, 8.8F, -0.0523599F, 0F, 0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(119, 50).addBox(-4.7F, 4F, -1F, 3, 8, 3),
                PartPose.offsetAndRotation(-4.0F, 2.0F, 1.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(119, 50).addBox(1.7F, 4F, -1F, 3, 8, 3),
                PartPose.offsetAndRotation(4.0F, 2.0F, 1.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(87, 65).addBox(-1.5F, 5F, 1.3F, 3, 3, 3),
                PartPose.offsetAndRotation(2.5F, 6.4F, 8.8F, -0.0349066F, 0F, 0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(87, 65).addBox(-1.5F, 5F, 1.3F, 3, 3, 3),
                PartPose.offsetAndRotation(-2.5F, 6.4F, 8.8F, -0.0349066F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(57, 37).addBox(-1.5F, -1.5F, 0F, 3, 3, 5),
                PartPose.offsetAndRotation(0.0F, 6.3F, 8.0F, -0.296706F, 0F, 0F));
        root.addOrReplaceChild("tailtip", CubeListBuilder.create().texOffs(33, 32).addBox(-1F, -1F, 0F, 2, 2, 10),
                PartPose.offsetAndRotation(0.0F, 7.8F, 12.7F, -0.296706F, 0F, 0F));
        root.addOrReplaceChild("leftankle", CubeListBuilder.create().texOffs(88, 77).addBox(-1.5F, 5F, 3F, 3, 7, 2),
                PartPose.offsetAndRotation(2.5F, 6.4F, 8.8F, -0.0349066F, 0F, 0F));
        root.addOrReplaceChild("leftfoot", CubeListBuilder.create().texOffs(89, 88).addBox(-1.5F, 3.6F, 10.6F, 3, 6, 2),
                PartPose.offsetAndRotation(2.5F, 6.4F, 8.8F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("rightankle", CubeListBuilder.create().texOffs(88, 77).addBox(-1.5F, 5F, 3F, 3, 7, 2),
                PartPose.offsetAndRotation(-2.5F, 6.4F, 8.8F, -0.0349066F, 0F, 0F));
        root.addOrReplaceChild("rightfoot", CubeListBuilder.create().texOffs(89, 88).addBox(-1.5F, 3.6F, 10.6F, 3, 6, 2),
                PartPose.offsetAndRotation(-2.5F, 6.4F, 8.8F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("righttalon1", CubeListBuilder.create().texOffs(103, 92).addBox(-1.5F, 9.6F, 10.6F, 1, 1, 2),
                PartPose.offsetAndRotation(-2.5F, 6.4F, 8.8F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("righttalon2", CubeListBuilder.create().texOffs(103, 92).addBox(0.5F, 9.6F, 10.6F, 1, 1, 2),
                PartPose.offsetAndRotation(-2.5F, 6.4F, 8.8F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("lefttalon1", CubeListBuilder.create().texOffs(103, 92).addBox(-1.5F, 9.6F, 10.6F, 1, 1, 2),
                PartPose.offsetAndRotation(2.5F, 6.4F, 8.8F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("lefttalon2", CubeListBuilder.create().texOffs(103, 92).addBox(0.5F, 9.6F, 10.6F, 1, 1, 2),
                PartPose.offsetAndRotation(2.5F, 6.4F, 8.8F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("rightear", CubeListBuilder.create().texOffs(71, 16).addBox(-3F, -6F, 2F, 1, 2, 2),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.4712389F, 0F, 0F));
        root.addOrReplaceChild("leftear", CubeListBuilder.create().texOffs(71, 16).addBox(2F, -6F, 2F, 1, 2, 2),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.4712389F, 0F, 0F));
        root.addOrReplaceChild("righthorn", CubeListBuilder.create().texOffs(55, 15).addBox(-2F, -9F, -2F, 1, 4, 1),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.296706F, 0F, 0F));
        root.addOrReplaceChild("lefthorn", CubeListBuilder.create().texOffs(55, 15).addBox(1F, -9F, -2F, 1, 4, 1),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.296706F, 0F, 0F));
        root.addOrReplaceChild("righthorn2", CubeListBuilder.create().texOffs(52, 8).addBox(-2F, -9F, 2.3F, 1, 1, 3),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.7679449F, 0F, 0F));
        root.addOrReplaceChild("lefthorn2", CubeListBuilder.create().texOffs(52, 8).addBox(1F, -9F, 2.3F, 1, 1, 3),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.7679449F, 0F, 0F));
        root.addOrReplaceChild("righthorn3", CubeListBuilder.create().texOffs(54, 0).addBox(-2F, -5.8F, 7.6F, 1, 2, 1),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 1.22173F, 0F, 0F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(54, 0).addBox(1F, -5.8F, 7.6F, 1, 2, 1),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 1.22173F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart rightJoint = part(root(), "rightJoint");
        ModelPart rightwing2 = part(rightJoint, "rightwing2");
        ModelPart leftJoint = part(root(), "leftJoint");
        ModelPart leftwing2 = part(leftJoint, "leftwing2");
        ModelPart rightear = part(root(), "rightear");
        ModelPart leftear = part(root(), "leftear");
        ModelPart righthorn = part(root(), "righthorn");
        ModelPart lefthorn = part(root(), "lefthorn");
        ModelPart righthorn2 = part(root(), "righthorn2");
        ModelPart lefthorn2 = part(root(), "lefthorn2");
        ModelPart righthorn3 = part(root(), "righthorn3");
        ModelPart Shape1 = part(root(), "Shape1");
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        rightear.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        rightear.xRot = anim.headPitch / (180F / (float)Math.PI);
        leftear.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        leftear.xRot = anim.headPitch / (180F / (float)Math.PI);
        righthorn.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        righthorn.xRot = 0.296706F + anim.headPitch / (180F / (float)Math.PI);
        lefthorn.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        lefthorn.xRot = 0.296706F + anim.headPitch / (180F / (float)Math.PI);
        righthorn2.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        righthorn2.xRot = 0.7679449F + anim.headPitch / (180F / (float)Math.PI);
        lefthorn2.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        lefthorn2.xRot = 0.7679449F + anim.headPitch / (180F / (float)Math.PI);
        righthorn3.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        righthorn3.xRot = 1.22173F + anim.headPitch / (180F / (float)Math.PI);
        Shape1.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        Shape1.xRot = 1.22173F +  anim.headPitch / (180F / (float)Math.PI);
        rightJoint.zRot = + (float) Math.cos((float) ((anim.ageInTicks) * Math.PI / 5.0))/2;
        rightwing2.zRot = -2.251475F + (float) Math.cos((float) ((anim.ageInTicks) * Math.PI / 5.0))-0.5f;
        leftJoint.zRot = - (float) Math.cos((float) ((anim.ageInTicks) * Math.PI / 5.0))/2;
        leftwing2.zRot = -0.8901179F - (float) Math.cos((float) ((anim.ageInTicks) * Math.PI / 5.0))+0.5f;
    }
}
