package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelUntouchable. */
public final class UntouchableMobModel extends WildyMobModel {
    public UntouchableMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("ring", CubeListBuilder.create().texOffs(59, 88).addBox(-16F, 15F, -16F, 32, 4, 32),
                PartPose.offsetAndRotation(0F, 5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(76, 52).addBox(-11.5F, 8F, -11.5F, 23, 10, 23),
                PartPose.offsetAndRotation(0F, 5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(90, 11).addBox(-8.5F, -8F, -8.5F, 17, 19, 17),
                PartPose.offsetAndRotation(0F, 5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightarm1", CubeListBuilder.create().texOffs(175, 42).addBox(-14F, -4.5F, -4.5F, 14, 9, 9),
                PartPose.offsetAndRotation(-8F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightarm2", CubeListBuilder.create().texOffs(175, 65).addBox(-13F, -4F, -14F, 8, 8, 10),
                PartPose.offsetAndRotation(-8F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("righthand", CubeListBuilder.create().texOffs(209, 89).addBox(-13.5F, -6F, -22F, 9, 12, 9),
                PartPose.offsetAndRotation(-8F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftarm1", CubeListBuilder.create().texOffs(175, 42).addBox(0F, -4.5F, -4.5F, 14, 9, 9),
                PartPose.offsetAndRotation(8F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lefttarm2", CubeListBuilder.create().texOffs(175, 65).addBox(5F, -4F, -14F, 8, 8, 10),
                PartPose.offsetAndRotation(8F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lefthand", CubeListBuilder.create().texOffs(209, 89).addBox(4.5F, -6F, -22F, 9, 12, 9),
                PartPose.offsetAndRotation(8F, 2F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(168, 4).addBox(-4.5F, -8F, -10F, 9, 8, 19),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("clasp", CubeListBuilder.create().texOffs(30, 43).addBox(-3.5F, -5F, -10F, 7, 6, 2),
                PartPose.offsetAndRotation(0F, 5F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("loop1", CubeListBuilder.create().texOffs(11, 56).addBox(-4F, -12F, -9.4F, 3, 21, 19),
                PartPose.offsetAndRotation(0F, 5F, 0F, 0F, 0F, 0.9773844F));
        root.addOrReplaceChild("loop2", CubeListBuilder.create().texOffs(11, 56).addBox(1F, -12F, -9.4F, 3, 21, 19),
                PartPose.offsetAndRotation(0F, 5F, 0F, 0F, 0F, -0.9773844F));
        root.addOrReplaceChild("spike1", CubeListBuilder.create().texOffs(21, 22).addBox(-1.5F, -12F, -4F, 3, 4, 3),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("spike2", CubeListBuilder.create().texOffs(51, 22).addBox(-1.5F, -11.5F, 1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("spike3", CubeListBuilder.create().texOffs(21, 6).addBox(-1F, -10F, -8F, 2, 3, 2),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("spike4", CubeListBuilder.create().texOffs(45, 6).addBox(-1F, -9F, 6F, 2, 3, 2),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
    }
}
