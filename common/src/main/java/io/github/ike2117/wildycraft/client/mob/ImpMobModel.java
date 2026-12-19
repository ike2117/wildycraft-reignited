package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelImp. */
public final class ImpMobModel extends WildyMobModel {
    public ImpMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Hron2", CubeListBuilder.create().texOffs(31, 2).addBox(0F, 0F, 0F, 0, 1, 1),
                PartPose.offsetAndRotation(-1F, 12F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(39, 19).addBox(0F, 0F, 0F, 4, 1, 1),
                PartPose.offsetAndRotation(-2F, 19F, 1F, 0F, -1.570796F, 0.418879F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(27, 5).addBox(-4F, -8F, -4F, 3, 3, 3),
                PartPose.offsetAndRotation(0F, 21F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(29, 15).addBox(-4F, 0F, -2F, 3, 6, 1),
                PartPose.offsetAndRotation(0F, 14F, 1F, 0.2617994F, 0F, 0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(22, 16).addBox(0F, -2F, -2F, 1, 3, 1),
                PartPose.offsetAndRotation(-5F, 17.5F, 2F, 0.1919862F, 0F, 0F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(22, 16).addBox(-1F, -2F, -2F, 1, 3, 1),
                PartPose.offsetAndRotation(0F, 19F, -1F, -1.186824F, 0F, 0F));
        root.addOrReplaceChild("bipedRightLeg", CubeListBuilder.create().texOffs(32, 24).addBox(-2F, 0F, -1F, 1, 4, 1),
                PartPose.offsetAndRotation(-2F, 20F, 1.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("bipedLeftLeg", CubeListBuilder.create().texOffs(32, 24).addBox(-2F, 0F, -1F, 1, 4, 1),
                PartPose.offsetAndRotation(0F, 20F, 1.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Horn1", CubeListBuilder.create().texOffs(31, 2).addBox(0F, 0F, 0F, 0, 1, 1),
                PartPose.offsetAndRotation(-4F, 12F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(51, 19).addBox(0F, 0F, 0F, 3, 1, 1),
                PartPose.offsetAndRotation(-2F, 20.5F, 3.5F, 0F, -1.658063F, -0.6283185F));
        root.addOrReplaceChild("Shape3", CubeListBuilder.create().texOffs(4, 18).addBox(0F, 0F, 0F, 7, 1, 0),
                PartPose.offsetAndRotation(-0.7F, 19F, -0.5F, -0.0698132F, 1.448623F, -0.9424778F));
        root.addOrReplaceChild("Shape4", CubeListBuilder.create().texOffs(10, 15).addBox(0F, 0F, 0F, 3, 0, 1),
                PartPose.offsetAndRotation(-2F, 17.5F, -2.9F, 0.5585054F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart bipedRightLeg = part(root(), "bipedRightLeg");
        ModelPart bipedLeftLeg = part(root(), "bipedLeftLeg");
        bipedRightLeg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        bipedLeftLeg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        bipedRightLeg.yRot = 0F;
        bipedLeftLeg.yRot = 0F;
    }
}
