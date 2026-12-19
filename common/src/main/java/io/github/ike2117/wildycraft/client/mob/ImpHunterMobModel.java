package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelImpHunter. */
public final class ImpHunterMobModel extends WildyMobModel {
    public ImpHunterMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bipedHead", CubeListBuilder.create().texOffs(17, 6).addBox(-4F, -8F, -4F, 8, 8, 8),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(35, 25).addBox(-4F, 0F, -2F, 8, 12, 4),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("bipedRightArm", CubeListBuilder.create().texOffs(13, 25).addBox(-3F, -2F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(-5F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(13, 25).addBox(-1F, -2F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(5F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(22, 46).addBox(-2F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(-2F, 12F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(22, 46).addBox(-2F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(2F, 12F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_pad_1", CubeListBuilder.create().texOffs(1, 27).addBox(3F, -1F, -2F, 1, 5, 4),
                PartPose.offsetAndRotation(5F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(4, 23).addBox(-5F, 2F, 0F, 2, 1, 0),
                PartPose.offsetAndRotation(-5F, 2F, 0F, 0F, 0F, 0.5061455F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(4, 23).addBox(-4F, 3.8F, 0F, 2, 1, 0),
                PartPose.offsetAndRotation(-5F, 2F, 0F, 0F, 0F, 0.5061455F));
        root.addOrReplaceChild("imp_hood_horn_1", CubeListBuilder.create().texOffs(22, 0).addBox(3.5F, -10.7F, 3F, 0, 3, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.8901179F, 0F, 0F));
        root.addOrReplaceChild("imp_hood_horn_2", CubeListBuilder.create().texOffs(22, 0).addBox(-3.5F, -10.7F, 3F, 0, 3, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.8901179F, 0F, 0F));
        root.addOrReplaceChild("arm_pad_2", CubeListBuilder.create().texOffs(1, 27).addBox(-4F, -1F, -2F, 1, 5, 4),
                PartPose.offsetAndRotation(-5F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_spike_1", CubeListBuilder.create().texOffs(4, 23).addBox(3F, 2F, 0F, 2, 1, 0),
                PartPose.offsetAndRotation(5F, 2F, 0F, 0F, 0F, -0.5061455F));
        root.addOrReplaceChild("arm_spike_2", CubeListBuilder.create().texOffs(4, 23).addBox(2F, 3.8F, 0F, 2, 1, 0),
                PartPose.offsetAndRotation(5F, 2F, 0F, 0F, 0F, -0.5061455F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart bipedHead = part(root(), "bipedHead");
        ModelPart bipedRightArm = part(root(), "bipedRightArm");
        ModelPart leftarm = part(root(), "leftarm");
        ModelPart rightleg = part(root(), "rightleg");
        ModelPart leftleg = part(root(), "leftleg");
        ModelPart arm_pad_1 = part(root(), "arm_pad_1");
        ModelPart Shape1 = part(root(), "Shape1");
        ModelPart Shape2 = part(root(), "Shape2");
        ModelPart imp_hood_horn_1 = part(root(), "imp_hood_horn_1");
        ModelPart imp_hood_horn_2 = part(root(), "imp_hood_horn_2");
        ModelPart arm_pad_2 = part(root(), "arm_pad_2");
        ModelPart arm_spike_1 = part(root(), "arm_spike_1");
        ModelPart arm_spike_2 = part(root(), "arm_spike_2");
        bipedHead.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        bipedHead.xRot = anim.headPitch / (180F / (float)Math.PI);
        imp_hood_horn_1.xRot = bipedHead.xRot + 0.8901179F;
        imp_hood_horn_1.yRot = bipedHead.yRot;
        imp_hood_horn_2.xRot = bipedHead.xRot + 0.8901179F;
        imp_hood_horn_2.yRot = bipedHead.yRot;
        rightleg.xRot =  (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftleg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        bipedRightArm.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 2.0F * anim.limbSwingAmount * 0.5F;
        leftarm.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 2.0F * anim.limbSwingAmount * 0.5F;
        bipedRightArm.zRot = 0.0F;
        leftarm.zRot = 0.0F;
        bipedRightArm.zRot += (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        leftarm.zRot -= (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        bipedRightArm.xRot += (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        leftarm.xRot -= (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        arm_pad_2.xRot = bipedRightArm.xRot;
        arm_pad_2.zRot = bipedRightArm.zRot;
        arm_pad_1.xRot = leftarm.xRot;
        arm_pad_1.zRot = leftarm.zRot;
        Shape1.xRot = bipedRightArm.xRot;
        Shape1.zRot = bipedRightArm.zRot + 0.5061455F;
        Shape2.xRot = bipedRightArm.xRot;
        Shape2.zRot = bipedRightArm.zRot + 0.5061455F;
        arm_spike_1.xRot = leftarm.xRot;
        arm_spike_1.zRot = leftarm.zRot - 0.5061455F;
        arm_spike_2.xRot = leftarm.xRot;
        arm_spike_2.zRot = leftarm.zRot - 0.5061455F;
    }
}
