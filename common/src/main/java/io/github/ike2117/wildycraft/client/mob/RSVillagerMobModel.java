package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelRSVillager. */
public final class RSVillagerMobModel extends WildyMobModel {
    public RSVillagerMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bipedHead", CubeListBuilder.create().texOffs(0,0).addBox(-4,-8,-4,8,8,8), PartPose.offset(0,0,0));
        root.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.5F)), PartPose.ZERO);
        root.addOrReplaceChild("bipedBody", CubeListBuilder.create().texOffs(16,16).addBox(-4,0,-2,8,12,4), PartPose.offset(0,0,0));
        root.addOrReplaceChild("bipedRightArm", CubeListBuilder.create().texOffs(40,16).addBox(-3,-2,-2,4,12,4), PartPose.offset(-5,2,0));
        root.addOrReplaceChild("bipedLeftArm", CubeListBuilder.create().mirror().texOffs(40,16).addBox(-1,-2,-2,4,12,4), PartPose.offset(5,2,0));
        root.addOrReplaceChild("bipedRightLeg", CubeListBuilder.create().texOffs(0,16).addBox(-2,0,-2,4,12,4), PartPose.offset(-2,12,0));
        root.addOrReplaceChild("bipedLeftLeg", CubeListBuilder.create().mirror().texOffs(0,16).addBox(-2,0,-2,4,12,4), PartPose.offset(2,12,0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart bipedHead = part(root(), "bipedHead");
        ModelPart bipedRightArm = part(root(), "bipedRightArm");
        ModelPart bipedLeftArm = part(root(), "bipedLeftArm");
        ModelPart bipedRightLeg = part(root(), "bipedRightLeg");
        ModelPart bipedLeftLeg = part(root(), "bipedLeftLeg");
        bipedHead.yRot = anim.netHeadYaw * 0.017453292F;
        bipedHead.xRot = anim.headPitch * 0.017453292F;
        bipedRightLeg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        bipedLeftLeg.xRot = -bipedRightLeg.xRot;
        bipedRightArm.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 2.0F * anim.limbSwingAmount * 0.5F;
        bipedLeftArm.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 2.0F * anim.limbSwingAmount * 0.5F;
        bipedRightArm.zRot = 0.0F;
        bipedLeftArm.zRot = 0.0F;
        bipedRightArm.zRot += (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        bipedLeftArm.zRot -= (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        bipedRightArm.xRot += (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        bipedLeftArm.xRot -= (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        part(root(), "hat").xRot = bipedHead.xRot;
        part(root(), "hat").yRot = bipedHead.yRot;
    }
}
