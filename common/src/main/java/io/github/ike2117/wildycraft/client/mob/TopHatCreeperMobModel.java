package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelTopHatCreeper. */
public final class TopHatCreeperMobModel extends WildyMobModel {
    public TopHatCreeperMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 15).addBox(-4F, -8F, -4F, 8, 8, 8),
                PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(12, 6).addBox(-4F, 0F, -2F, 8, 12, 4),
                PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(0, 0).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(-2F, 18F, -4F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(0, 0).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(2F, 18F, -4F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(-4F, 18F, 4F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(0, 0).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(2F, 18F, 4F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(0, 22).addBox(-5F, -9F, -5F, 10, 1, 10),
                PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(36, 0).addBox(-3F, -12F, -4F, 6, 3, 8),
                PartPose.offsetAndRotation(0F, 6F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart leg3 = part(root(), "leg3");
        ModelPart leg4 = part(root(), "leg4");
        ModelPart leg1 = part(root(), "leg1");
        ModelPart leg2 = part(root(), "leg2");
        ModelPart Shape1 = part(root(), "Shape1");
        ModelPart Shape2 = part(root(), "Shape2");
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        Shape1.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        Shape1.xRot = anim.headPitch / (180F / (float)Math.PI);
        Shape2.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        Shape2.xRot = anim.headPitch / (180F / (float)Math.PI);
        leg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg3.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
