package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelADoubt. */
public final class ADoubtMobModel extends WildyMobModel {
    public ADoubtMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(41, 1).addBox(-3F, -6F, -3.5F, 6, 6, 7),
                PartPose.offsetAndRotation(0F, 4F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(41, 17).addBox(-4F, 0F, 0F, 8, 10, 2),
                PartPose.offsetAndRotation(0F, 4F, 0F, 0.0349066F, 0F, 0F));
        root.addOrReplaceChild("rightarm1", CubeListBuilder.create().texOffs(91, 16).addBox(-1F, 0F, -1F, 2, 7, 2),
                PartPose.offsetAndRotation(-2.5F, 3F, 0F, 0F, 0F, 1.22173F));
        root.addOrReplaceChild("leftarm1", CubeListBuilder.create().texOffs(91, 16).addBox(-1F, 0F, -1F, 2, 7, 2),
                PartPose.offsetAndRotation(2.5F, 3F, 0F, 0F, 0F, -1.22173F));
        root.addOrReplaceChild("mouth", CubeListBuilder.create().texOffs(66, 20).addBox(-4.5F, -8F, -1F, 9, 8, 2),
                PartPose.offsetAndRotation(0F, 9.5F, 1F, 1.151917F, 0F, 0F));
        root.addOrReplaceChild("body2", CubeListBuilder.create().texOffs(41, 32).addBox(-4F, 5F, -2F, 8, 5, 2),
                PartPose.offsetAndRotation(0F, 4F, 0F, 0.0349066F, 0F, 0F));
        root.addOrReplaceChild("rightarm2", CubeListBuilder.create().texOffs(102, 16).addBox(-7F, 1.9F, -1.5F, 3, 8, 3),
                PartPose.offsetAndRotation(-2.5F, 3F, 0F, 0F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftarm2", CubeListBuilder.create().texOffs(102, 16).addBox(4F, 1.9F, -1.5F, 3, 8, 3),
                PartPose.offsetAndRotation(2.5F, 3F, 0F, 0F, 0F, -0.0523599F));
        root.addOrReplaceChild("rightclaw2", CubeListBuilder.create().texOffs(117, 16).addBox(-7F, 9.9F, -1.5F, 1, 5, 1),
                PartPose.offsetAndRotation(-2.5F, 3F, 0F, 0F, 0F, 0.0523599F));
        root.addOrReplaceChild("rightclaw1", CubeListBuilder.create().texOffs(117, 16).addBox(-7F, 9.9F, 0.5F, 1, 5, 1),
                PartPose.offsetAndRotation(-2.5F, 3F, 0F, 0F, 0F, 0.0523599F));
        root.addOrReplaceChild("rightclaw3", CubeListBuilder.create().texOffs(123, 16).addBox(-6.7F, 8F, 3.5F, 1, 3, 0),
                PartPose.offsetAndRotation(-2.5F, 3F, 0F, -0.5585054F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftclaw1", CubeListBuilder.create().texOffs(117, 16).addBox(6F, 9.9F, 0.5F, 1, 5, 1),
                PartPose.offsetAndRotation(2.5F, 3F, 0F, 0F, 0F, -0.0523599F));
        root.addOrReplaceChild("leftclaw2", CubeListBuilder.create().texOffs(117, 16).addBox(6F, 9.9F, -1.5F, 1, 5, 1),
                PartPose.offsetAndRotation(2.5F, 3F, 0F, 0F, 0F, -0.0523599F));
        root.addOrReplaceChild("leftclaw3", CubeListBuilder.create().texOffs(123, 16).addBox(5.7F, 8F, 3.5F, 1, 3, 0),
                PartPose.offsetAndRotation(2.5F, 3F, 0F, -0.5585054F, 0F, -0.0523599F));
        root.addOrReplaceChild("rightfang", CubeListBuilder.create().texOffs(117, 16).addBox(-3F, -9.5F, -5.4F, 1, 5, 1),
                PartPose.offsetAndRotation(0F, 9.5F, 1F, 0.2094395F, 0F, 0F));
        root.addOrReplaceChild("leftfang", CubeListBuilder.create().texOffs(117, 16).addBox(2F, -9.5F, -5.4F, 1, 5, 1),
                PartPose.offsetAndRotation(0F, 9.5F, 1F, 0.2094395F, 0F, 0F));
        root.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(44, 41).addBox(-3.5F, 0F, -2F, 7, 7, 4),
                PartPose.offsetAndRotation(0F, 13.5F, 0.4F, -0.1396263F, 0F, 0F));
        PartDefinition tail2Pivot = root.addOrReplaceChild("tail2Pivot", CubeListBuilder.create(),
                PartPose.offset(0F, 17.5F, -0.3F));
        tail2Pivot.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(44, 41).addBox(-3.5F, -0.5F, -3.5F, 7, 7, 4),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.01229F, 0F, 0F));
        PartDefinition tail3Pivot = tail2Pivot.addOrReplaceChild("tail3Pivot", CubeListBuilder.create(),
                PartPose.offset(0F, 5F, 3.6F));
        tail3Pivot.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(68, 41).addBox(-3F, 0F, -1.5F, 6, 9, 3),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.5708F, 0F, 0F));
        tail3Pivot.addOrReplaceChild("tail4", CubeListBuilder.create().texOffs(90, 41).addBox(-2F, 0F, -1F, 4, 8, 2),
                PartPose.offsetAndRotation(0F, 0.5F, 8.7F, 1.5708F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart tail2Pivot = part(root(), "tail2Pivot");
        ModelPart tail3Pivot = part(tail2Pivot, "tail3Pivot");
        ModelPart rightarm2 = part(root(), "rightarm2");
        ModelPart leftarm2 = part(root(), "leftarm2");
        ModelPart rightclaw2 = part(root(), "rightclaw2");
        ModelPart rightclaw1 = part(root(), "rightclaw1");
        ModelPart rightclaw3 = part(root(), "rightclaw3");
        ModelPart leftclaw1 = part(root(), "leftclaw1");
        ModelPart leftclaw2 = part(root(), "leftclaw2");
        ModelPart leftclaw3 = part(root(), "leftclaw3");
        rightarm2.xRot = (float) Math.cos(anim.limbSwing* 0.6662F + (float)Math.PI) * 2.0F * anim.limbSwingAmount * 0.5F;
        leftarm2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 2.0F * anim.limbSwingAmount * 0.5F;
        rightclaw1.xRot = rightarm2.xRot;
        rightclaw2.xRot = rightarm2.xRot;
        rightclaw3.xRot = -0.5585054F + rightarm2.xRot;
        leftclaw1.xRot = leftarm2.xRot;
        leftclaw2.xRot = leftarm2.xRot;
        leftclaw3.xRot = -0.5585054F + leftarm2.xRot;
        tail2Pivot.yRot = (float)Math.cos(anim.limbSwing * 0.6662F) * 0.6F * anim.limbSwingAmount;
        tail3Pivot.yRot = (float)Math.cos(anim.limbSwing * 0.6662F + 1) * 0.9F * anim.limbSwingAmount;
        part(tail3Pivot, "tail4").yRot = (float)Math.cos(anim.limbSwing * 0.6662F + 2) * 1.4F * anim.limbSwingAmount;
    }
}
