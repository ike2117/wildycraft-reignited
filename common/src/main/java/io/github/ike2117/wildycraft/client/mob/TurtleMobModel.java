package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelTurtle. */
public final class TurtleMobModel extends WildyMobModel {
    public TurtleMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Shell1", CubeListBuilder.create().texOffs(0, 19).addBox(1F, 0F, 0F, 8, 2, 11),
                PartPose.offsetAndRotation(-5F, 19F, -6F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shell2", CubeListBuilder.create().texOffs(27, 20).addBox(0F, 0F, 0F, 6, 1, 9),
                PartPose.offsetAndRotation(-3F, 18F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("ShellBase1", CubeListBuilder.create().texOffs(8, 0).addBox(0F, 0F, 0F, 4, 1, 13),
                PartPose.offsetAndRotation(1F, 21F, -7F, 0F, 0F, 0F));
        root.addOrReplaceChild("ShellBase2", CubeListBuilder.create().texOffs(8, 0).addBox(0F, 0F, 0F, 4, 1, 13),
                PartPose.offsetAndRotation(-5F, 21F, -7F, 0F, 0F, 0F));
        root.addOrReplaceChild("Belly", CubeListBuilder.create().texOffs(30, 0).addBox(0F, 0F, 0F, 6, 1, 11),
                PartPose.offsetAndRotation(-3F, 22F, -6F, 0F, 0F, 0F));
        root.addOrReplaceChild("BellySide1", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 1, 1, 9),
                PartPose.offsetAndRotation(3F, 22F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("BellySide2", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 1, 1, 9),
                PartPose.offsetAndRotation(-4F, 22F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Neck", CubeListBuilder.create().texOffs(0, 0).addBox(0F, 0F, 0F, 2, 1, 2),
                PartPose.offsetAndRotation(1F, 21F, -6F, 0.3717861F, 3.141593F, 0F));
        root.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(0, 3).addBox(-1F, -2F, -2F, 2, 2, 2),
                PartPose.offsetAndRotation(0F, 21F, -8F, 0F, 0F, 0F));
        root.addOrReplaceChild("FrontLeg2", CubeListBuilder.create().texOffs(11, 0).addBox(0F, 0F, 0F, 1, 2, 1),
                PartPose.offsetAndRotation(3F, 22F, -6F, 0F, 0F, 0F));
        root.addOrReplaceChild("FrontLeg1", CubeListBuilder.create().texOffs(11, 0).addBox(0F, 0F, 0F, 1, 2, 1),
                PartPose.offsetAndRotation(-4F, 22F, -6F, 0F, 0F, 0F));
        root.addOrReplaceChild("BackLeg2", CubeListBuilder.create().texOffs(11, 0).addBox(0F, 0F, 0F, 1, 2, 1),
                PartPose.offsetAndRotation(3F, 22F, 4F, 0F, 0F, 0F));
        root.addOrReplaceChild("BackLeg1", CubeListBuilder.create().texOffs(11, 0).addBox(0F, 0F, 0F, 1, 2, 1),
                PartPose.offsetAndRotation(-4F, 22F, 4F, 0F, 0F, 0F));
        root.addOrReplaceChild("Tail", CubeListBuilder.create().texOffs(11, 3).addBox(0F, 0F, 0F, 2, 1, 3),
                PartPose.offsetAndRotation(1F, 22F, 8F, 0.3717861F, 3.141593F, 0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart Head = part(root(), "Head");
        ModelPart FrontLeg2 = part(root(), "FrontLeg2");
        ModelPart FrontLeg1 = part(root(), "FrontLeg1");
        ModelPart BackLeg2 = part(root(), "BackLeg2");
        ModelPart BackLeg1 = part(root(), "BackLeg1");
        Head.xRot = anim.headPitch / (180F / (float)Math.PI);
        Head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        FrontLeg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        FrontLeg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        BackLeg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        BackLeg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
