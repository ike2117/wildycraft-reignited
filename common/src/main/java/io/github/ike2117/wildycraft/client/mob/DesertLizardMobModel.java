package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelDesertLizard. */
public final class DesertLizardMobModel extends WildyMobModel {
    public DesertLizardMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 0).addBox(-6F, -4F, -10F, 12, 8, 20),
                PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition tail1 = root.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(64, 15).addBox(-4F, -3F, 0F, 8, 6, 7),
                PartPose.offsetAndRotation(0.0F, 17.0F, 10.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(93, 49).addBox(-4F, -4F, -2F, 8, 6, 2),
                PartPose.offsetAndRotation(0.0F, 18.0F, -10.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(23, 46).addBox(-5F, -5F, -9.5F, 10, 7, 8),
                PartPose.offsetAndRotation(0.0F, 18.0F, -10.0F, 0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("snout1", CubeListBuilder.create().texOffs(61, 47).addBox(-3.5F, -2F, -17F, 7, 4, 8),
                PartPose.offsetAndRotation(0.0F, 18.0F, -10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(64, 0).addBox(-3.5F, -3F, 0F, 7, 5, 10),
                PartPose.offsetAndRotation(0.0F, 1.0F, 7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(0, 28).addBox(-2.5F, -2F, 0F, 5, 4, 11),
                PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F));
        tail3.addOrReplaceChild("tail4", CubeListBuilder.create().texOffs(0, 43).addBox(-1.5F, -1.5F, 0F, 3, 3, 7),
                PartPose.offsetAndRotation(0.0F, 0.5F, 11.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightarmJoint = root.addOrReplaceChild("rightarmJoint", CubeListBuilder.create(),
                PartPose.offset(-6.0F, 18.0F, -6.0F));
        rightarmJoint.addOrReplaceChild("rightarm1", CubeListBuilder.create().texOffs(32, 28).addBox(-2F, -2F, -2F, 4, 4, 11),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.1540847F, -1.799961F, 0.0F));
        rightarmJoint.addOrReplaceChild("rightarm2", CubeListBuilder.create().texOffs(62, 28).addBox(-1.5F, -1.5F, -7F, 3, 3, 7),
                PartPose.offsetAndRotation(-8.0F, 1.5F, -1.5F, 0.5576792F, 0.3346075F, 0.0F));
        rightarmJoint.addOrReplaceChild("righthand", CubeListBuilder.create().texOffs(98, 7).addBox(-3F, -1F, -5F, 6, 2, 5),
                PartPose.offsetAndRotation(-10.0F, 5.0F, -5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftarmJoint = root.addOrReplaceChild("leftarmJoint", CubeListBuilder.create(),
                PartPose.offset(6.0F, 18.0F, -6.0F));
        leftarmJoint.addOrReplaceChild("leftarm1", CubeListBuilder.create().texOffs(32, 28).addBox(-2F, -2F, -2F, 4, 4, 11),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.1540847F, 1.799961F, 0.0F));
        leftarmJoint.addOrReplaceChild("leftarm2", CubeListBuilder.create().texOffs(62, 28).addBox(-1.5F, -1.5F, -7F, 3, 3, 7),
                PartPose.offsetAndRotation(8.0F, 1.5F, -1.5F, 0.5576792F, -0.3346075F, 0.0F));
        leftarmJoint.addOrReplaceChild("lefthand", CubeListBuilder.create().texOffs(98, 0).addBox(-3F, -1F, -5F, 6, 2, 5),
                PartPose.offsetAndRotation(10.0F, 5.0F, -5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftlegJoint = root.addOrReplaceChild("leftlegJoint", CubeListBuilder.create(),
                PartPose.offset(5.0F, 18.0F, 10.0F));
        leftlegJoint.addOrReplaceChild("leftleg1", CubeListBuilder.create().texOffs(32, 28).addBox(-2F, -2F, -2F, 4, 4, 11),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.1540847F, 0.9076745F, 0.0F));
        leftlegJoint.addOrReplaceChild("leftleg2", CubeListBuilder.create().texOffs(62, 28).addBox(-1.5F, -1.5F, -7F, 3, 3, 7),
                PartPose.offsetAndRotation(6.0F, 1.0F, 5.0F, 0.5576792F, -2.082002F, 0.0F));
        leftlegJoint.addOrReplaceChild("leftfoot", CubeListBuilder.create().texOffs(98, 14).addBox(-2F, -1F, -3F, 5, 2, 6),
                PartPose.offsetAndRotation(11.0F, 5.0F, 8.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightlegJoint = root.addOrReplaceChild("rightlegJoint", CubeListBuilder.create(),
                PartPose.offset(-5.0F, 18.0F, 10.0F));
        rightlegJoint.addOrReplaceChild("rightleg1", CubeListBuilder.create().texOffs(32, 28).addBox(-2F, -2F, -2F, 4, 4, 11),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.1540847F, -0.9076759F, 0.0F));
        rightlegJoint.addOrReplaceChild("rightleg2", CubeListBuilder.create().texOffs(62, 28).addBox(-1.5F, -1.5F, -7F, 3, 3, 7),
                PartPose.offsetAndRotation(-6.0F, 1.0F, 5.0F, 0.5576792F, 2.082002F, 0.0F));
        rightlegJoint.addOrReplaceChild("rightoot", CubeListBuilder.create().texOffs(98, 21).addBox(-3F, -1F, -3F, 5, 2, 6),
                PartPose.offsetAndRotation(-11.0F, 5.0F, 8.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        float sway = (float) Math.cos(anim.limbSwing * 0.2662F) * 0.4F * anim.limbSwingAmount;
        ModelPart tail = root();
        for (int i = 1; i <= 4; i++) {
            tail = part(tail, "tail" + i);
            tail.yRot = sway;
        }
        float stride = (float) Math.cos(anim.limbSwing * 0.4662F) * 1.4F * anim.limbSwingAmount;
        part(root(), "leftarmJoint").yRot = part(root(), "rightarmJoint").yRot = -stride;
        part(root(), "leftlegJoint").yRot = part(root(), "rightlegJoint").yRot = stride;
    }
}
