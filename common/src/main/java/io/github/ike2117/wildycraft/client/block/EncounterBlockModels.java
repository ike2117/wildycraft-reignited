package io.github.ike2117.wildycraft.client.block;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometry and poses of the 1.7.10 ModelBoxTrap and ModelBrazier. */
public final class EncounterBlockModels {
    private EncounterBlockModels() {
    }

    /** ModelBoxTrap: a box whose four sides fold up and whose prop falls as it closes. */
    public static LayerDefinition boxTrap() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Center", CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, -7F, 14, 1, 14),
                PartPose.offsetAndRotation(0F, 10F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side1", CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, 0F, 14, 1, 14),
                PartPose.offsetAndRotation(0F, 10F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side2", CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, -14F, 14, 1, 14),
                PartPose.offsetAndRotation(-7F, 10F, 0F, 0F, 1.570796F, 0F));
        root.addOrReplaceChild("Side3", CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, 0F, 14, 1, 14),
                PartPose.offsetAndRotation(7F, 10F, 0F, 0F, 1.570796F, 0F));
        root.addOrReplaceChild("Side4", CubeListBuilder.create().texOffs(0, 0).addBox(-7F, 0F, -14F, 14, 1, 14),
                PartPose.offsetAndRotation(0F, 10F, -7F, 0F, 0F, 0F));
        root.addOrReplaceChild("Pillar1", CubeListBuilder.create().texOffs(56, 0).addBox(0F, 0.1F, 0F, 1, 14, 1),
                PartPose.offsetAndRotation(-6.9F, 10F, -6.9F, 0F, 0F, 0F));
        root.addOrReplaceChild("Pillar2", CubeListBuilder.create().texOffs(56, 0).addBox(0F, 0.1F, 0F, 1, 14, 1),
                PartPose.offsetAndRotation(5.9F, 10F, -6.9F, 0F, 0F, 0F));
        root.addOrReplaceChild("Pillar3", CubeListBuilder.create().texOffs(56, 0).addBox(0F, 0F, 0F, 1, 14, 1),
                PartPose.offsetAndRotation(-7F, 10F, 6.133333F, 0F, 0F, 0F));
        root.addOrReplaceChild("Pillar4", CubeListBuilder.create().texOffs(56, 0).addBox(0F, 0.1F, 0F, 1, 14, 1),
                PartPose.offsetAndRotation(5.9F, 10F, 5.9F, 0F, 0F, 0F));
        root.addOrReplaceChild("Stick", CubeListBuilder.create().texOffs(60, 0).addBox(0F, 0F, 0F, 1, 14, 1),
                PartPose.offsetAndRotation(-3F, -4F, 3F, 0F, 0F, 0F));
        root.addOrReplaceChild("Rock", CubeListBuilder.create().texOffs(0, 17).addBox(0F, -1.5F, -1.5F, 3, 3, 3),
                PartPose.offsetAndRotation(-2F, -3F, 3F, 0F, 0.9666439F, 0F));
        root.addOrReplaceChild("Support1", CubeListBuilder.create().texOffs(0, 15).addBox(0.2F, -0.5F, -0.5F, 7, 1, 1),
                PartPose.offsetAndRotation(-3F, 8F, 3.3F, 0F, -0.2230717F, 0.3543328F));
        root.addOrReplaceChild("Support2", CubeListBuilder.create().texOffs(0, 15).addBox(0F, -0.5F, -0.5F, 7, 1, 1),
                PartPose.offsetAndRotation(-2.5F, 8F, 3.3F, 0F, 1.896109F, 0.3717861F));
        root.addOrReplaceChild("Base", CubeListBuilder.create().texOffs(2, 15).addBox(-7F, 0F, -7F, 14, 0, 14),
                PartPose.offsetAndRotation(0F, 23.7F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("String1", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(7F, 23F, -6.5F, 0F, 0F, -0.7807508F));
        root.addOrReplaceChild("String2", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(7F, 23F, 6.5F, 0F, 0F, -0.7807508F));
        root.addOrReplaceChild("String3", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(6.5F, 23F, -7F, 0F, 1.570796F, -0.7807508F));
        root.addOrReplaceChild("String4", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(-6.5F, 23F, -7F, 0F, 1.570796F, -0.7807508F));
        root.addOrReplaceChild("String5", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(6.5F, 23F, 7F, 0F, -1.570796F, -0.7807508F));
        root.addOrReplaceChild("String6", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(-6.5F, 23F, 7F, 0F, -1.570796F, -0.7807508F));
        root.addOrReplaceChild("String7", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(-7F, 23F, 6.5F, 0F, 3.141593F, -0.7807508F));
        root.addOrReplaceChild("String8", CubeListBuilder.create().texOffs(0, 29).addBox(-1F, -0.5F, 0F, 19, 1, 0),
                PartPose.offsetAndRotation(-7F, 23F, -6.5F, 0F, 3.141593F, -0.7807508F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** ModelBoxTrap.renderModel(f5, time): the sides close over four ticks and the strings show only while open. */
    public static void poseBoxTrap(ModelPart root, float time) {
        float closed = (float) (Math.PI / 2 * (time / 4.0));
        root.getChild("Side1").xRot = -closed;
        root.getChild("Side2").zRot = -closed;
        root.getChild("Side3").xRot = -closed;
        root.getChild("Side4").xRot = closed;
        root.getChild("Rock").y = -3F + time * 3;
        for (int i = 1; i <= 8; i++) {
            root.getChild("String" + i).visible = time == 0;
        }
    }

    /** ModelBrazier. */
    public static LayerDefinition brazier() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Base1", CubeListBuilder.create().texOffs(60, 0).addBox(-8F, -1F, -8F, 16, 1, 16),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side11", CubeListBuilder.create().texOffs(0, 30).addBox(-8F, 0F, 0F, 16, 4, 1),
                PartPose.offsetAndRotation(0F, 8F, -8F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side12", CubeListBuilder.create().texOffs(0, 30).addBox(-8F, 0F, 0F, 16, 4, 1),
                PartPose.offsetAndRotation(0F, 8F, 7F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side13", CubeListBuilder.create().texOffs(64, 36).addBox(0F, 0F, -8F, 1, 4, 16),
                PartPose.offsetAndRotation(7F, 8F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side14", CubeListBuilder.create().texOffs(64, 36).addBox(0F, 0F, -8F, 1, 4, 16),
                PartPose.offsetAndRotation(-8F, 8F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg11", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 6, 1),
                PartPose.offsetAndRotation(4.5F, 18.7F, 4.5F, 0.3490659F, 0F, -0.3490659F));
        root.addOrReplaceChild("Leg12", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 3, 1),
                PartPose.offsetAndRotation(4.5F, 16F, 4.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Base2", CubeListBuilder.create().texOffs(64, 18).addBox(-7F, 0F, -7F, 14, 1, 14),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg13", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -6.7F, -0.5F, 1, 7, 1),
                PartPose.offsetAndRotation(4.5F, 16F, 4.5F, -0.4363323F, 0F, 0.4363323F));
        root.addOrReplaceChild("Leg21", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 6, 1),
                PartPose.offsetAndRotation(4.5F, 18.7F, -4.5F, -0.3490659F, 0F, -0.3490659F));
        root.addOrReplaceChild("Leg22", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 3, 1),
                PartPose.offsetAndRotation(4.5F, 16F, -4.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg23", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -6.7F, -0.5F, 1, 7, 1),
                PartPose.offsetAndRotation(4.5F, 16F, -4.5F, 0.4363323F, 0F, 0.4363323F));
        root.addOrReplaceChild("Leg31", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 6, 1),
                PartPose.offsetAndRotation(-4.5F, 18.7F, 4.5F, 0.3490659F, 0F, 0.3490659F));
        root.addOrReplaceChild("Leg32", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 3, 1),
                PartPose.offsetAndRotation(-4.5F, 16F, 4.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg33", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -6.7F, -0.5F, 1, 7, 1),
                PartPose.offsetAndRotation(-4.5F, 16F, 4.5F, -0.4363323F, 0F, -0.4363323F));
        root.addOrReplaceChild("Leg41", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 6, 1),
                PartPose.offsetAndRotation(-4.5F, 18.7F, -4.5F, -0.3490659F, 0F, 0.3490659F));
        root.addOrReplaceChild("Leg42", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -0.5F, 1, 3, 1),
                PartPose.offsetAndRotation(-4.5F, 16F, -4.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg43", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -6.7F, -0.5F, 1, 7, 1),
                PartPose.offsetAndRotation(-4.5F, 16F, -4.5F, 0.4363323F, 0F, -0.4363323F));
        root.addOrReplaceChild("Side21", CubeListBuilder.create().texOffs(0, 40).addBox(0F, 0F, -9F, 1, 4, 18),
                PartPose.offsetAndRotation(-9F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side22", CubeListBuilder.create().texOffs(0, 40).addBox(0F, 0F, -9F, 1, 4, 18),
                PartPose.offsetAndRotation(8F, 6F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side23", CubeListBuilder.create().texOffs(0, 24).addBox(-9F, 0F, 0F, 18, 4, 1),
                PartPose.offsetAndRotation(0F, 6F, 8F, 0F, 0F, 0F));
        root.addOrReplaceChild("Side24", CubeListBuilder.create().texOffs(0, 24).addBox(-9F, 0F, 0F, 18, 4, 1),
                PartPose.offsetAndRotation(0F, 6F, -9F, 0F, 0F, 0F));
        root.addOrReplaceChild("Stick1", CubeListBuilder.create().texOffs(40, 40).addBox(0F, 0F, 0F, 1, 10, 1),
                PartPose.offsetAndRotation(4F, 12F, 4F, -2.694313F, 0F, -1.33843F));
        root.addOrReplaceChild("Stick2", CubeListBuilder.create().texOffs(40, 40).addBox(0F, 0F, 0F, 1, 10, 1),
                PartPose.offsetAndRotation(2F, 12F, -4F, 1.914698F, 0F, -0.1858931F));
        root.addOrReplaceChild("Stick3", CubeListBuilder.create().texOffs(40, 40).addBox(0F, 0F, 0F, 1, 10, 1),
                PartPose.offsetAndRotation(-3F, 12F, 4F, -0.7993401F, 0F, -2.193538F));
        root.addOrReplaceChild("Stick4", CubeListBuilder.create().texOffs(40, 40).addBox(0F, 0F, 0F, 1, 10, 1),
                PartPose.offsetAndRotation(-2F, 12F, -3F, 0.6878043F, 0F, -2.193538F));
        root.addOrReplaceChild("Stick5", CubeListBuilder.create().texOffs(40, 40).addBox(0F, 0F, 0F, 1, 10, 1),
                PartPose.offsetAndRotation(1F, 12F, -4F, 2.249306F, 0F, -0.9666439F));
        root.addOrReplaceChild("Stick6", CubeListBuilder.create().texOffs(40, 40).addBox(0F, 0F, 0F, 1, 10, 1),
                PartPose.offsetAndRotation(4F, 12F, -2F, 2.9557F, 0F, -1.041001F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
