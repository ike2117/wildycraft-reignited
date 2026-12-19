package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelHellhound. */
public final class HellhoundMobModel extends WildyMobModel {
    public HellhoundMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(15, 0).addBox(-4F, -4F, -5F, 8, 8, 6),
                PartPose.offsetAndRotation(0F, 10.5F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(18, 34).addBox(-4F, 0F, -15F, 8, 13, 8),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(14, 15).addBox(-5F, -5F, -15F, 10, 8, 9),
                PartPose.offsetAndRotation(0F, 0F, 0F, 1.570796F, 0F, 0F));
        root.addOrReplaceChild("rightbackleg", CubeListBuilder.create().texOffs(4, 48).addBox(-1.5F, 0F, -1.5F, 3, 9, 3),
                PartPose.offsetAndRotation(-2.5F, 15F, 11F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftbackleg", CubeListBuilder.create().texOffs(4, 48).addBox(-1.5F, 0F, -1.5F, 3, 9, 3),
                PartPose.offsetAndRotation(2.5F, 15F, 11F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightfrontleg", CubeListBuilder.create().texOffs(4, 48).addBox(-1.5F, 0F, -1.5F, 3, 9, 3),
                PartPose.offsetAndRotation(-2.5F, 15F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftfrontleg", CubeListBuilder.create().texOffs(4, 48).addBox(-1.5F, 0F, -1.5F, 3, 9, 3),
                PartPose.offsetAndRotation(2.5F, 15F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(5, 29).addBox(-1F, 0F, -1F, 2, 4, 2),
                PartPose.offsetAndRotation(0F, 8F, 12F, 1.130069F, 0F, 0F));
        root.addOrReplaceChild("rightear", CubeListBuilder.create().texOffs(8, 5).addBox(-3.6F, -7F, -1F, 2, 3, 1),
                PartPose.offsetAndRotation(0F, 10.5F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftear", CubeListBuilder.create().texOffs(8, 5).addBox(1.6F, -7F, -1F, 2, 3, 1),
                PartPose.offsetAndRotation(0F, 10.5F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(44, 2).addBox(-2F, -1F, -9F, 4, 4, 5),
                PartPose.offsetAndRotation(0F, 10.5F, -5F, 0F, 0F, 0F));
        root.addOrReplaceChild("righthorn", CubeListBuilder.create().texOffs(0, 0).addBox(-3F, -5.5F, -3F, 1, 2, 1),
                PartPose.offsetAndRotation(0F, 10.5F, -5F, 0.0523599F, 0F, 0F));
        root.addOrReplaceChild("lefthorn", CubeListBuilder.create().texOffs(0, 0).addBox(2F, -5.5F, -3F, 1, 2, 1),
                PartPose.offsetAndRotation(0F, 10.5F, -5F, 0.0523599F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart rightbackleg = part(root(), "rightbackleg");
        ModelPart leftbackleg = part(root(), "leftbackleg");
        ModelPart rightfrontleg = part(root(), "rightfrontleg");
        ModelPart leftfrontleg = part(root(), "leftfrontleg");
        ModelPart rightear = part(root(), "rightear");
        ModelPart leftear = part(root(), "leftear");
        ModelPart snout = part(root(), "snout");
        ModelPart righthorn = part(root(), "righthorn");
        ModelPart lefthorn = part(root(), "lefthorn");
        head.xRot = anim.headPitch / (180F / (float)Math.PI);
        head.yRot = anim.netHeadYaw / (180F / (float)Math.PI);
        snout.xRot = head.xRot;
        snout.yRot = head.yRot;
        rightear.xRot = head.xRot;
        rightear.yRot = head.yRot;
        leftear.xRot = head.xRot;
        leftear.yRot = head.yRot;
        righthorn.xRot = head.xRot;
        righthorn.yRot = head.yRot;
        lefthorn.xRot = head.xRot;
        lefthorn.yRot = head.yRot;
        rightbackleg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        leftbackleg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightfrontleg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        leftfrontleg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
