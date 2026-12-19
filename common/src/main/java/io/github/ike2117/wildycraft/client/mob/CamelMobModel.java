package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelCamel. */
public final class CamelMobModel extends WildyMobModel {
    public CamelMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(26, 29).addBox(-4F, -4F, 0F, 8, 7, 10),
                PartPose.offsetAndRotation(0F, -8F, -18F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(1, 0).addBox(-6F, -10F, -7F, 12, 18, 10),
                PartPose.offsetAndRotation(0F, 5F, 2F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(25, 47).addBox(-3F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(-3F, 12F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(25, 47).addBox(-1F, 0F, -2F, 4, 12, 4),
                PartPose.offsetAndRotation(3F, 12F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(25, 47).addBox(-3F, 0F, -3F, 4, 12, 4),
                PartPose.offsetAndRotation(-3F, 12F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(25, 47).addBox(-1F, 0F, -3F, 4, 12, 4),
                PartPose.offsetAndRotation(3F, 12F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Neck", CubeListBuilder.create().texOffs(1, 44).addBox(0F, 0F, 0F, 6, 14, 5),
                PartPose.offsetAndRotation(-3F, -8F, -13F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(10, 34).addBox(0F, 0F, 0F, 4, 3, 3),
                PartPose.offsetAndRotation(-2F, -8F, -21F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(55, 23).addBox(0F, 0F, 0F, 1, 2, 2),
                PartPose.offsetAndRotation(-4F, -14F, -10F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape3", CubeListBuilder.create().texOffs(55, 23).addBox(0F, 0F, 0F, 1, 2, 2),
                PartPose.offsetAndRotation(3F, -14F, -10F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape4", CubeListBuilder.create().texOffs(43, 48).addBox(0F, 0F, 0F, 5, 7, 5),
                PartPose.offsetAndRotation(-2.5F, -5F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape5", CubeListBuilder.create().texOffs(43, 48).addBox(0F, 0F, 0F, 5, 7, 5),
                PartPose.offsetAndRotation(-2.5F, -5F, 3F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart leg1 = part(root(), "leg1");
        ModelPart leg2 = part(root(), "leg2");
        ModelPart leg3 = part(root(), "leg3");
        ModelPart leg4 = part(root(), "leg4");
        leg1.xRot = leg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg2.xRot = leg3.xRot = -leg1.xRot;
    }
}
