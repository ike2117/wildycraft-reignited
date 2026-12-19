package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelAbyssalDemon. */
public final class AbyssalDemonMobModel extends WildyMobModel {
    public AbyssalDemonMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(15, 0).addBox(-4F, -7F, -2F, 6, 5, 9),
                PartPose.offsetAndRotation(-1F, 5F, 0F, 0F, 3.141593F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(29, 46).addBox(-4F, 0F, -2F, 8, 5, 9),
                PartPose.offsetAndRotation(0F, 13F, -3F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(19, 47).addBox(1F, -1F, -6F, 2, 10, 2),
                PartPose.offsetAndRotation(0F, 13F, -3F, 2.408554F, -2.548181F, 0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(19, 47).addBox(0F, -1F, 4F, 2, 10, 2),
                PartPose.offsetAndRotation(0F, 13F, -3F, -2.408554F, -0.9075712F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(19, 47).addBox(1.5F, 1F, -8F, 2, 10, 2),
                PartPose.offsetAndRotation(0F, 13F, -3F, 2.408554F, -0.8552113F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(19, 47).addBox(-1F, 1F, -8F, 2, 10, 2),
                PartPose.offsetAndRotation(0F, 13F, -3F, 2.408554F, 0.5585054F, 0F));
        root.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(24, 26).addBox(-2F, -8F, 0F, 4, 8, 5),
                PartPose.offsetAndRotation(0F, 13F, -3F, 0F, 0F, 0F));
        root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(27, 18).addBox(0F, -3F, -2F, 2, 2, 3),
                PartPose.offsetAndRotation(-1F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("back_of_head", CubeListBuilder.create().texOffs(46, 0).addBox(-2F, -7F, 2F, 6, 1, 3),
                PartPose.offsetAndRotation(-1F, 5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("segment_1", CubeListBuilder.create().texOffs(9, 47).addBox(-0.7F, 0F, -1F, 2, 12, 2),
                PartPose.offsetAndRotation(-8F, 10F, 7F, 0F, -0.8552113F, 0F));
        root.addOrReplaceChild("segment_2", CubeListBuilder.create().texOffs(9, 47).addBox(-1F, 0F, 0F, 2, 12, 2),
                PartPose.offsetAndRotation(6.4F, 10F, 7F, 0F, 0.5235988F, 0F));
        root.addOrReplaceChild("Segment_3", CubeListBuilder.create().texOffs(9, 47).addBox(-1F, 0F, 0F, 2, 12, 2),
                PartPose.offsetAndRotation(-8F, 10F, -11F, 0F, 0.6457718F, 0F));
        root.addOrReplaceChild("segment_4", CubeListBuilder.create().texOffs(9, 47).addBox(0F, 0F, -1F, 2, 12, 2),
                PartPose.offsetAndRotation(8F, 10F, -8F, 0F, 0.5934119F, 0F));
        root.addOrReplaceChild("foot_3", CubeListBuilder.create().texOffs(3, 49).addBox(0F, 12F, -1.5F, 0, 2, 1),
                PartPose.offsetAndRotation(-8F, 10F, -11F, 0F, -2.600541F, 0F));
        root.addOrReplaceChild("foot_4", CubeListBuilder.create().texOffs(3, 49).addBox(0F, 12F, 0.5F, 0, 2, 1),
                PartPose.offsetAndRotation(8F, 10F, -8F, 0F, 2.129302F, 0F));
        root.addOrReplaceChild("arm_1", CubeListBuilder.create().texOffs(15, 28).addBox(0F, 0F, 0F, 1, 8, 1),
                PartPose.offsetAndRotation(2F, 8F, -1F, 0F, 0F, -1.570796F));
        root.addOrReplaceChild("arm_2", CubeListBuilder.create().texOffs(15, 28).addBox(0F, 0F, 0F, 1, 8, 1),
                PartPose.offsetAndRotation(-1F, 7F, -1F, 0F, 0F, 1.570796F));
        root.addOrReplaceChild("foot_1", CubeListBuilder.create().texOffs(3, 49).addBox(0.3F, 12F, -0.5F, 0, 2, 1),
                PartPose.offsetAndRotation(-8F, 10F, 7F, 0F, -0.837758F, 0F));
        root.addOrReplaceChild("foot2", CubeListBuilder.create().texOffs(3, 49).addBox(0F, 12F, 0F, 0, 2, 1),
                PartPose.offsetAndRotation(6.4F, 10F, 7F, 0F, 0.4537856F, 0F));
        root.addOrReplaceChild("hand_1", CubeListBuilder.create().texOffs(8, 31).addBox(7F, 0F, -1F, 1, 2, 1),
                PartPose.offsetAndRotation(2F, 8.1F, -1F, -1.570796F, 0F, 0F));
        root.addOrReplaceChild("Hand_2", CubeListBuilder.create().texOffs(8, 31).addBox(-8F, 0F, 0.1F, 1, 2, 1),
                PartPose.offsetAndRotation(-1F, 7F, -1F, -1.570796F, 0F, 0F));
        root.addOrReplaceChild("claw_1", CubeListBuilder.create().texOffs(2, 31).addBox(7.5F, 2F, -0.9F, 0, 1, 1),
                PartPose.offsetAndRotation(2F, 8F, -1F, -1.570796F, 0F, 0F));
        root.addOrReplaceChild("claw_2", CubeListBuilder.create().texOffs(2, 31).addBox(-7.5F, 2F, 0.1F, 0, 1, 1),
                PartPose.offsetAndRotation(-1F, 7F, -1F, -1.570796F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart back_of_head = part(root(), "back_of_head");
        head.yRot = -3.1415926F + anim.netHeadYaw / (180F / (float)Math.PI);
        head.xRot = -anim.headPitch / (180F / (float)Math.PI);
        back_of_head.yRot = 3.1415926F + head.yRot;
        back_of_head.xRot = -head.xRot;
    }
}
