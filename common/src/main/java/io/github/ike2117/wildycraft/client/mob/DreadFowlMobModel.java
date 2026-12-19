package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelDreadFowl. */
public final class DreadFowlMobModel extends WildyMobModel {
    public DreadFowlMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -6.0F, -2.0F, 4, 6, 3),
                PartPose.offsetAndRotation(0.0F, 15, -4, 0, 0, 0));
        root.addOrReplaceChild("bill", CubeListBuilder.create().texOffs(14, 0).addBox(-2.0F, -4.0F, -4.0F, 4, 2, 2),
                PartPose.offsetAndRotation(0.0F, 15, -4, 0, 0, 0));
        root.addOrReplaceChild("chin", CubeListBuilder.create().texOffs(14, 4).addBox(-1.0F, -2.0F, -3.0F, 2, 2, 2),
                PartPose.offsetAndRotation(0.0F, 15, -4, 0, 0, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 9).addBox(-3.0F, -4.0F, -3.0F, 6, 8, 6),
                PartPose.offsetAndRotation(0.0F, 16, 0, 0, 0, 0));
        root.addOrReplaceChild("rightLeg", CubeListBuilder.create().texOffs(26, 0).addBox(-1.0F, 0.0F, -3.0F, 3, 5, 3),
                PartPose.offsetAndRotation(-2.0F, 19, 1, 0, 0, 0));
        root.addOrReplaceChild("leftLeg", CubeListBuilder.create().texOffs(26, 0).addBox(-1.0F, 0.0F, -3.0F, 3, 5, 3),
                PartPose.offsetAndRotation(1.0F, 19, 1, 0, 0, 0));
        root.addOrReplaceChild("rightWing", CubeListBuilder.create().texOffs(24, 13).addBox(0.0F, 0.0F, -3.0F, 1, 4, 6),
                PartPose.offsetAndRotation(-4.0F, 13, 0, 0, 0, 0));
        root.addOrReplaceChild("leftWing", CubeListBuilder.create().texOffs(24, 13).addBox(-1.0F, 0.0F, -3.0F, 1, 4, 6),
                PartPose.offsetAndRotation(4.0F, 13, 0, 0, 0, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart bill = part(root(), "bill");
        ModelPart chin = part(root(), "chin");
        ModelPart body = part(root(), "body");
        ModelPart rightLeg = part(root(), "rightLeg");
        ModelPart leftLeg = part(root(), "leftLeg");
        ModelPart rightWing = part(root(), "rightWing");
        ModelPart leftWing = part(root(), "leftWing");
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        bill.xRot = head.xRot;
        bill.yRot = head.yRot;
        chin.xRot = head.xRot;
        chin.yRot = head.yRot;
        body.xRot = ((float)Math.PI / 2F);
        rightLeg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftLeg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightWing.zRot = anim.customFloat;
        leftWing.zRot = -anim.customFloat;
    }
}
