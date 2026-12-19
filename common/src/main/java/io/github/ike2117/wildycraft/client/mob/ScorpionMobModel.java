package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelScorpion. */
public final class ScorpionMobModel extends WildyMobModel {
    public ScorpionMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Clawarm1", CubeListBuilder.create().texOffs(1, 49).addBox(0F, 0F, 0F, 9, 2, 2),
                PartPose.offsetAndRotation(11F, 16.1F, -6F, 0.0349066F, 1.745329F, -0.0698132F));
        root.addOrReplaceChild("Clawarm2", CubeListBuilder.create().texOffs(1, 49).addBox(0F, 0F, 0F, 9, 2, 2),
                PartPose.offsetAndRotation(-14F, 15.26667F, -6F, 0.0174533F, 1.623156F, 0F));
        root.addOrReplaceChild("tailsegment1", CubeListBuilder.create().texOffs(27, 10).addBox(0F, -2F, -2F, 14, 3, 4),
                PartPose.offsetAndRotation(0F, 18F, 14F, -0.0872665F, 1.361357F, -2.216568F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(30, 3).addBox(0F, 0F, 0F, 14, 3, 2),
                PartPose.offsetAndRotation(-0.4666667F, 9.666667F, 21F, 0.0698132F, -1.64061F, -2.478368F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(38, 41).addBox(0F, 0F, 0F, 10, 2, 2),
                PartPose.offsetAndRotation(-2F, 0F, 11F, 0F, 1.466077F, 0.6457718F));
        root.addOrReplaceChild("Shape3", CubeListBuilder.create().texOffs(39, 35).addBox(0F, 0F, 0F, 2, 3, 1),
                PartPose.offsetAndRotation(-1F, 6F, 3F, 0.0872665F, 0F, 0F));
        root.addOrReplaceChild("Shape4", CubeListBuilder.create().texOffs(39, 29).addBox(0F, 0F, 1F, 2, 3, 1),
                PartPose.offsetAndRotation(-1F, 7F, 1F, 0.1047198F, 0F, 0F));
        root.addOrReplaceChild("Shape5", CubeListBuilder.create().texOffs(39, 24).addBox(0F, 0F, 0F, 2, 2, 1),
                PartPose.offsetAndRotation(-1F, 8F, 1F, 0.122173F, 0F, 0F));
        root.addOrReplaceChild("Shape6", CubeListBuilder.create().texOffs(41, 19).addBox(0F, 0F, 0F, 0, 2, 1),
                PartPose.offsetAndRotation(0F, 7.4F, 0F, 0.5585054F, 0.0349066F, 0F));
        root.addOrReplaceChild("Shape7", CubeListBuilder.create().texOffs(47, 19).addBox(0F, 0F, 0F, 1, 2, 7),
                PartPose.offsetAndRotation(-13F, 14F, -14F, 0.1570796F, 3.01942F, 0F));
        root.addOrReplaceChild("Shape8", CubeListBuilder.create().texOffs(47, 19).addBox(0F, 0F, 0F, 1, 2, 7),
                PartPose.offsetAndRotation(11.13333F, 14F, -14F, 0.1570796F, 3.152065F, 0F));
        root.addOrReplaceChild("Shape9", CubeListBuilder.create().texOffs(47, 19).addBox(0F, 0F, 0F, 1, 2, 7),
                PartPose.offsetAndRotation(11F, 15F, -14F, -0.1570796F, 3.141593F, 0F));
        root.addOrReplaceChild("Shape10", CubeListBuilder.create().texOffs(47, 19).addBox(0F, 0F, 0F, 1, 2, 7),
                PartPose.offsetAndRotation(-13F, 15F, -14F, -0.2443461F, -3.152065F, 0F));
        root.addOrReplaceChild("spiderHead", CubeListBuilder.create().texOffs(32, 48).addBox(-4F, -4F, -8F, 8, 8, 8),
                PartPose.offsetAndRotation(0F, 20F, -3F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(0, 0).addBox(-3F, -3F, -3F, 6, 6, 6),
                PartPose.offsetAndRotation(0F, 20F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("RearEnd", CubeListBuilder.create().texOffs(0, 28).addBox(-5F, -4F, -6F, 6, 6, 12),
                PartPose.offsetAndRotation(2F, 21F, 9F, 0F, 0F, 0F));
        root.addOrReplaceChild("spiderLeg8", CubeListBuilder.create().texOffs(1, 57).addBox(0F, -1F, -1F, 11, 2, 2),
                PartPose.offsetAndRotation(4F, 19F, -2F, 0F, 0.5585054F, -0.2094395F));
        root.addOrReplaceChild("spiderLeg6", CubeListBuilder.create().texOffs(1, 19).addBox(-1F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(4F, 20F, 0F, 0F, 0.2792527F, 0.1919862F));
        root.addOrReplaceChild("spiderLeg4", CubeListBuilder.create().texOffs(1, 19).addBox(-1F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(4F, 20F, 4F, 0F, -0.2617994F, 0.1919862F));
        root.addOrReplaceChild("spiderLeg2", CubeListBuilder.create().texOffs(1, 19).addBox(-1F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(4F, 20F, 8F, 0F, -0.5759587F, 0.1919862F));
        root.addOrReplaceChild("spiderLeg7", CubeListBuilder.create().texOffs(1, 57).addBox(-15F, -1F, -1F, 11, 2, 2),
                PartPose.offsetAndRotation(0F, 19F, -1F, 0.0174533F, -0.4014257F, 0.1745329F));
        root.addOrReplaceChild("spiderLeg5", CubeListBuilder.create().texOffs(1, 19).addBox(-15F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(-4F, 20F, 0F, 0F, -0.2792527F, -0.1919862F));
        root.addOrReplaceChild("spiderLeg3", CubeListBuilder.create().texOffs(1, 19).addBox(-15F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(-4F, 20F, 4F, 0F, 0.0698132F, -0.1919862F));
        root.addOrReplaceChild("spiderLeg1", CubeListBuilder.create().texOffs(1, 19).addBox(-15F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(-4F, 20F, 8F, 0F, 0.5759587F, -0.1919862F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "spiderHead");
        head.yRot = (float) Math.toRadians(anim.netHeadYaw);
        head.xRot = (float) Math.toRadians(anim.headPitch);
        for (int pair = 0; pair < 4; pair++) {
            ModelPart left = part(root(), "spiderLeg" + (2 * pair + 1));
            ModelPart right = part(root(), "spiderLeg" + (2 * pair + 2));
            float phase = switch (pair) {
                case 1 -> (float) Math.PI;
                case 2 -> (float) Math.PI / 2;
                case 3 -> (float) Math.PI * 1.5F;
                default -> 0;
            };
            float swing = anim.limbSwing * 0.6662F;
            float spread = (pair == 0 || pair == 3 ? 0.7853982F : 0.58119464F);
            float offset = (pair < 2 ? 2 - pair : 1 - pair) * 0.3926991F;
            left.yRot = offset - (float) Math.cos(swing * 2 + phase) * 0.4F * anim.limbSwingAmount;
            left.zRot = -spread + Math.abs((float) Math.sin(swing + phase)) * 0.4F * anim.limbSwingAmount;
            right.yRot = -left.yRot;
            right.zRot = -left.zRot;
        }
    }
}
