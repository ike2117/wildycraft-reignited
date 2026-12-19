package io.github.ike2117.wildycraft.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The nine boxes of the 1.7.10 {@code ModelChinchompa}, posed as its {@code renderModel} drew them for the thrown
 * chinchompa (no animation). Baked directly, so no model layer needs registering.
 */
public final class ChinchompaModel {
    public static final int TEXTURE_WIDTH = 64;
    public static final int TEXTURE_HEIGHT = 32;

    private ChinchompaModel() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 21.5F, -2.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(18, 0).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 21.0F, -1.0F));
        root.addOrReplaceChild("leg1", CubeListBuilder.create().texOffs(0, 8).addBox(0.0F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(1.0F, 22.0F, 2.5F));
        root.addOrReplaceChild("ear1", CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, -2.5F, -1.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 21.0F, -1.0F));
        root.addOrReplaceChild("ear2", CubeListBuilder.create().texOffs(40, 0).addBox(0.5F, -2.5F, -1.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 21.0F, -1.0F));
        root.addOrReplaceChild("leg2", CubeListBuilder.create().texOffs(0, 8).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(-1.0F, 22.0F, 2.5F));
        root.addOrReplaceChild("leg3", CubeListBuilder.create().texOffs(0, 8).addBox(0.0F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(1.0F, 22.0F, -1.5F));
        root.addOrReplaceChild("leg4", CubeListBuilder.create().texOffs(0, 8).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(-1.0F, 22.0F, -1.5F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(30, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, 21.0F, 3.0F));
        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    public static ModelPart bake() {
        return createLayer().bakeRoot();
    }
}
