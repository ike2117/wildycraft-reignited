package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelUnicorn. */
public final class UnicornMobModel extends WildyMobModel {
    public UnicornMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Horn", CubeListBuilder.create().texOffs(110, 0).addBox(-0.4666667F, -12F, -7F, 1, 5, 1),
                PartPose.offsetAndRotation(0F, 7F, -11F, 0.4537856F, 0F, 0F));
        root.addOrReplaceChild("Mane", CubeListBuilder.create().texOffs(120, 16).addBox(-1F, -4F, -7F, 2, 4, 15),
                PartPose.offsetAndRotation(0F, 7F, -11F, -0.6283185F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(31, 0).addBox(-0.5F, 0F, 0F, 1, 1, 4),
                PartPose.offsetAndRotation(0F, 7.5F, 10F, -1.047198F, 0F, 0F));
        root.addOrReplaceChild("TailHair", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1F, 2F, 3, 3, 7),
                PartPose.offsetAndRotation(0F, 7.5F, 10F, -1.047198F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(53, 4).addBox(-5F, -10F, -9F, 8, 21, 9),
                PartPose.offsetAndRotation(1F, 7F, -1F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0F, -2F, 3, 12, 4),
                PartPose.offsetAndRotation(-3F, 12F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0F, -2F, 3, 12, 4),
                PartPose.offsetAndRotation(3F, 12F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0F, -2F, 3, 12, 4),
                PartPose.offsetAndRotation(-3F, 12F, -9F, 0F, 0F, 0F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0F, -2F, 3, 12, 4),
                PartPose.offsetAndRotation(3F, 12F, -9F, 0F, 0F, 0F));
        root.addOrReplaceChild("Ear1", CubeListBuilder.create().texOffs(102, 0).addBox(-2F, -9F, -1F, 1, 2, 1),
                PartPose.offsetAndRotation(0F, 7F, -11F, 0.4537856F, 0F, 0F));
        root.addOrReplaceChild("Ear2", CubeListBuilder.create().texOffs(96, 0).addBox(1F, -9F, -1F, 1, 2, 1),
                PartPose.offsetAndRotation(0F, 7F, -11F, 0.4537856F, 0F, 0F));
        root.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(128, 0).addBox(-2F, -7F, -8F, 4, 4, 8),
                PartPose.offsetAndRotation(0F, 7F, -11F, 0.4537856F, 0F, 0F));
        root.addOrReplaceChild("Neck", CubeListBuilder.create().texOffs(90, 20).addBox(-2F, -3F, -5F, 4, 4, 10),
                PartPose.offsetAndRotation(0F, 8F, -11F, -0.6283185F, 0F, 0F));
        root.addOrReplaceChild("Nose", CubeListBuilder.create().texOffs(117, 0).addBox(-1.5F, -6.7F, -8.7F, 3, 2, 1),
                PartPose.offsetAndRotation(0F, 7F, -11F, 0.4537856F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart Horn = part(root(), "Horn");
        ModelPart Mane = part(root(), "Mane");
        ModelPart leg1 = part(root(), "leg1");
        ModelPart leg2 = part(root(), "leg2");
        ModelPart leg3 = part(root(), "leg3");
        ModelPart leg4 = part(root(), "leg4");
        ModelPart Ear1 = part(root(), "Ear1");
        ModelPart Ear2 = part(root(), "Ear2");
        ModelPart Head = part(root(), "Head");
        ModelPart Neck = part(root(), "Neck");
        ModelPart Nose = part(root(), "Nose");
        Head.xRot = 0.4537856F + anim.netHeadYaw / (180F / (float)Math.PI)/2;
        Head.yRot = anim.headPitch / (180F / (float)Math.PI);
        Neck.xRot = -0.6283185F + anim.netHeadYaw / (180F / (float)Math.PI)/2;
        Neck.yRot = anim.headPitch / (180F / (float)Math.PI);
        Nose.xRot = 0.4537856F + anim.netHeadYaw / (180F / (float)Math.PI)/2;
        Nose.yRot = anim.headPitch / (180F / (float)Math.PI);
        Ear1.xRot = 0.4537856F + anim.netHeadYaw / (180F / (float)Math.PI)/2;
        Ear1.yRot = anim.headPitch / (180F / (float)Math.PI);
        Ear2.xRot = 0.4537856F + anim.netHeadYaw / (180F / (float)Math.PI)/2;
        Ear2.yRot = anim.headPitch / (180F / (float)Math.PI);
        Mane.xRot = -0.6283185F + anim.netHeadYaw / (180F / (float)Math.PI)/2;
        Mane.yRot = anim.headPitch / (180F / (float)Math.PI);
        Horn.xRot = 0.4537856F + anim.netHeadYaw / (180F / (float)Math.PI)/2;
        Horn.yRot = anim.headPitch / (180F / (float)Math.PI);
        leg1.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leg2.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg3.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leg4.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
