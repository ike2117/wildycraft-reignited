package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelDagannothMother. */
public final class DagannothMotherMobModel extends WildyMobModel {
    public DagannothMotherMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(36, 0).addBox(-6F, -6F, -12F, 12, 12, 12),
                PartPose.offsetAndRotation(-0.5F, -21F, -10.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(39, 70).addBox(-7.5F, -14F, 6F, 14, 17, 11),
                PartPose.offsetAndRotation(0F, 4F, 0F, 0.3316126F, 0F, 0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(92, 21).addBox(-0.5F, -2F, -3F, 7, 26, 6),
                PartPose.offsetAndRotation(7F, -21F, 1F, -0.0872665F, 0F, -0.2443461F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(92, 21).addBox(0F, -2F, -3F, 7, 26, 6),
                PartPose.offsetAndRotation(-8F, -21F, 1F, 0F, 3.141593F, -0.2443461F));
        root.addOrReplaceChild("rightthigh", CubeListBuilder.create().texOffs(11, 78).addBox(-3F, 0F, -3F, 6, 11, 6),
                PartPose.offsetAndRotation(-5F, 1F, 8F, 0.9599311F, 3.164864F, 0F));
        root.addOrReplaceChild("leftthigh", CubeListBuilder.create().texOffs(11, 78).addBox(-3F, 0F, -3F, 6, 11, 6),
                PartPose.offsetAndRotation(4F, 1F, 8F, 0.9599311F, 3.141593F, 0F));
        root.addOrReplaceChild("tailspike", CubeListBuilder.create().texOffs(11, 69).addBox(14F, -10F, -2F, 5, 3, 3),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 1.570796F, -2.617994F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(80, 102).addBox(-2.5F, -11F, 3F, 5, 5, 17),
                PartPose.offsetAndRotation(4F, 1F, 8F, -2.181662F, 3.141593F, 0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(80, 102).addBox(-2.5F, -11F, 3F, 5, 5, 17),
                PartPose.offsetAndRotation(-5F, 1F, 8F, -2.181662F, 3.141593F, 0F));
        root.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(87, 2).addBox(-4F, -2F, -20F, 8, 8, 8),
                PartPose.offsetAndRotation(-0.5F, -21F, -10.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftfoot", CubeListBuilder.create().texOffs(90, 86).addBox(-4F, 21F, -2F, 8, 2, 9),
                PartPose.offsetAndRotation(4F, 1F, 8F, 0F, 3.141593F, 0F));
        root.addOrReplaceChild("rightfoot", CubeListBuilder.create().texOffs(90, 86).addBox(-4F, 21F, -2F, 8, 2, 9),
                PartPose.offsetAndRotation(-5F, 1F, 8F, 0F, 3.141593F, 0F));
        root.addOrReplaceChild("spine", CubeListBuilder.create().texOffs(4, 101).addBox(-2.5F, -25F, -7F, 5, 1, 24),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.2617994F, 3.141593F, 0.0174533F));
        root.addOrReplaceChild("firstspike", CubeListBuilder.create().texOffs(3, 24).addBox(0.5F, -28F, 15F, 0, 4, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.3141593F, 3.141593F, 0F));
        root.addOrReplaceChild("secondspike", CubeListBuilder.create().texOffs(8, 21).addBox(0.5F, -31F, 12F, 0, 7, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.3316126F, 3.141593F, 0F));
        root.addOrReplaceChild("thirdspike", CubeListBuilder.create().texOffs(13, 18).addBox(0.5F, -34F, 8F, 0, 10, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.3316126F, 3.141593F, 0F));
        root.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(34, 29).addBox(-7.5F, -17F, 11F, 14, 24, 13),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.32645F, 0F, 0F));
        root.addOrReplaceChild("spine2", CubeListBuilder.create().texOffs(14, 49).addBox(-3F, -25F, 7F, 5, 8, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.2443461F, 0F, 0F));
        root.addOrReplaceChild("rightarm2", CubeListBuilder.create().texOffs(92, 56).addBox(-7F, -3F, 18F, 7, 21, 6),
                PartPose.offsetAndRotation(-8F, -21F, 1F, -1.58825F, 0F, 0.2443461F));
        root.addOrReplaceChild("leftarm2", CubeListBuilder.create().texOffs(92, 56).addBox(-0.5F, -3F, 18F, 7, 21, 6),
                PartPose.offsetAndRotation(7F, -21F, 1F, -1.675516F, 0F, -0.2443461F));
        root.addOrReplaceChild("spine4", CubeListBuilder.create().texOffs(18, 20).addBox(0F, -32F, 4F, 0, 8, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.3316126F, 3.141593F, 0F));
        root.addOrReplaceChild("Spike5", CubeListBuilder.create().texOffs(26, 24).addBox(0.5F, -29F, 0F, 0, 4, 1),
                PartPose.offsetAndRotation(0F, 1F, 2F, 0.3141593F, 3.141593F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart rightthigh = part(root(), "rightthigh");
        ModelPart leftthigh = part(root(), "leftthigh");
        ModelPart leftleg = part(root(), "leftleg");
        ModelPart rightleg = part(root(), "rightleg");
        ModelPart snout = part(root(), "snout");
        ModelPart leftfoot = part(root(), "leftfoot");
        ModelPart rightfoot = part(root(), "rightfoot");
        float f6 = (float) Math.sin(anim.attackAnim * (float)Math.PI);
        float f7 = (float) Math.sin((1.0F - (1.0F - anim.attackAnim) * (1.0F - anim.attackAnim)) * (float)Math.PI);
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        snout.yRot = head.yRot;
        snout.xRot = head.xRot;
        rightleg.xRot = -2.181662F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftleg.xRot = -2.181662F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightthigh.xRot = 0.9599311F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftthigh.xRot = 0.9599311F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightfoot.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftfoot.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
    }
}
