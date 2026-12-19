package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelBloodveld. */
public final class BloodveldMobModel extends WildyMobModel {
    public BloodveldMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition Tongue1 = root.addOrReplaceChild("Tongue1", CubeListBuilder.create().texOffs(0, 50).addBox(-1F, -1F, -3F, 2, 2, 3),
                PartPose.offsetAndRotation(0.0F, 11.0F, -15.0F, 0F, 0F, 0F));
        PartDefinition Tongue2 = Tongue1.addOrReplaceChild("Tongue2", CubeListBuilder.create().texOffs(0, 50).addBox(-1F, -1F, -3F, 2, 2, 3),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 0F, 0F, 0F));
        PartDefinition Tongue3 = Tongue2.addOrReplaceChild("Tongue3", CubeListBuilder.create().texOffs(0, 55).addBox(-0.5F, -0.5F, -3F, 1, 1, 3),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 0F, 0F, 0F));
        Tongue3.addOrReplaceChild("Tongue4", CubeListBuilder.create().texOffs(0, 59).addBox(-0.5F, -0.5F, -3F, 1, 1, 3),
                PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(0, 0).addBox(-11F, -6F, 0F, 22, 12, 26),
                PartPose.offsetAndRotation(0.0F, 11.0F, -13.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg11", CubeListBuilder.create().texOffs(96, 0).addBox(0F, -2.5F, -2.5F, 9, 5, 5),
                PartPose.offsetAndRotation(10.0F, 11.0F, -9.0F, 0F, 0F, 0.5235988F));
        root.addOrReplaceChild("Neck", CubeListBuilder.create().texOffs(0, 38).addBox(-9F, -5F, -2F, 18, 10, 2),
                PartPose.offsetAndRotation(0.0F, 11.0F, -13.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Mouth1", CubeListBuilder.create().texOffs(40, 38).addBox(-4F, -3F, -2F, 8, 1, 2),
                PartPose.offsetAndRotation(0.0F, 11.0F, -15.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg21", CubeListBuilder.create().texOffs(96, 0).addBox(0F, -2.5F, -2.5F, 9, 5, 5),
                PartPose.offsetAndRotation(10.0F, 11.0F, 8.0F, 0F, 0F, 0.5235988F));
        root.addOrReplaceChild("Leg31", CubeListBuilder.create().texOffs(96, 0).addBox(-9F, -2.5F, -2.5F, 9, 5, 5),
                PartPose.offsetAndRotation(-10.0F, 11.0F, -9.0F, 0F, 0F, -0.5235988F));
        root.addOrReplaceChild("Leg41", CubeListBuilder.create().texOffs(96, 0).addBox(-9F, -2.5F, -2.5F, 9, 5, 5),
                PartPose.offsetAndRotation(-10.0F, 11.0F, 8.0F, 0F, 0F, -0.5235988F));
        root.addOrReplaceChild("Leg12", CubeListBuilder.create().texOffs(96, 10).addBox(5F, 2.3F, -2.5F, 4, 11, 5),
                PartPose.offsetAndRotation(10.0F, 11.0F, -9.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg22", CubeListBuilder.create().texOffs(96, 10).addBox(5F, 2.3F, -2.5F, 4, 11, 5),
                PartPose.offsetAndRotation(10.0F, 11.0F, 8.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg42", CubeListBuilder.create().texOffs(96, 10).addBox(-9F, 2.3F, -2.5F, 4, 11, 5),
                PartPose.offsetAndRotation(-10.0F, 11.0F, 8.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Leg32", CubeListBuilder.create().texOffs(96, 10).addBox(-9F, 2.3F, -2.5F, 4, 11, 5),
                PartPose.offsetAndRotation(-10.0F, 11.0F, -9.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Mouth2", CubeListBuilder.create().texOffs(40, 41).addBox(-4F, 2F, -2F, 8, 1, 2),
                PartPose.offsetAndRotation(0.0F, 11.0F, -15.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Mouth3", CubeListBuilder.create().texOffs(46, 44).addBox(-5F, -3F, -2F, 1, 6, 2),
                PartPose.offsetAndRotation(0.0F, 11.0F, -15.0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Mouth4", CubeListBuilder.create().texOffs(40, 44).addBox(4F, -3F, -2F, 1, 6, 2),
                PartPose.offsetAndRotation(0.0F, 11.0F, -15.0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart Leg11 = part(root(), "Leg11");
        ModelPart Leg21 = part(root(), "Leg21");
        ModelPart Leg31 = part(root(), "Leg31");
        ModelPart Leg41 = part(root(), "Leg41");
        ModelPart Leg12 = part(root(), "Leg12");
        ModelPart Leg22 = part(root(), "Leg22");
        ModelPart Leg42 = part(root(), "Leg42");
        ModelPart Leg32 = part(root(), "Leg32");
        ModelPart Tongue1 = part(root(), "Tongue1");
        ModelPart Tongue2 = part(Tongue1, "Tongue2");
        ModelPart Tongue3 = part(Tongue2, "Tongue3");
        ModelPart Tongue4 = part(Tongue3, "Tongue4");
        float angle = (float) Math.sin(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        if(angle > 0){
        angle = 0;
        }
        float angle2 = (float) Math.sin((float)(anim.limbSwing + Math.PI) * 0.6662F) * 1.4F * anim.limbSwingAmount;
        if(angle2 > 0){
        angle2 = 0;
        }
        float angle3 = (float) Math.sin((float)(anim.limbSwing) * 0.6662F) * 1.4F * anim.limbSwingAmount;
        if(angle3 < 0){
        angle3 = 0;
        }
        float angle4 = (float) Math.sin((float)(anim.limbSwing + Math.PI) * 0.6662F) * 1.4F * anim.limbSwingAmount;
        if(angle4 < 0){
        angle4 = 0;
        }
        Leg11.zRot = 0.5235988F + angle;
        Leg12.zRot = angle;
        Leg21.zRot = 0.5235988F + angle2;
        Leg22.zRot = angle2;
        Leg31.zRot = -0.5235988F + angle3;
        Leg32.zRot = angle3;
        Leg41.zRot = -0.5235988F + angle4;
        Leg42.zRot = angle4;
        Leg11.yRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Leg12.yRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Leg21.yRot = -(float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Leg22.yRot = -(float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Leg31.yRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Leg32.yRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Leg41.yRot = -(float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Leg42.yRot = -(float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        Tongue1.yRot = anim.netHeadYaw / (180F / (float)Math.PI) / 8;
        Tongue1.xRot = anim.headPitch / (180F / (float)Math.PI) / 8;
        Tongue2.yRot = anim.netHeadYaw / (180F / (float)Math.PI) / 4;
        Tongue2.xRot = anim.headPitch / (180F / (float)Math.PI) / 4;
        Tongue3.yRot = anim.netHeadYaw / (180F / (float)Math.PI) / 2;
        Tongue3.xRot = anim.headPitch / (180F / (float)Math.PI) / 2;
        Tongue4.yRot = anim.netHeadYaw / (180F / (float)Math.PI) ;
        Tongue4.xRot = anim.headPitch / (180F / (float)Math.PI) ;
    }
}
