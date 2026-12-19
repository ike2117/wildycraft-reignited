package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelSuqah. */
public final class SuqahMobModel extends WildyMobModel {
    public SuqahMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition leftHip = root.addOrReplaceChild("leftHip", CubeListBuilder.create(), PartPose.offset(3F, 2F, 0F));
        leftHip.addOrReplaceChild("leftthigh", CubeListBuilder.create().texOffs(115, 90).addBox(-2.5F, 0F, -3F, 5, 12, 6),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.4363323F, 0F, 0F));
        leftHip.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(145, 95).addBox(-2F, 7F, -9F, 4, 13, 5),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.2617994F, 0F, 0F));
        leftHip.addOrReplaceChild("leftfoot", CubeListBuilder.create().texOffs(170, 100).addBox(-2.5F, 20F, -6.7F, 5, 2, 8),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0F, 0F, 0F));
        PartDefinition rightHip = root.addOrReplaceChild("rightHip", CubeListBuilder.create(), PartPose.offset(-3F, 2F, 0F));
        rightHip.addOrReplaceChild("rightthigh", CubeListBuilder.create().texOffs(115, 90).addBox(-2.5F, 0F, -3F, 5, 12, 6),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.4363323F, 0F, 0F));
        rightHip.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(145, 95).addBox(-2F, 7F, -9F, 4, 13, 5),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.2617994F, 0F, 0F));
        rightHip.addOrReplaceChild("rightfoot", CubeListBuilder.create().texOffs(170, 100).addBox(-2.5F, 20F, -6.7F, 5, 2, 8),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(111, 20).addBox(-4F, -9F, -5F, 8, 10, 9),
                PartPose.offsetAndRotation(0.0F, -16.0F, -3.0F, 0.0349066F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(106, 67).addBox(-5.5F, -4F, -4F, 11, 12, 8),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0523599F, 0F, 0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(160, 45).addBox(-7F, 2F, -2F, 5, 17, 5),
                PartPose.offsetAndRotation(-7.0F, -13.0F, 0.0F, -0.0523599F, 0F, 0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(160, 45).addBox(2F, 2F, -2F, 5, 17, 5),
                PartPose.offsetAndRotation(7.0F, -13.0F, 0.0F, -0.0523599F, 0F, 0F));
        root.addOrReplaceChild("chestplate", CubeListBuilder.create().texOffs(104, 42).addBox(-7F, -12F, -5.2F, 14, 11, 10),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0872665F, 0F, 0F));
        root.addOrReplaceChild("helmet", CubeListBuilder.create().texOffs(110, 5).addBox(-4.5F, -9.2F, -5.5F, 9, 3, 10),
                PartPose.offsetAndRotation(0.0F, -16.0F, -3.0F, 0.0349066F, 0F, 0F));
        root.addOrReplaceChild("helmetrim", CubeListBuilder.create().texOffs(152, 5).addBox(-4.5F, -6.2F, -5.5F, 9, 1, 10),
                PartPose.offsetAndRotation(0.0F, -16.0F, -3.0F, 0.0349066F, 0F, 0F));
        root.addOrReplaceChild("helmetbit", CubeListBuilder.create().texOffs(152, 21).addBox(-0.5F, -6F, -5.7F, 1, 3, 1),
                PartPose.offsetAndRotation(0.0F, -16.0F, -3.0F, 0.0349066F, 0F, 0F));
        root.addOrReplaceChild("leftshoulderpad", CubeListBuilder.create().texOffs(55, 45).addBox(0F, -4F, -6.5F, 9, 10, 11),
                PartPose.offsetAndRotation(7.0F, -13.0F, 0.0F, 0.0872665F, 0F, 0F));
        root.addOrReplaceChild("rightshoulderpad", CubeListBuilder.create().texOffs(55, 45).addBox(-9F, -4F, -6.5F, 9, 10, 11),
                PartPose.offsetAndRotation(-7.0F, -13.0F, 0.0F, 0.0872665F, 0F, 0F));
        root.addOrReplaceChild("rightear", CubeListBuilder.create().texOffs(85, 20).addBox(-5F, -11F, 0F, 0, 8, 7),
                PartPose.offsetAndRotation(0.0F, -16.0F, -3.0F, 0.0349066F, -0.5410521F, 0F));
        root.addOrReplaceChild("lefttear", CubeListBuilder.create().texOffs(85, 20).addBox(5F, -11F, 0F, 0, 8, 7),
                PartPose.offsetAndRotation(0.0F, -16.0F, -3.0F, 0.0349066F, 0.5410521F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart rightarm = part(root(), "rightarm");
        ModelPart leftarm = part(root(), "leftarm");
        ModelPart rightHip = part(root(), "rightHip");
        ModelPart leftHip = part(root(), "leftHip");
        ModelPart leftshoulderpad = part(root(), "leftshoulderpad");
        ModelPart rightshoulderpad = part(root(), "rightshoulderpad");
        rightarm.xRot = -0.0523599F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 2.0F * anim.limbSwingAmount * 0.5F;
        leftarm.xRot = -0.0523599F + (float) Math.cos(anim.limbSwing * 0.6662F) * 2.0F * anim.limbSwingAmount * 0.5F;
        rightarm.zRot = 0.0F;
        leftarm.zRot = 0.0F;
        rightarm.zRot += (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        leftarm.zRot -= (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        rightarm.xRot += (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        leftarm.xRot -= (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        rightshoulderpad.xRot = 0.0872665F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 2.0F * anim.limbSwingAmount * 0.5F;
        rightshoulderpad.zRot = rightarm.zRot;
        leftshoulderpad.xRot = 0.0872665F + (float) Math.cos(anim.limbSwing * 0.6662F) * 2.0F * anim.limbSwingAmount * 0.5F;
        leftshoulderpad.xRot = leftarm.xRot;
        rightHip.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftHip.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
    }
}
