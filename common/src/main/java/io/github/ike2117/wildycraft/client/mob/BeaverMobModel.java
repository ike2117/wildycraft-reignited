package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelBeaver. */
public final class BeaverMobModel extends WildyMobModel {
    public BeaverMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("teeth", CubeListBuilder.create().texOffs(6, 12).addBox(-1F, 4F, -8F, 2, 1, 0),
                PartPose.offsetAndRotation(0F, 14F, -6F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(53, 25).addBox(-3F, -1F, 0F, 6, 2, 12),
                PartPose.offsetAndRotation(0F, 17F, 9F, -0.418879F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(14, 0).addBox(-4F, -4F, -8F, 8, 8, 8),
                PartPose.offsetAndRotation(0F, 14F, -6F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(13, 21).addBox(-5F, -10F, -7F, 10, 16, 8),
                PartPose.offsetAndRotation(0F, 13F, 3F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(22, 47).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(-3F, 18F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(22, 47).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(3F, 18F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(22, 47).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(-3F, 18F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(22, 47).addBox(-2F, 0F, -2F, 4, 6, 4),
                PartPose.offsetAndRotation(3F, 18F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_hind_foot", CubeListBuilder.create().texOffs(21, 60).addBox(-1F, 5F, -4F, 4, 1, 6),
                PartPose.offsetAndRotation(-4F, 18F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("left_hind_foot", CubeListBuilder.create().texOffs(21, 60).addBox(-2F, 5F, -4F, 4, 1, 6),
                PartPose.offsetAndRotation(3F, 18F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(21, 60).addBox(-2F, 5F, -4F, 4, 1, 6),
                PartPose.offsetAndRotation(-3F, 18F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(21, 60).addBox(-2F, 5F, -4F, 4, 1, 6),
                PartPose.offsetAndRotation(3F, 18F, -5F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart teeth = part(root(), "teeth");
        ModelPart head = part(root(), "head");
        ModelPart leg1 = part(root(), "leg1");
        ModelPart leg2 = part(root(), "leg2");
        ModelPart leg3 = part(root(), "leg3");
        ModelPart leg4 = part(root(), "leg4");
        ModelPart right_hind_foot = part(root(), "right_hind_foot");
        ModelPart left_hind_foot = part(root(), "left_hind_foot");
        ModelPart right_foot = part(root(), "right_foot");
        ModelPart left_foot = part(root(), "left_foot");
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        leg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg3.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        teeth.xRot = head.xRot;
        teeth.yRot = head.yRot;
        right_hind_foot.xRot = leg1.xRot;
        left_hind_foot.xRot = leg2.xRot;
        right_foot.xRot = leg3.xRot;
        left_foot.xRot = leg4.xRot;
    }
}
