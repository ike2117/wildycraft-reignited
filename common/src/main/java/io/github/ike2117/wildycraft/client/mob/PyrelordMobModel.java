package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelPyrelord. */
public final class PyrelordMobModel extends WildyMobModel {
    public PyrelordMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("higher_right_leg", CubeListBuilder.create().texOffs(24, 47).addBox(0F, -1F, -1F, 7, 2, 2),
                PartPose.offsetAndRotation(-6.5F, 10F, 0F, 0F, -1.570796F, 2.082002F));
        root.addOrReplaceChild("higher_left_leg", CubeListBuilder.create().texOffs(24, 47).addBox(0F, -1F, -1F, 7, 2, 2),
                PartPose.offsetAndRotation(0.5F, 10F, 0F, 0F, -1.570796F, 2.082003F));
        root.addOrReplaceChild("lower_right_leg", CubeListBuilder.create().texOffs(24, 53).addBox(5F, 4F, -1F, 8, 2, 2),
                PartPose.offsetAndRotation(-6.5F, 10F, 0F, 0F, -1.570796F, 1.264073F));
        root.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(20, 59).addBox(-10F, 13F, -1.5F, 10, 1, 3),
                PartPose.offsetAndRotation(-6.5F, 10F, 0F, 0F, -1.570796F, -0.0986266F));
        root.addOrReplaceChild("abdomonen", CubeListBuilder.create().texOffs(15, 29).addBox(-3F, 1F, -4F, 5, 6, 8),
                PartPose.offsetAndRotation(-3F, 3F, 0F, 0F, -1.570796F, -0.3717861F));
        root.addOrReplaceChild("lower_left_leg", CubeListBuilder.create().texOffs(24, 53).addBox(5F, 4F, -1F, 8, 2, 2),
                PartPose.offsetAndRotation(0.5F, 10F, 0F, 0F, -1.570796F, 1.264072F));
        root.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(20, 59).addBox(-10F, 13F, -1.5F, 10, 1, 3),
                PartPose.offsetAndRotation(0.5F, 10F, 0F, 0F, -1.570796F, -0.0986286F));
        root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(31, 12).addBox(-1F, -6.5F, -3.5F, 3, 9, 7),
                PartPose.offsetAndRotation(-3F, 3F, 0F, 0F, -1.570796F, -0.1047198F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(47, 38).addBox(4F, 5F, -0.5F, 6, 1, 1),
                PartPose.offsetAndRotation(-3F, 3F, 0F, 0F, -1.570796F, 0F));
        root.addOrReplaceChild("Right_arm", CubeListBuilder.create().texOffs(4, 28).addBox(-1F, 0F, -2F, 2, 12, 2),
                PartPose.offsetAndRotation(0F, -2F, 0F, -0.3141593F, -1.761233F, -0.1282662F));
        root.addOrReplaceChild("Left_arm", CubeListBuilder.create().texOffs(4, 28).addBox(-1F, 0F, -1F, 2, 12, 2),
                PartPose.offsetAndRotation(-7F, -2F, 0F, 0.1319841F, 0.0233399F, 0.3141593F));
        root.addOrReplaceChild("back_of_head", CubeListBuilder.create().texOffs(19, 12).addBox(0.5F, -3F, -2F, 1, 3, 4),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0F));
        root.addOrReplaceChild("forehead", CubeListBuilder.create().texOffs(7, 6).addBox(-4F, -4F, -2F, 5, 1, 4),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0.1047198F));
        root.addOrReplaceChild("right_jaw_part", CubeListBuilder.create().texOffs(11, 14).addBox(-1F, -3F, -2.5F, 2, 3, 1),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, 1.609111F, 0F));
        root.addOrReplaceChild("left_jaw_part", CubeListBuilder.create().texOffs(11, 14).addBox(-1F, -3F, -2.5F, 2, 3, 1),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0.0872665F));
        root.addOrReplaceChild("lower_jaw", CubeListBuilder.create().texOffs(4, 20).addBox(-4F, -0.2F, -2F, 5, 1, 4),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0.122173F));
        root.addOrReplaceChild("top", CubeListBuilder.create().texOffs(10, 0).addBox(-2.5F, -5F, -1.5F, 3, 2, 3),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0.1047198F));
        root.addOrReplaceChild("right_tooth", CubeListBuilder.create().texOffs(7, 13).addBox(-4F, -3F, 1.5F, 1, 2, 0),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0.1047198F));
        root.addOrReplaceChild("bottom_tooth", CubeListBuilder.create().texOffs(5, 18).addBox(-4F, -1F, 0F, 1, 1, 0),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0.1396263F));
        root.addOrReplaceChild("left_tooth", CubeListBuilder.create().texOffs(7, 13).addBox(-4F, -3F, -1.5F, 1, 2, 0),
                PartPose.offsetAndRotation(-3F, -4F, 0F, 0F, -1.570796F, 0.1047198F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart higher_right_leg = part(root(), "higher_right_leg");
        ModelPart higher_left_leg = part(root(), "higher_left_leg");
        ModelPart lower_right_leg = part(root(), "lower_right_leg");
        ModelPart right_foot = part(root(), "right_foot");
        ModelPart lower_left_leg = part(root(), "lower_left_leg");
        ModelPart left_foot = part(root(), "left_foot");
        ModelPart Right_arm = part(root(), "Right_arm");
        ModelPart Left_arm = part(root(), "Left_arm");
        higher_right_leg.zRot = 2.082002F + (float) Math.cos(anim.limbSwing * 0.3662F) * 1.0F * anim.limbSwingAmount;
        higher_left_leg.zRot = 2.082002F + (float) Math.cos(anim.limbSwing * 0.3662F + (float)Math.PI) * 1.0F * anim.limbSwingAmount;
        lower_left_leg.zRot = higher_left_leg.zRot-0.817929F;
        left_foot.zRot = higher_left_leg.zRot- 2.1806286F;
        lower_right_leg.zRot = higher_right_leg.zRot-0.817929F;
        right_foot.zRot = higher_right_leg.zRot- 2.1806286F;
        Right_arm.xRot = -0.3141593F+(float) Math.cos(anim.limbSwing * 0.3662F + (float)Math.PI) * 1.5F * anim.limbSwingAmount * 0.5F;
        Left_arm.xRot = 0.1319841F+(float) Math.cos(anim.limbSwing * 0.3662F) * 1.5F * anim.limbSwingAmount * 0.5F;
        Right_arm.zRot = -0.1282662F;
        Left_arm.zRot = 0.3141593F;
    }
}
