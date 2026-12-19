package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelIllusive. */
public final class IllusiveMobModel extends WildyMobModel {
    public IllusiveMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(50, 14).addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3),
                PartPose.offsetAndRotation(0F, 22F, -4F, 0F, 0F, 0F));
        root.addOrReplaceChild("segment1", CubeListBuilder.create().texOffs(33, 12).addBox(-2F, -2F, 0F, 4, 4, 4),
                PartPose.offsetAndRotation(0F, 22F, -2.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("segment2", CubeListBuilder.create().texOffs(20, 14).addBox(-1.5F, -1.5F, 0F, 3, 3, 3),
                PartPose.offsetAndRotation(0F, 22.5F, 1.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("segment3", CubeListBuilder.create().texOffs(9, 15).addBox(-1F, -1F, 0F, 2, 2, 3),
                PartPose.offsetAndRotation(0F, 23F, 4.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(1, 18).addBox(-0.5F, -0.5F, 0F, 1, 1, 4),
                PartPose.offsetAndRotation(0F, 23.5F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(47, 22).addBox(-1F, -0.5F, -6.5F, 2, 2, 5),
                PartPose.offsetAndRotation(0F, 22F, -4F, 0.0698132F, 0F, 0F));
        root.addOrReplaceChild("righthorn", CubeListBuilder.create().texOffs(50, 5).addBox(-1.3F, -2.3F, -0.5F, 1, 1, 4),
                PartPose.offsetAndRotation(0F, 22F, -4F, 1.32645F, 0F, 0F));
        root.addOrReplaceChild("lefthorn", CubeListBuilder.create().texOffs(50, 5).addBox(0.3F, -2.3F, -0.5F, 1, 1, 4),
                PartPose.offsetAndRotation(0F, 22F, -4F, 1.32645F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
    }
}
