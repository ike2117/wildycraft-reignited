package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelRockCrab. */
public final class RockCrabMobModel extends WildyMobModel {
    public RockCrabMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(17, 12).addBox(-4F, -4F, -8F, 8, 8, 8),
                PartPose.offsetAndRotation(0F, 20F, -1F, 0F, 0F, 0F));
        root.addOrReplaceChild("Rock", CubeListBuilder.create().texOffs(0, 31).addBox(-5F, -4F, -6F, 16, 16, 16),
                PartPose.offsetAndRotation(-3F, 12F, -2F, 0F, 0F, 0F));
        root.addOrReplaceChild("arm_1", CubeListBuilder.create().texOffs(23, 6).addBox(3F, 1F, 5F, 9, 2, 2),
                PartPose.offsetAndRotation(0F, 20F, -1F, 0F, 1.570796F, 0F));
        root.addOrReplaceChild("spiderLeg6", CubeListBuilder.create().texOffs(18, 0).addBox(-1F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(4F, 20F, 0F, 0F, 0.2792527F, 0.1919862F));
        root.addOrReplaceChild("spiderLeg4", CubeListBuilder.create().texOffs(18, 0).addBox(-1F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(4F, 20F, 1F, 0F, -0.2792527F, 0.1919862F));
        root.addOrReplaceChild("spiderLeg2", CubeListBuilder.create().texOffs(18, 0).addBox(-1F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(4F, 20F, 2F, 0F, -0.5759587F, 0.1919862F));
        root.addOrReplaceChild("arm_2", CubeListBuilder.create().texOffs(23, 6).addBox(3F, 1F, -7F, 9, 2, 2),
                PartPose.offsetAndRotation(0F, 20F, -1F, 0F, 1.570796F, 0F));
        root.addOrReplaceChild("spiderLeg5", CubeListBuilder.create().texOffs(18, 0).addBox(-15F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(-4F, 20F, 0F, 0F, -0.2792527F, -0.1919862F));
        root.addOrReplaceChild("spiderLeg3", CubeListBuilder.create().texOffs(18, 0).addBox(-15F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(-4F, 20F, 1F, 0F, 0.2792527F, -0.1919862F));
        root.addOrReplaceChild("spiderLeg1", CubeListBuilder.create().texOffs(18, 0).addBox(-15F, -1F, -1F, 16, 2, 2),
                PartPose.offsetAndRotation(-4F, 20F, 2F, 0F, 0.5759587F, -0.1919862F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart Head = part(root(), "Head");
        ModelPart arm_1 = part(root(), "arm_1");
        ModelPart spiderLeg6 = part(root(), "spiderLeg6");
        ModelPart spiderLeg4 = part(root(), "spiderLeg4");
        ModelPart spiderLeg2 = part(root(), "spiderLeg2");
        ModelPart arm_2 = part(root(), "arm_2");
        ModelPart spiderLeg5 = part(root(), "spiderLeg5");
        ModelPart spiderLeg3 = part(root(), "spiderLeg3");
        ModelPart spiderLeg1 = part(root(), "spiderLeg1");
        Head.visible = anim.flagA;
        arm_1.visible = anim.flagA;
        spiderLeg6.visible = anim.flagA;
        spiderLeg4.visible = anim.flagA;
        spiderLeg2.visible = anim.flagA;
        arm_2.visible = anim.flagA;
        spiderLeg5.visible = anim.flagA;
        spiderLeg3.visible = anim.flagA;
        spiderLeg1.visible = anim.flagA;
    }
}
