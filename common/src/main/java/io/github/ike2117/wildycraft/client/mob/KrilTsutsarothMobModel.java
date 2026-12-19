package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelKrilTsutsaroth. */
public final class KrilTsutsarothMobModel extends WildyMobModel {
    public KrilTsutsarothMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(88, 17).addBox(-8.5F, -15F, -8F, 16, 15, 16),
                PartPose.offsetAndRotation(1F, -66F, -4F, 0.2094395F, 0F, 0F));
        root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(71, 58).addBox(-17.5F, -66F, 1F, 35, 21, 18),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.2094395F, 0F, 0F));
        root.addOrReplaceChild("rightthigh", CubeListBuilder.create().texOffs(90, 143).addBox(-5.5F, 0F, -5.5F, 11, 25, 11),
                PartPose.offsetAndRotation(-8.4F, -29F, 5F, 0.5235988F, 3.141593F, 0F));
        root.addOrReplaceChild("leftthigh", CubeListBuilder.create().texOffs(90, 143).addBox(-5.5F, 0F, -5.5F, 11, 25, 11),
                PartPose.offsetAndRotation(7.4F, -29F, 5F, -0.5235988F, 0F, 0F));
        root.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(95, 100).addBox(-14F, -47F, -2.8F, 27, 22, 15),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.0872665F, 0F, 0F));
        root.addOrReplaceChild("rightlowarm", CubeListBuilder.create().texOffs(183, 97).addBox(-10.5F, -41F, -15F, 10, 27, 10),
                PartPose.offsetAndRotation(-16.5F, -61F, -4F, 2.617994F, 0F, 0.0872665F));
        root.addOrReplaceChild("leftlowarm", CubeListBuilder.create().texOffs(183, 97).addBox(0.5F, -41F, -15F, 10, 27, 10),
                PartPose.offsetAndRotation(16.5F, -61F, -3F, 2.617994F, 0F, -0.0872665F));
        root.addOrReplaceChild("lefthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(7F, -12F, 9F, 4, 10, 4),
                PartPose.offsetAndRotation(1F, -66F, -4F, 1.32645F, 0F, 0F));
        root.addOrReplaceChild("lefthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(7.5F, -17F, 12.5F, 3, 11, 3),
                PartPose.offsetAndRotation(1F, -66F, -4F, 1.64061F, 0F, 0F));
        root.addOrReplaceChild("righthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(-12F, -12F, 9F, 4, 10, 4),
                PartPose.offsetAndRotation(1F, -66F, -4F, 1.32645F, 0F, 0F));
        root.addOrReplaceChild("righthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(-11.5F, -17F, 12.5F, 3, 11, 3),
                PartPose.offsetAndRotation(1F, -66F, -4F, 1.64061F, 0F, 0F));
        root.addOrReplaceChild("rightlowerleg", CubeListBuilder.create().texOffs(95, 181).addBox(-4.5F, 8.2F, -24F, 9, 19, 9),
                PartPose.offsetAndRotation(-8.4F, -29F, 5F, 0.5235988F, 0F, 0F));
        root.addOrReplaceChild("leftlowerleg", CubeListBuilder.create().texOffs(95, 181).addBox(-4.5F, 8.2F, -24F, 9, 19, 9),
                PartPose.offsetAndRotation(7.4F, -29F, 5F, 0.5235988F, 0F, 0F));
        root.addOrReplaceChild("leftankle", CubeListBuilder.create().texOffs(180, 161).addBox(-4F, 27F, 7.8F, 8, 20, 8),
                PartPose.offsetAndRotation(7.4F, -29F, 5F, -0.5061455F, 0F, 0F));
        root.addOrReplaceChild("lefthoof", CubeListBuilder.create().texOffs(142, 192).addBox(-7F, 45F, -22F, 14, 9, 15),
                PartPose.offsetAndRotation(7.4F, -29F, 5F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightankle", CubeListBuilder.create().texOffs(180, 161).addBox(-4F, 27F, 7.8F, 8, 20, 8),
                PartPose.offsetAndRotation(-8.4F, -29F, 5F, -0.5061455F, 0F, 0F));
        root.addOrReplaceChild("righthoof", CubeListBuilder.create().texOffs(142, 192).addBox(-7F, 45F, -22F, 14, 8, 15),
                PartPose.offsetAndRotation(-8.4F, -29F, 5F, 0F, 0F, 0F));
        root.addOrReplaceChild("backcloth", CubeListBuilder.create().texOffs(54, 140).addBox(-5.5F, -26F, 10F, 10, 31, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("frontcloth", CubeListBuilder.create().texOffs(148, 145).addBox(-5.5F, -23F, -13F, 10, 27, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.3141593F, 0F, 0F));
        root.addOrReplaceChild("beltbuckle", CubeListBuilder.create().texOffs(19, 89).addBox(-6.5F, -34F, -5F, 12, 10, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.0872665F, 0F, 0F));
        root.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(0, 111).addBox(-15F, -32F, -4F, 29, 7, 17),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.0872665F, 0F, 0F));
        root.addOrReplaceChild("backcloth2", CubeListBuilder.create().texOffs(5, 144).addBox(-10.5F, -27F, 9F, 20, 20, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftwing1", CubeListBuilder.create().texOffs(0, 186).addBox(0F, -9.533334F, 0F, 0, 27, 32),
                PartPose.offsetAndRotation(6F, -53F, 6F, 0F, 0F, 0.5235988F));
        root.addOrReplaceChild("leftwing2", CubeListBuilder.create().texOffs(155, -46).addBox(0F, -59F, 8F, 0, 50, 50),
                PartPose.offsetAndRotation(6F, -53F, 6F, 0F, 0F, 0.5235988F));
        root.addOrReplaceChild("rightwing1", CubeListBuilder.create().texOffs(0, 186).addBox(0F, -9.5F, 0F, 0, 27, 32),
                PartPose.offsetAndRotation(-6F, -53F, 6F, 0F, 0F, -0.5235988F));
        root.addOrReplaceChild("rightwing2", CubeListBuilder.create().texOffs(155, -46).addBox(0F, -59F, 8F, 0, 50, 50),
                PartPose.offsetAndRotation(-6F, -53F, 6F, 0F, 0F, -0.5235988F));
        PartDefinition rightlowarmPivot = root.addOrReplaceChild("rightlowarmPivot", CubeListBuilder.create(),
                PartPose.offset(-16.5F, -61F, -4F));
        rightlowarmPivot.addOrReplaceChild("rightuparm", CubeListBuilder.create().texOffs(180, 58).addBox(-11F, -4F, -6F, 11, 26, 11),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.0523599F, 0F, 0.0872665F));
        rightlowarmPivot.addOrReplaceChild("rightgauntlet", CubeListBuilder.create().texOffs(0, 61).addBox(-23F, -38F, -15F, 11, 15, 11),
                PartPose.offsetAndRotation(12F, 0F, 1F, 2.61799F, 0F, 0.0872665F));
        PartDefinition leftlowarmPivot = root.addOrReplaceChild("leftlowarmPivot", CubeListBuilder.create(),
                PartPose.offset(16.5F, -61F, -3F));
        leftlowarmPivot.addOrReplaceChild("leftuparm", CubeListBuilder.create().texOffs(180, 58).addBox(0F, -4F, -6F, 11, 26, 11),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.0523599F, 0F, -0.0872665F));
        leftlowarmPivot.addOrReplaceChild("leftgauntlet", CubeListBuilder.create().texOffs(91, 217).addBox(33F, -37F, -17F, 11, 19, 11),
                PartPose.offsetAndRotation(-33F, 0F, 0F, 2.61799F, 0F, -0.0872665F));
        leftlowarmPivot.addOrReplaceChild("skullcloth", CubeListBuilder.create().texOffs(10, 173).addBox(-1F, -0.5F, -6.5F, 12, 26, 12),
                PartPose.offsetAndRotation(0F, -4F, 0F, 0.0523599F, 0F, -0.0872665F));
        leftlowarmPivot.addOrReplaceChild("skulltop", CubeListBuilder.create().texOffs(0, 0).addBox(10F, -10F, -9.4F, 3, 15, 18),
                PartPose.offsetAndRotation(0F, -4F, 0F, 0.0523599F, 0F, -0.0872665F));
        leftlowarmPivot.addOrReplaceChild("skullmid", CubeListBuilder.create().texOffs(0, 33).addBox(11F, 5F, -3.5F, 2, 12, 10),
                PartPose.offsetAndRotation(0F, -4F, -2F, 0.0523599F, 0F, -0.0872665F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart rightlowarmPivot = part(root(), "rightlowarmPivot");
        ModelPart leftlowarmPivot = part(root(), "leftlowarmPivot");
        ModelPart rightthigh = part(root(), "rightthigh");
        ModelPart leftthigh = part(root(), "leftthigh");
        ModelPart rightlowarm = part(root(), "rightlowarm");
        ModelPart leftlowarm = part(root(), "leftlowarm");
        ModelPart rightlowerleg = part(root(), "rightlowerleg");
        ModelPart leftlowerleg = part(root(), "leftlowerleg");
        ModelPart leftankle = part(root(), "leftankle");
        ModelPart lefthoof = part(root(), "lefthoof");
        ModelPart rightankle = part(root(), "rightankle");
        ModelPart righthoof = part(root(), "righthoof");
        rightthigh.xRot = 0.5235988F - (float) Math.cos(anim.limbSwing * 0.4662F) * 1.4F * anim.limbSwingAmount;
        leftthigh.xRot = -0.5235988F + (float) Math.cos(anim.limbSwing * 0.4662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightlowerleg.xRot = 0.5235988F + (float) Math.cos(anim.limbSwing * 0.4662F) * 1.4F * anim.limbSwingAmount;
        leftlowerleg.xRot = 0.5235988F + (float) Math.cos(anim.limbSwing * 0.4662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        rightankle.xRot = -0.5061455F + (float) Math.cos(anim.limbSwing * 0.4662F) * 1.4F * anim.limbSwingAmount;
        leftankle.xRot = -0.5061455F + (float) Math.cos(anim.limbSwing * 0.4662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        righthoof.xRot = (float) Math.cos(anim.limbSwing * 0.4662F) * 1.4F * anim.limbSwingAmount;
        lefthoof.xRot = (float) Math.cos(anim.limbSwing * 0.4662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        if(anim.variant == 1 || anim.customFloat == 0){
        rightlowarm.xRot = 2.617994F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 2.0F * anim.limbSwingAmount * 0.5F;
        rightlowarm.xRot += (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        rightlowarm.zRot = 0.0872665F;
        rightlowarm.zRot += (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        }
        if(anim.variant != 1 && anim.customFloat > 0){
        rightlowarm.xRot = 2.617994F - (float) Math.sin((float)(10.0-anim.customFloat+0F)/5F * (float)Math.PI)*1.5F;
        if(anim.customFloat > 5){
        rightlowarm.zRot = 0.0872665F + (float) Math.sin((float)(10.0-anim.customFloat+0F)/5F * (float)Math.PI);
        } else {
        rightlowarm.zRot = 0.0872665F;
        }
        }
        if(anim.variant == 0 || anim.customFloat == 0){
        leftlowarm.xRot = 2.617994F + (float) Math.cos(anim.limbSwing * 0.6662F) * 2.0F * anim.limbSwingAmount * 0.5F;
        leftlowarm.xRot -= (float) Math.sin(anim.ageInTicks * 0.067F) * 0.05F;
        leftlowarm.zRot = -0.0872665F;
        leftlowarm.zRot -= (float) Math.cos(anim.ageInTicks * 0.09F) * 0.05F + 0.05F;
        }
        if(anim.variant != 0 && anim.customFloat > 0){
        leftlowarm.xRot = 2.617994F - (float) Math.sin((float)(10.0-anim.customFloat+0F)/5F * (float)Math.PI)*1.5F;
        if(anim.customFloat > 5){
        leftlowarm.zRot = -0.0872665F - (float) Math.sin((float)(10.0-anim.customFloat+0F)/5F * (float)Math.PI);
        } else {
        leftlowarm.zRot = -0.0872665F;
        }
        }
        rightlowarmPivot.xRot = rightlowarm.xRot - 2.617994F;
        rightlowarmPivot.zRot = rightlowarm.zRot - 0.0872665F;
        leftlowarmPivot.xRot = leftlowarm.xRot - 2.617994F;
        leftlowarmPivot.zRot = leftlowarm.zRot + 0.0872665F;
    }
}
