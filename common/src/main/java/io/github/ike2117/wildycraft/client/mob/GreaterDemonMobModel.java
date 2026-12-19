package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelGreaterDemon. */
public final class GreaterDemonMobModel extends WildyMobModel {
    public GreaterDemonMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(88, 17).addBox(-7.5F, -14F, -7.5F, 15, 14, 15),
                PartPose.offsetAndRotation(1F, -39F, -0.5F, 0.1047198F, 0F, 0F));
        root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(71, 58).addBox(-12.5F, -39F, -2F, 27, 15, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.1396263F, 0F, 0F));
        root.addOrReplaceChild("rightuparm", CubeListBuilder.create().texOffs(180, 58).addBox(-10F, -2F, -6F, 10, 19, 10),
                PartPose.offsetAndRotation(-11.5F, -37F, 3F, 0F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftuparm", CubeListBuilder.create().texOffs(180, 58).addBox(0F, -2F, -6F, 10, 19, 10),
                PartPose.offsetAndRotation(13.5F, -37F, 3F, 0F, 0F, -0.0523599F));
        root.addOrReplaceChild("rightthigh", CubeListBuilder.create().texOffs(90, 143).addBox(-5F, 0F, -5F, 10, 19, 10),
                PartPose.offsetAndRotation(-5F, -12F, 2F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("leftthigh", CubeListBuilder.create().texOffs(90, 143).addBox(-5F, 0F, -5F, 10, 19, 10),
                PartPose.offsetAndRotation(7F, -12F, 2F, -0.8726646F, 0F, 0F));
        root.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(76, 100).addBox(-10F, -26F, -4.8F, 22, 20, 14),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_lowarm", CubeListBuilder.create().texOffs(183, 97).addBox(-8.5F, -34F, -13F, 7, 24, 7),
                PartPose.offsetAndRotation(-11.5F, -37F, 3F, 2.478368F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftlowarm", CubeListBuilder.create().texOffs(183, 97).addBox(1.5F, -34F, -13F, 7, 24, 7),
                PartPose.offsetAndRotation(13.5F, -37F, 3F, 2.478368F, 0F, -0.0523599F));
        root.addOrReplaceChild("lefthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(-12F, -14F, 1F, 4, 8, 4),
                PartPose.offsetAndRotation(1F, -39F, -0.5F, 0.3141593F, 0F, 1.570796F));
        root.addOrReplaceChild("lefthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(-12F, -15F, 10.1F, 3, 9, 3),
                PartPose.offsetAndRotation(1F, -39F, -0.5F, 1.169371F, 0F, 1.570796F));
        root.addOrReplaceChild("lefthorn3", CubeListBuilder.create().texOffs(59, 6).addBox(-11F, -20F, 15.3F, 2, 11, 2),
                PartPose.offsetAndRotation(1F, -39F, -0.5F, 0F, 1.570796F, 1.53589F));
        root.addOrReplaceChild("righthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(-12F, 6F, 1F, 4, 8, 4),
                PartPose.offsetAndRotation(1F, -39F, -0.5F, -0.3141593F, 0F, 1.570796F));
        root.addOrReplaceChild("righthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(8.8F, -15F, 10.1F, 3, 9, 3),
                PartPose.offsetAndRotation(1F, -39F, -0.5F, 1.22173F, 0F, -1.570796F));
        root.addOrReplaceChild("righthorn3", CubeListBuilder.create().texOffs(59, 6).addBox(9F, -20F, 14.9F, 2, 11, 2),
                PartPose.offsetAndRotation(1F, -39F, -0.5F, 0F, -1.570796F, -1.53589F));
        root.addOrReplaceChild("rightlowerleg", CubeListBuilder.create().texOffs(95, 181).addBox(-4F, 3.5F, -18.9F, 8, 15, 8),
                PartPose.offsetAndRotation(-5F, -12F, 2F, 0.7679449F, 0F, 0F));
        root.addOrReplaceChild("leftlowerleg", CubeListBuilder.create().texOffs(95, 181).addBox(-4F, 3.5F, -18.9F, 8, 15, 8),
                PartPose.offsetAndRotation(7F, -12F, 2F, 0.7853982F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(18, 98).addBox(0.5F, 10F, -3.5F, 2, 38, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 2.513274F, 0F, 0F));
        root.addOrReplaceChild("tailspike1", CubeListBuilder.create().texOffs(16, 71).addBox(-0.5F, 3F, 48F, 4, 3, 4),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.9773844F, 0F, 0F));
        root.addOrReplaceChild("tailspike2", CubeListBuilder.create().texOffs(21, 73).addBox(0F, 3.5F, 52F, 3, 2, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.9773844F, 0F, 0F));
        root.addOrReplaceChild("tailspiketip", CubeListBuilder.create().texOffs(25, 75).addBox(0.5F, 4F, 54F, 2, 1, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.9773844F, 0F, 0F));
        root.addOrReplaceChild("leftankle", CubeListBuilder.create().texOffs(148, 161).addBox(-4F, 15F, 10F, 6, 17, 6),
                PartPose.offsetAndRotation(8F, -12F, 2F, -0.5759587F, 0F, 0F));
        root.addOrReplaceChild("lefthoof", CubeListBuilder.create().texOffs(142, 192).addBox(-6F, 30F, -13F, 10, 6, 10),
                PartPose.offsetAndRotation(8F, -12F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightankle", CubeListBuilder.create().texOffs(148, 161).addBox(-2F, 15F, 10F, 6, 17, 6),
                PartPose.offsetAndRotation(-6F, -12F, 2F, -0.5759587F, 0F, 0F));
        root.addOrReplaceChild("righthoof", CubeListBuilder.create().texOffs(142, 192).addBox(-4F, 30F, -13F, 10, 6, 10),
                PartPose.offsetAndRotation(-6F, -12F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightwingedge1", CubeListBuilder.create().texOffs(17, 166).addBox(1F, -33F, 9F, 2, 2, 14),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.2617994F, 0F));
        root.addOrReplaceChild("leftwingedge1", CubeListBuilder.create().texOffs(17, 166).addBox(1F, -33F, 9F, 2, 2, 14),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.2617994F, 0F));
        root.addOrReplaceChild("rightwingedge2", CubeListBuilder.create().texOffs(14, 163).addBox(9.8F, -12.4F, 35F, 2, 2, 17),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.7330383F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwingedge3", CubeListBuilder.create().texOffs(15, 165).addBox(9.8F, -39F, 37F, 2, 2, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.1570796F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwingedge4", CubeListBuilder.create().texOffs(21, 170).addBox(9.8F, -64.3F, -13F, 2, 2, 10),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.9773844F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwingsegment1", CubeListBuilder.create().texOffs(67, 152).addBox(10.5F, -44F, 25F, 1, 23, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.1047198F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwingspike", CubeListBuilder.create().texOffs(18, 150).addBox(10F, -42F, 35F, 2, 3, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.122173F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwingsegment2", CubeListBuilder.create().texOffs(67, 152).addBox(10.5F, -28F, 48F, 1, 21, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.3665191F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwingsegment3", CubeListBuilder.create().texOffs(67, 153).addBox(10.5F, -27F, 57F, 1, 12, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.2268928F, -0.6806784F, 0F));
        root.addOrReplaceChild("leftwingedge2", CubeListBuilder.create().texOffs(14, 164).addBox(-8.8F, -10.4F, 37F, 2, 2, 17),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.7330383F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwingedge3", CubeListBuilder.create().texOffs(15, 165).addBox(-8.8F, -38F, 39F, 2, 2, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.1570796F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwingedge4", CubeListBuilder.create().texOffs(21, 171).addBox(-8.8F, -65.3F, -11F, 2, 2, 10),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.9773844F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwingspike", CubeListBuilder.create().texOffs(18, 150).addBox(-8.8F, -41F, 36.93333F, 2, 3, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.122173F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwingsegment1", CubeListBuilder.create().texOffs(67, 152).addBox(-8.5F, -44F, 27F, 1, 23, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.1047198F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwingsegment2", CubeListBuilder.create().texOffs(67, 152).addBox(-8.5F, -26F, 49F, 1, 21, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.4014257F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwingsegment3", CubeListBuilder.create().texOffs(67, 151).addBox(-8.5F, -27F, 58F, 1, 12, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.2268928F, 0.6806784F, 0F));
        root.addOrReplaceChild("rightwing4", CubeListBuilder.create().texOffs(96, 215).addBox(11F, -27.5F, 48F, 0, 15, 12),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.3665191F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwing3", CubeListBuilder.create().texOffs(76, 214).addBox(11F, -37F, 35F, 0, 18, 10),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.1570796F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwing2", CubeListBuilder.create().texOffs(48, 214).addBox(11F, -11F, 35F, 0, 14, 14),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.7330383F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwing1", CubeListBuilder.create().texOffs(30, 222).addBox(11F, -32F, 19F, 0, 11, 9),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.6806784F, 0F));
        root.addOrReplaceChild("rightwing", CubeListBuilder.create().texOffs(4, 218).addBox(2F, -32F, 9F, 0, 11, 13),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.2443461F, 0F));
        root.addOrReplaceChild("leftwing", CubeListBuilder.create().texOffs(4, 218).addBox(2F, -32F, 9F, 0, 11, 13),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.2443461F, 0F));
        root.addOrReplaceChild("leftwing1", CubeListBuilder.create().texOffs(30, 222).addBox(-7.5F, -32F, 20.8F, 0, 11, 9),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwing2", CubeListBuilder.create().texOffs(48, 214).addBox(-7.5F, -9F, 36F, 0, 14, 14),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.7330383F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwing3", CubeListBuilder.create().texOffs(76, 214).addBox(-7.5F, -36F, 36.4F, 0, 18, 10),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.1570796F, 0.6806784F, 0F));
        root.addOrReplaceChild("leftwing4", CubeListBuilder.create().texOffs(96, 215).addBox(-7.5F, -25.5F, 49F, 0, 15, 12),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.3665191F, 0.6806784F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart rightthigh = part(root(), "rightthigh");
        ModelPart leftthigh = part(root(), "leftthigh");
        ModelPart rightlowerleg = part(root(), "rightlowerleg");
        ModelPart leftlowerleg = part(root(), "leftlowerleg");
        ModelPart leftankle = part(root(), "leftankle");
        ModelPart lefthoof = part(root(), "lefthoof");
        ModelPart rightankle = part(root(), "rightankle");
        ModelPart righthoof = part(root(), "righthoof");
        rightthigh.xRot = -0.8726646F + (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        leftthigh.xRot = -0.8726646F + (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
        rightlowerleg.xRot = 0.7679449F + (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        leftlowerleg.xRot = 0.7679449F + (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
        rightankle.xRot = -0.5759587F + (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        leftankle.xRot = -0.5759587F + (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
        righthoof.xRot = (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        lefthoof.xRot = (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
    }
}
