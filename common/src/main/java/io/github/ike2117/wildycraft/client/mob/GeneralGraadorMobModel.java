package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelGeneralGraador. */
public final class GeneralGraadorMobModel extends WildyMobModel {
    public GeneralGraadorMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(88, 17).addBox(-7F, -15F, -7.5F, 15, 15, 15),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(68, 69).addBox(-13F, -40F, -10F, 28, 33, 19),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(180, 119).addBox(-10F, -2F, -6F, 10, 33, 10),
                PartPose.offsetAndRotation(-13F, -38F, 0F, 0F, 0F, 0.0698132F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(180, 119).addBox(0F, -2F, -6F, 10, 33, 10),
                PartPose.offsetAndRotation(15F, -38F, 0F, 0F, 0F, -0.0698132F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(83, 194).addBox(-5F, 0F, -5F, 10, 31, 10),
                PartPose.offsetAndRotation(-7F, -7F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(83, 194).addBox(-5F, 0F, -5F, 10, 31, 10),
                PartPose.offsetAndRotation(8F, -7F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("plateskirt", CubeListBuilder.create().texOffs(60, 142).addBox(-14F, -19F, -11F, 30, 20, 21),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("shoulderguard2", CubeListBuilder.create().texOffs(171, 92).addBox(0F, -3F, -7F, 20, 6, 12),
                PartPose.offsetAndRotation(15F, -38F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("shoulderguard1", CubeListBuilder.create().texOffs(172, 55).addBox(9F, -43F, -10F, 17, 8, 19),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("shoulderspike1", CubeListBuilder.create().texOffs(173, 34).addBox(-28F, -50F, 3F, 2, 14, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.012291F));
        root.addOrReplaceChild("shoulderspike2", CubeListBuilder.create().texOffs(173, 34).addBox(-28F, -50F, -7F, 2, 14, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.012291F));
        root.addOrReplaceChild("plateskirt2", CubeListBuilder.create().texOffs(17, 146).addBox(-4F, -20F, -12F, 10, 27, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("shoulderspike3", CubeListBuilder.create().texOffs(188, 35).addBox(-29F, -52F, -2F, 2, 12, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 1.151917F));
        root.addOrReplaceChild("lefthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(-11F, -15F, 1F, 4, 8, 4),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, 0.3141593F, 0F, 1.570796F));
        root.addOrReplaceChild("lefthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(3.3F, -22F, 1.1F, 3, 7, 3),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, 0F, 0.296706F, 0.7330383F));
        root.addOrReplaceChild("lefthorn3", CubeListBuilder.create().texOffs(56, 2).addBox(12F, -28F, 2.9F, 2, 11, 2),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, 0F, 0.3665191F, 0.3316126F));
        root.addOrReplaceChild("righthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(-11F, 5F, 1F, 4, 8, 4),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, -0.3141593F, 0F, 1.570796F));
        root.addOrReplaceChild("righthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(-5.3F, -21F, 1.1F, 3, 7, 3),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, 0F, -0.296706F, -0.7330383F));
        root.addOrReplaceChild("righthorn3", CubeListBuilder.create().texOffs(27, 4).addBox(-13F, -28F, 2.9F, 2, 11, 2),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, 0F, -0.3665191F, -0.3316126F));
        root.addOrReplaceChild("string", CubeListBuilder.create().texOffs(27, 23).addBox(-19.3F, -16F, 3.2F, 1, 8, 1),
                PartPose.offsetAndRotation(0F, -40F, -0.5F, 0F, -0.3665191F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart rightarm = part(root(), "rightarm");
        ModelPart leftarm = part(root(), "leftarm");
        ModelPart rightleg = part(root(), "rightleg");
        ModelPart leftleg = part(root(), "leftleg");
        rightleg.xRot = (float) Math.cos(anim.limbSwing * 0.4662F) * 1.4F * anim.limbSwingAmount;
        leftleg.xRot = (float) Math.cos(anim.limbSwing * 0.4662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightarm.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 2.0F * anim.limbSwingAmount * 0.5F;
        leftarm.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 2.0F * anim.limbSwingAmount * 0.5F;
        rightarm.zRot = 0.0698132F;
        leftarm.zRot = -0.0698132F;
        rightarm.zRot += (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        leftarm.zRot -= (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        rightarm.xRot += (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        leftarm.xRot -= (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        int i = (int)anim.customFloat;
        if (i > 0)
        {
        rightarm.xRot = -1.0F + 1.5F * ((Math.abs(i - 5) - 2.5F) / 2.5F);
        leftarm.xRot = -1.0F + 1.5F * ((Math.abs(i - 5) - 2.5F) / 2.5F);
        }
    }
}
