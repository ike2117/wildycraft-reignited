package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelCrawlingHand. */
public final class CrawlingHandMobModel extends WildyMobModel {
    public CrawlingHandMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition finger1 = root.addOrReplaceChild("finger1", CubeListBuilder.create(), PartPose.offset(6F, 11F, 5F));
        finger1.addOrReplaceChild("phalange11", CubeListBuilder.create().texOffs(82, 0).addBox(-2.5F, 0F, -2.5F, 5, 8, 5),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.4089647F, 0F, -1.07818F));
        finger1.addOrReplaceChild("phalange12", CubeListBuilder.create().texOffs(102, 0).addBox(-2F, 0F, -2F, 4, 11, 4),
                PartPose.offsetAndRotation(5.5F, 2.0F, -1.3F, 0F, -1.115358F, 0F));
        PartDefinition finger2 = root.addOrReplaceChild("finger2", CubeListBuilder.create(), PartPose.offset(6F, 14F, -4F));
        finger2.addOrReplaceChild("phalange21", CubeListBuilder.create().texOffs(56, 0).addBox(-1.5F, -1F, -2F, 3, 7, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7853982F, 0F, 0F));
        finger2.addOrReplaceChild("phalange22", CubeListBuilder.create().texOffs(42, 10).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 3.0F, -4.0F, -0.3005271F, 0F, 0F));
        finger2.addOrReplaceChild("phalange23", CubeListBuilder.create().texOffs(70, 0).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 6.0F, -5.0F, 0F, 0F, 0F));
        PartDefinition finger3 = root.addOrReplaceChild("finger3", CubeListBuilder.create(), PartPose.offset(2F, 14F, -4F));
        finger3.addOrReplaceChild("phalange31", CubeListBuilder.create().texOffs(56, 0).addBox(-1.5F, -1F, -2F, 3, 7, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7853982F, 0F, 0F));
        finger3.addOrReplaceChild("phalange32", CubeListBuilder.create().texOffs(42, 10).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 3.0F, -4.0F, -0.3005271F, 0F, 0F));
        finger3.addOrReplaceChild("phalange33", CubeListBuilder.create().texOffs(70, 0).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 6.0F, -5.0F, 0F, 0F, 0F));
        PartDefinition finger4 = root.addOrReplaceChild("finger4", CubeListBuilder.create(), PartPose.offset(-2F, 14F, -4F));
        finger4.addOrReplaceChild("phalange41", CubeListBuilder.create().texOffs(56, 0).addBox(-1.5F, -1F, -2F, 3, 7, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7853982F, 0F, 0F));
        finger4.addOrReplaceChild("phalange42", CubeListBuilder.create().texOffs(42, 10).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 3.0F, -4.0F, -0.3005271F, 0F, 0F));
        finger4.addOrReplaceChild("phalange43", CubeListBuilder.create().texOffs(70, 0).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 6.0F, -5.0F, 0F, 0F, 0F));
        PartDefinition finger5 = root.addOrReplaceChild("finger5", CubeListBuilder.create(), PartPose.offset(-6F, 14F, -4F));
        finger5.addOrReplaceChild("phalange51", CubeListBuilder.create().texOffs(42, 0).addBox(-1.5F, -2F, -2F, 3, 6, 4),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5235988F, 0F, 0F));
        finger5.addOrReplaceChild("phalange52", CubeListBuilder.create().texOffs(42, 10).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 3.0F, -2.0F, -0.3005271F, 0F, 0F));
        finger5.addOrReplaceChild("phalange53", CubeListBuilder.create().texOffs(70, 0).addBox(-1.5F, 0F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0.0F, 6.0F, -3.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("metacarpals", CubeListBuilder.create().texOffs(0, 0).addBox(-8F, 0F, -3F, 16, 12, 5),
                PartPose.offsetAndRotation(0.0F, 10.0F, 7.0F, -1.236189F, 0F, 0F));
        root.addOrReplaceChild("carpals", CubeListBuilder.create().texOffs(0, 17).addBox(-8F, 0F, -3F, 16, 7, 6),
                PartPose.offsetAndRotation(0.0F, 10.0F, 10.0F, -1.533618F, 0F, 0F));
        root.addOrReplaceChild("ulna", CubeListBuilder.create().texOffs(0, 47).addBox(-1F, -1F, 0F, 2, 2, 12),
                PartPose.offsetAndRotation(-3.0F, 10.06667F, 5.0F, 0F, 0F, 0.7853982F));
        root.addOrReplaceChild("radius", CubeListBuilder.create().texOffs(0, 30).addBox(-1.5F, -1.5F, 0F, 3, 3, 14),
                PartPose.offsetAndRotation(2.0F, 10.0F, 5.0F, 0F, 0F, 0.7853982F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        part(root(), "finger1").xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        part(root(), "finger2").xRot = (float) Math.cos(anim.limbSwing * 0.6662F - (float) Math.PI / 2) * 1.4F * anim.limbSwingAmount;
        part(root(), "finger3").xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float) Math.PI) * 1.4F * anim.limbSwingAmount;
        part(root(), "finger4").xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float) Math.PI / 2) * 1.4F * anim.limbSwingAmount;
        part(root(), "finger5").xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
