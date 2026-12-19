package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelSpectre. */
public final class SpectreMobModel extends WildyMobModel {
    public SpectreMobModel() {
        this(false);
    }

    public SpectreMobModel(boolean glow) {
        super(layer(glow).bakeRoot());
        if (glow) {
            part(root(), "bipedRightLeg").visible = false;
            part(root(), "bipedLeftLeg").visible = false;
        }
    }

    private static LayerDefinition layer(boolean glow) {
        CubeDeformation padding = new CubeDeformation(glow ? 0.55F : 0F);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(glow ? 1.05F : 0.5F)), PartPose.ZERO);
        root.addOrReplaceChild("bipedBody", CubeListBuilder.create().texOffs(16,16).addBox(-4,0,-2,8, glow ? 24 : 12, 4, padding), PartPose.offset(0,0,0));
        root.addOrReplaceChild("bipedRightLeg", CubeListBuilder.create().texOffs(0,16).addBox(-2,0,-2,4, 12, 4, padding), PartPose.offset(-2,12,0));
        root.addOrReplaceChild("bipedLeftLeg", CubeListBuilder.create().mirror().texOffs(0,16).addBox(-2,0,-2,4, 12, 4, padding), PartPose.offset(2,12,0));
        root.addOrReplaceChild("bipedHead", CubeListBuilder.create().texOffs(0,0).addBox(-4,-8,-4,8, 8, 8, padding), PartPose.offset(0,0,0));
        root.addOrReplaceChild("bipedRightArm", CubeListBuilder.create().texOffs(40,16).addBox(-3,-2,-2,4, 12, 4, padding), PartPose.offset(-5,2,0));
        root.addOrReplaceChild("bipedLeftArm", CubeListBuilder.create().mirror().texOffs(40,16).addBox(-1,-2,-2,4, 12, 4, padding), PartPose.offset(5,2,0));
        return LayerDefinition.create(mesh, 64, glow ? 32 : 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart bipedRightLeg = part(root(), "bipedRightLeg");
        ModelPart bipedLeftLeg = part(root(), "bipedLeftLeg");
        ModelPart bipedHead = part(root(), "bipedHead");
        ModelPart bipedRightArm = part(root(), "bipedRightArm");
        ModelPart bipedLeftArm = part(root(), "bipedLeftArm");
        bipedHead.yRot = anim.netHeadYaw * 0.017453292F;
        bipedHead.xRot = anim.headPitch * 0.017453292F;
        bipedRightLeg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        bipedLeftLeg.xRot = -bipedRightLeg.xRot;
        bipedHead.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        bipedHead.xRot = anim.headPitch / (180F / (float)Math.PI);
        bipedRightArm.xRot = 0.0F;
        bipedLeftArm.xRot = 0.0F;
        bipedRightArm.zRot = 0.0F;
        bipedLeftArm.zRot = 0.0F;
        bipedRightLeg.xRot = 0.0F;
        bipedLeftLeg.xRot = 0.0F;
        bipedRightLeg.yRot = 0.0F;
        bipedLeftLeg.yRot = 0.0F;
        if(anim.limbSwingAmount != 0){
        bipedRightArm.xRot = -anim.limbSwingAmount*2;
        bipedLeftArm.xRot = -anim.limbSwingAmount*2;
        bipedRightLeg.xRot = anim.limbSwingAmount/2;
        bipedLeftLeg.xRot = anim.limbSwingAmount/2;
        }
        part(root(), "hat").xRot = bipedHead.xRot;
        part(root(), "hat").yRot = bipedHead.yRot;
    }
}
