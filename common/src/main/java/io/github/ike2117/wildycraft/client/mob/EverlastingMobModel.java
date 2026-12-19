package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelEverlasting. */
public final class EverlastingMobModel extends WildyMobModel {
    public EverlastingMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("face", CubeListBuilder.create().texOffs(195, 48).addBox(-5.5F, -4F, -17F, 11, 10, 4),
                PartPose.offsetAndRotation(0F, 3F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(114, 42).addBox(-10F, -15F, 0F, 20, 28, 2),
                PartPose.offsetAndRotation(0F, 3F, 2F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("rightleg1", CubeListBuilder.create().texOffs(135, 113).addBox(-7F, -3F, -3.5F, 7, 6, 7),
                PartPose.offsetAndRotation(-6F, 9F, 5F, 0.122173F, 0F, 0F));
        root.addOrReplaceChild("leftleg1", CubeListBuilder.create().texOffs(135, 113).addBox(0F, -3F, -3.5F, 7, 6, 7),
                PartPose.offsetAndRotation(6F, 9F, 5F, 0.122173F, 0F, 0F));
        root.addOrReplaceChild("righthorn2", CubeListBuilder.create().texOffs(200, 5).addBox(-10.1F, -9.4F, -9.3F, 2, 12, 2),
                PartPose.offsetAndRotation(0F, 3F, 2F, -1.448623F, 0F, 0F));
        root.addOrReplaceChild("lefthorn2", CubeListBuilder.create().texOffs(200, 5).addBox(7.9F, -9.4F, -9.3F, 2, 12, 2),
                PartPose.offsetAndRotation(0F, 3F, 2F, -1.448623F, 0F, 0F));
        root.addOrReplaceChild("righthorn1", CubeListBuilder.create().texOffs(200, 25).addBox(-10.6F, -6F, -7.7F, 3, 8, 3),
                PartPose.offsetAndRotation(0F, 3F, 2F, -0.5061455F, 0F, 0F));
        root.addOrReplaceChild("lefthorn1", CubeListBuilder.create().texOffs(200, 25).addBox(7.4F, -6F, -7.7F, 3, 8, 3),
                PartPose.offsetAndRotation(0F, 3F, 2F, -0.5061455F, 0F, 0F));
        root.addOrReplaceChild("rump", CubeListBuilder.create().texOffs(58, 53).addBox(-8F, -1F, 12F, 18, 3, 6),
                PartPose.offsetAndRotation(-1F, 3F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(118, 6).addBox(-7.5F, -14F, 0F, 15, 24, 8),
                PartPose.offsetAndRotation(0F, 3F, 2F, 1.553343F, 0F, 0F));
        root.addOrReplaceChild("shell2", CubeListBuilder.create().texOffs(79, 14).addBox(-4.5F, -14F, 8F, 9, 19, 4),
                PartPose.offsetAndRotation(0F, 3F, 2F, 1.553343F, 0F, 0F));
        root.addOrReplaceChild("rightleg2", CubeListBuilder.create().texOffs(170, 93).addBox(-6F, 1F, -1F, 5, 12, 5),
                PartPose.offsetAndRotation(-6F, 9F, 5F, -0.296706F, 0F, 0F));
        root.addOrReplaceChild("midhorn1", CubeListBuilder.create().texOffs(225, 25).addBox(-2F, -22F, 7F, 4, 10, 4),
                PartPose.offsetAndRotation(0F, 3F, 2F, 1.675516F, 0F, 0F));
        root.addOrReplaceChild("midhorn2", CubeListBuilder.create().texOffs(226, 7).addBox(-1.5F, -31F, 5F, 3, 10, 3),
                PartPose.offsetAndRotation(0F, 3F, 2F, 1.553343F, 0F, 0F));
        root.addOrReplaceChild("leftleg2", CubeListBuilder.create().texOffs(170, 92).addBox(1F, 1F, -1F, 5, 12, 5),
                PartPose.offsetAndRotation(6F, 9F, 5F, -0.296706F, 0F, 0F));
        root.addOrReplaceChild("leftfoot", CubeListBuilder.create().texOffs(195, 95).addBox(-1.5F, 10F, -11F, 10, 5, 12),
                PartPose.offsetAndRotation(6F, 9F, 5F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightfoot", CubeListBuilder.create().texOffs(195, 95).addBox(-8.5F, 10F, -11F, 10, 5, 12),
                PartPose.offsetAndRotation(-6F, 9F, 5F, 0F, 0F, 0F));
        root.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(114, 75).addBox(-9F, -14.5F, -7F, 18, 27, 7),
                PartPose.offsetAndRotation(0F, 3F, 2F, 1.570796F, 0F, 0F));
        PartDefinition tail1Pivot = root.addOrReplaceChild("tail1Pivot", CubeListBuilder.create(),
                PartPose.offset(0F, 3F, 15F));
        tail1Pivot.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(12, 45).addBox(-3F, -2F, 0F, 6, 4, 9),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.541052F, 0F, 0F));
        PartDefinition tail2Pivot = tail1Pivot.addOrReplaceChild("tail2Pivot", CubeListBuilder.create(),
                PartPose.offset(0F, -3.4F, 6.9F));
        tail2Pivot.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(12, 45).addBox(-3F, -2F, 0F, 6, 4, 9),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.32645F, 0F, 0F));
        PartDefinition tail3Pivot = tail2Pivot.addOrReplaceChild("tail3Pivot", CubeListBuilder.create(),
                PartPose.offset(0F, -7.6F, 2.1F));
        tail3Pivot.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(12, 45).addBox(-3F, -2F, 0F, 6, 4, 9),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.88496F, 0F, 0F));
        PartDefinition tail4Pivot = tail3Pivot.addOrReplaceChild("tail4Pivot", CubeListBuilder.create(),
                PartPose.offset(0F, -7F, -1F));
        tail4Pivot.addOrReplaceChild("tail4", CubeListBuilder.create().texOffs(13, 71).addBox(-2.5F, -2F, 0F, 5, 4, 17),
                PartPose.offsetAndRotation(0F, 0F, 0F, 3.01942F, 0F, 0F));
        tail4Pivot.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(70, 71).addBox(0F, -6.5F, 11F, 0, 13, 14),
                PartPose.offsetAndRotation(0F, 0F, 0F, 3.01942F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart tail1Pivot = part(root(), "tail1Pivot");
        ModelPart tail2Pivot = part(tail1Pivot, "tail2Pivot");
        ModelPart tail3Pivot = part(tail2Pivot, "tail3Pivot");
        ModelPart tail4Pivot = part(tail3Pivot, "tail4Pivot");
        ModelPart rightleg1 = part(root(), "rightleg1");
        ModelPart leftleg1 = part(root(), "leftleg1");
        ModelPart rightleg2 = part(root(), "rightleg2");
        ModelPart leftleg2 = part(root(), "leftleg2");
        ModelPart leftfoot = part(root(), "leftfoot");
        ModelPart rightfoot = part(root(), "rightfoot");
        rightleg1.xRot = 0.122173F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftleg1.xRot = 0.122173F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightleg2.xRot = -0.296706F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftleg2.xRot = -0.296706F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightfoot.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftfoot.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        float time = anim.ageInTicks/4.0F;
        tail1Pivot.xRot = (float) Math.sin(time)/5.0F;
        tail2Pivot.xRot = (float) Math.sin(time)/4.0F;
        tail3Pivot.xRot = (float) Math.sin(time)/4.0F;
        tail4Pivot.xRot = -0.8F + (float) Math.sin(time + 0.6F)/5.0F;
    }
}
