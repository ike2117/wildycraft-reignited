package io.github.ike2117.wildycraft.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The worn accessory models of 1.7.10 ({@code ModelAmulet}, {@code ModelGloves}, {@code ModelBracelet} and
 * {@code ModelShield}), baked directly. 1.7.10 placed each part at the pivot of the body part it follows; here the parts
 * sit at the origin and are drawn after the body part's own transform, so they follow it when sneaking or swinging.
 */
public final class AccessoryModels {
    /** The amulet and its string, drawn on the body. 64x64 texture. */
    public final ModelPart amulet;
    /** The left and right gloves, drawn on the arms. 64x32 texture. */
    public final ModelPart leftGlove;
    public final ModelPart rightGlove;
    /** The bracelet, drawn on the right arm. 32x32 texture. */
    public final ModelPart bracelet;
    /** The square shield, drawn on the left arm. 64x64 texture. */
    public final ModelPart shield;

    public AccessoryModels() {
        amulet = bake(64, 64, root -> {
            root.addOrReplaceChild("string", CubeListBuilder.create().texOffs(6, 32).mirror()
                    .addBox(-3.0F, 0.0F, -2.1F, 6.0F, 3.0F, 0.0F), PartPose.ZERO);
            root.addOrReplaceChild("amulet", CubeListBuilder.create().texOffs(0, 32).mirror()
                    .addBox(-1.0F, 2.0F, -2.9F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        });
        leftGlove = bake(64, 32, root -> root.addOrReplaceChild("left_glove", CubeListBuilder.create().texOffs(0, 10)
                .mirror().addBox(-1.3F, 5.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO));
        rightGlove = bake(64, 32, root -> root.addOrReplaceChild("right_glove", CubeListBuilder.create().texOffs(0, 0)
                .mirror().addBox(-3.7F, 5.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO));
        bracelet = bake(32, 32, root -> root.addOrReplaceChild("bracelet", CubeListBuilder.create().texOffs(0, 0)
                .mirror().addBox(-3.5F, 5.0F, -2.5F, 5.0F, 1.0F, 5.0F), PartPose.ZERO));
        shield = bake(64, 64, root -> {
            root.addOrReplaceChild("shield_front", CubeListBuilder.create().texOffs(0, 0).mirror()
                    .addBox(3.0F, 3.0F, -8.0F, 1.0F, 11.0F, 16.0F), PartPose.ZERO);
            root.addOrReplaceChild("shield_back", CubeListBuilder.create().texOffs(0, 32).mirror()
                    .addBox(3.5F, 4.0F, -8.0F, 1.0F, 9.0F, 16.0F), PartPose.ZERO);
        });
    }

    private static ModelPart bake(int textureWidth, int textureHeight, java.util.function.Consumer<PartDefinition> parts) {
        MeshDefinition mesh = new MeshDefinition();
        parts.accept(mesh.getRoot());
        return LayerDefinition.create(mesh, textureWidth, textureHeight).bakeRoot();
    }
}
