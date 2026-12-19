package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelRSDragon. */
public final class RSDragonMobModel extends WildyMobModel {
    public RSDragonMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("WingWeb11", CubeListBuilder.create().texOffs(113, 97).addBox(0F, 0F, 0F, 31, 0, 25),
                PartPose.offsetAndRotation(26F, 2F, -11F, 0F, 0F, 0F));
        root.addOrReplaceChild("WingWeb22", CubeListBuilder.create().texOffs(390, 65).addBox(-18F, 0F, -3F, 18, 0, 24),
                PartPose.offsetAndRotation(-8F, 2F, -8F, 0F, 0F, 0F));
        root.addOrReplaceChild("WingMidBone1", CubeListBuilder.create().texOffs(285, 100).addBox(-0.5F, -0.5F, 0F, 1, 0, 24),
                PartPose.offsetAndRotation(-26F, 2.5F, -11F, 0F, 0F, 0F));
        root.addOrReplaceChild("WingJoint1", CubeListBuilder.create().texOffs(205, 0).addBox(-1.5F, 0F, 0F, 3, 4, 8),
                PartPose.offsetAndRotation(8.5F, 3F, -3F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("WingJoint2", CubeListBuilder.create().texOffs(205, 0).addBox(-2F, -3F, -5F, 3, 4, 8),
                PartPose.offsetAndRotation(-8F, 4F, -8F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("Belly", CubeListBuilder.create().texOffs(111, 0).addBox(-8F, 0F, 0F, 16, 3, 30),
                PartPose.offsetAndRotation(0F, 10F, -12F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body1", CubeListBuilder.create().texOffs(230, 0).addBox(-10F, 0F, 0F, 20, 5, 32),
                PartPose.offsetAndRotation(0F, 5F, -14F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body2", CubeListBuilder.create().texOffs(340, 0).addBox(-8F, 0F, 0F, 16, 4, 28),
                PartPose.offsetAndRotation(0F, 1F, -11F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body3", CubeListBuilder.create().texOffs(430, 0).addBox(-5F, 0F, 0F, 10, 2, 28),
                PartPose.offsetAndRotation(0F, -1F, -12F, 0F, 0F, 0F));
        root.addOrReplaceChild("Rear", CubeListBuilder.create().texOffs(0, 40).addBox(-6F, -5F, 0F, 12, 10, 5),
                PartPose.offsetAndRotation(0F, 7F, 16F, -0.1115358F, 0F, 0F));
        root.addOrReplaceChild("Spine1", CubeListBuilder.create().texOffs(205, 15).addBox(-0.5F, 0F, 0F, 1, 4, 3),
                PartPose.offsetAndRotation(0F, 0F, -11F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("Spine2", CubeListBuilder.create().texOffs(205, 15).addBox(-0.5F, 0F, 0F, 1, 4, 4),
                PartPose.offsetAndRotation(0F, 0F, -4F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("Spine3", CubeListBuilder.create().texOffs(205, 15).addBox(-0.5F, 0F, 0F, 1, 4, 4),
                PartPose.offsetAndRotation(0F, 0F, 2F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("Spine4", CubeListBuilder.create().texOffs(205, 15).addBox(-0.5F, 0F, 0F, 1, 4, 4),
                PartPose.offsetAndRotation(0F, 0F, 8F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("Spine5", CubeListBuilder.create().texOffs(205, 15).addBox(-0.5F, 0F, 0F, 1, 4, 4),
                PartPose.offsetAndRotation(0F, 0F, 14F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("Spine6", CubeListBuilder.create().texOffs(205, 15).addBox(-0.5F, 0F, 0F, 1, 4, 4),
                PartPose.offsetAndRotation(0F, 3F, 19F, -2.974297F, 0F, 0F));
        root.addOrReplaceChild("SideNeck1", CubeListBuilder.create().texOffs(205, 27).addBox(0F, 0F, 0F, 1, 4, 3),
                PartPose.offsetAndRotation(4F, 1F, -14F, 0F, 0F, 0F));
        root.addOrReplaceChild("SideNeck2", CubeListBuilder.create().texOffs(205, 27).addBox(-1F, 0F, 0F, 1, 4, 3),
                PartPose.offsetAndRotation(-4F, 1F, -14F, 0F, 0F, 0F));
        root.addOrReplaceChild("Neck1", CubeListBuilder.create().texOffs(40, 40).addBox(-4F, -3F, 0F, 8, 6, 12),
                PartPose.offsetAndRotation(0F, 3F, -13F, 2.565634F, 0F, 0F));
        root.addOrReplaceChild("Neck2", CubeListBuilder.create().texOffs(85, 40).addBox(-3F, -2.5F, 0F, 6, 5, 12),
                PartPose.offsetAndRotation(0F, -2.5F, -22F, 2.899932F, 0F, 0F));
        root.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(125, 40).addBox(-2F, -2.5F, 0F, 4, 5, 7),
                PartPose.offsetAndRotation(0F, -5.5F, -30F, 3.141593F, 0F, 0F));
        root.addOrReplaceChild("UpperJaw", CubeListBuilder.create().texOffs(150, 40).addBox(-2F, -0.5F, 0F, 4, 2, 5),
                PartPose.offsetAndRotation(0F, -5F, -35.5F, -3.141593F, 0F, 0F));
        root.addOrReplaceChild("LowerJaw", CubeListBuilder.create().texOffs(150, 50).addBox(-1.5F, -0.5F, 0F, 3, 1, 7),
                PartPose.offsetAndRotation(0F, -3.5F, -35.8F, -2.992878F, 0F, 0F));
        root.addOrReplaceChild("Nose", CubeListBuilder.create().texOffs(215, 30).addBox(-1.5F, -0.5F, 0F, 3, 1, 3),
                PartPose.offsetAndRotation(0F, -5F, -40F, -2.992878F, 0F, 0F));
        root.addOrReplaceChild("NoseTop", CubeListBuilder.create().texOffs(215, 25).addBox(-1.5F, 0F, 0F, 3, 0, 4),
                PartPose.offsetAndRotation(0F, -6.4F, -39.3F, -2.806985F, 0F, 0F));
        root.addOrReplaceChild("SideNoseAndFrontTeeth1", CubeListBuilder.create().texOffs(220, 15).addBox(0F, 0F, 0F, 0, 2, 3),
                PartPose.offsetAndRotation(1.4F, -4.2F, -39.5F, -2.806978F, 0F, 0F));
        root.addOrReplaceChild("SideNoseAndFrontTeeth2", CubeListBuilder.create().texOffs(220, 15).addBox(0F, 0F, 0F, 0, 2, 3),
                PartPose.offsetAndRotation(-1.4F, -4.2F, -39.5F, -2.806978F, 0F, 0F));
        root.addOrReplaceChild("BackTeeth1", CubeListBuilder.create().texOffs(75, 30).addBox(0F, 0F, 0F, 0, 2, 3),
                PartPose.offsetAndRotation(1.7F, -4F, -37F, -3.141593F, 0F, 0F));
        root.addOrReplaceChild("BackTeeth2", CubeListBuilder.create().texOffs(75, 30).addBox(0F, 0F, 0F, 0, 2, 3),
                PartPose.offsetAndRotation(-1.4F, -4F, -37F, -3.141593F, 0F, 0F));
        root.addOrReplaceChild("Eye1", CubeListBuilder.create().texOffs(85, 30).addBox(0F, 0F, 0F, 0, 1, 4),
                PartPose.offsetAndRotation(1.9F, -7F, -35.8F, -2.769666F, 0.1858931F, -0.4635966F));
        root.addOrReplaceChild("Eye2", CubeListBuilder.create().texOffs(85, 30).addBox(0F, 0F, 0F, 0, 1, 4),
                PartPose.offsetAndRotation(-1.9F, -7F, -35.8F, -2.769663F, -0.185895F, 0.4635944F));
        root.addOrReplaceChild("EyeTop", CubeListBuilder.create().texOffs(75, 25).addBox(-1.5F, 0F, 0F, 3, 0, 4),
                PartPose.offsetAndRotation(0F, -7.6F, -36.7F, -2.806985F, 0F, 0F));
        root.addOrReplaceChild("FaceWeb12", CubeListBuilder.create().texOffs(175, 40).addBox(0F, 0F, 0F, 0, 4, 6),
                PartPose.offsetAndRotation(1.9F, -8F, -33F, -0.4274136F, 0.2602503F, -0.5379454F));
        root.addOrReplaceChild("FaceWeb22", CubeListBuilder.create().texOffs(175, 40).addBox(0F, 0F, 0F, 0, 4, 6),
                PartPose.offsetAndRotation(-1.9F, -8F, -33F, -0.4274136F, -0.260246F, 0.5379454F));
        root.addOrReplaceChild("FaceWeb11", CubeListBuilder.create().texOffs(190, 40).addBox(0F, 0F, 0F, 0, 4, 6),
                PartPose.offsetAndRotation(3.9F, -6F, -29F, -2.769666F, 0.2602503F, -0.5379454F));
        root.addOrReplaceChild("FaceWeb21", CubeListBuilder.create().texOffs(190, 40).addBox(0F, 0F, 0F, 0, 4, 6),
                PartPose.offsetAndRotation(-3.9F, -6F, -29F, -2.769663F, -0.260246F, 0.5379454F));
        root.addOrReplaceChild("FaceWebMiddle", CubeListBuilder.create().texOffs(190, 35).addBox(0F, 0F, 0F, 4, 0, 4),
                PartPose.offsetAndRotation(0F, -7F, -33F, 0.2602449F, -0.7482196F, -0.2504393F));
        root.addOrReplaceChild("UpperLeg21", CubeListBuilder.create().texOffs(205, 40).addBox(-1.5F, -2F, 0F, 3, 4, 10),
                PartPose.offsetAndRotation(-8.5F, 11F, -13F, -0.8179311F, 0F, 0F));
        root.addOrReplaceChild("LowerLeg21", CubeListBuilder.create().texOffs(235, 40).addBox(-1.5F, -10F, -2F, 3, 3, 9),
                PartPose.offsetAndRotation(-8.5F, 11F, -13F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("FootBase21", CubeListBuilder.create().texOffs(260, 40).addBox(-1.5F, 11F, -5F, 3, 1, 7),
                PartPose.offsetAndRotation(-8.5F, 11F, -13F, 0F, 0F, 0F));
        root.addOrReplaceChild("FootTop21", CubeListBuilder.create().texOffs(260, 50).addBox(-1.5F, 10F, -3F, 3, 1, 5),
                PartPose.offsetAndRotation(-8.5F, 11F, -13F, 0F, 0F, 0F));
        root.addOrReplaceChild("UpperLeg11", CubeListBuilder.create().texOffs(205, 40).addBox(-1.5F, -2F, 0F, 3, 4, 10),
                PartPose.offsetAndRotation(8.5F, 11F, -13F, -0.8179311F, 0F, 0F));
        root.addOrReplaceChild("LowerLeg11", CubeListBuilder.create().texOffs(235, 40).addBox(-1.5F, -10F, -2F, 3, 3, 9),
                PartPose.offsetAndRotation(8.5F, 11F, -13F, -2.416618F, 0F, 0F));
        root.addOrReplaceChild("FootBase11", CubeListBuilder.create().texOffs(260, 40).addBox(-1.5F, 11F, -5F, 3, 1, 7),
                PartPose.offsetAndRotation(8.5F, 11F, -13F, 0F, 0F, 0F));
        root.addOrReplaceChild("FootTop11", CubeListBuilder.create().texOffs(260, 50).addBox(-1.5F, 10F, -3F, 3, 1, 5),
                PartPose.offsetAndRotation(8.5F, 11F, -13F, 0F, 0F, 0F));
        root.addOrReplaceChild("UpperLeg12", CubeListBuilder.create().texOffs(285, 40).addBox(-2F, -2.5F, -10F, 4, 5, 10),
                PartPose.offsetAndRotation(10F, 10F, 15.5F, 1.101889F, 0F, 0F));
        root.addOrReplaceChild("LowerLeg12", CubeListBuilder.create().texOffs(320, 40).addBox(-1.5F, 5F, -2F, 3, 4, 11),
                PartPose.offsetAndRotation(10F, 10F, 15.5F, -0.4786337F, 0F, 0F));
        root.addOrReplaceChild("FootBase12", CubeListBuilder.create().texOffs(350, 40).addBox(-1.5F, 12F, -4F, 3, 1, 9),
                PartPose.offsetAndRotation(10F, 10F, 15.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("FootTop12", CubeListBuilder.create().texOffs(350, 51).addBox(-1.5F, 11F, -2F, 3, 1, 7),
                PartPose.offsetAndRotation(10F, 10F, 15.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("UpperLeg22", CubeListBuilder.create().texOffs(285, 40).addBox(-2F, -2.5F, -10F, 4, 5, 10),
                PartPose.offsetAndRotation(-10F, 10F, 15.5F, 1.101896F, 0F, 0F));
        root.addOrReplaceChild("LowerLeg22", CubeListBuilder.create().texOffs(320, 40).addBox(-1.5F, 6F, -2F, 3, 4, 11),
                PartPose.offsetAndRotation(-10F, 10F, 15.5F, -0.4786337F, 0F, 0F));
        root.addOrReplaceChild("FootBase22", CubeListBuilder.create().texOffs(350, 40).addBox(-1.5F, 12F, -4F, 3, 1, 9),
                PartPose.offsetAndRotation(-10F, 10F, 15.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("FootTop22", CubeListBuilder.create().texOffs(350, 51).addBox(-1.5F, 11F, -2F, 3, 1, 7),
                PartPose.offsetAndRotation(-10F, 10F, 15.5F, 0F, 0F, 0F));
        root.addOrReplaceChild("WingMidBone2", CubeListBuilder.create().texOffs(230, 100).addBox(-0.5F, -0.5F, 0F, 1, 0, 24),
                PartPose.offsetAndRotation(26F, 2.5F, -11F, 0F, 0F, 0F));
        root.addOrReplaceChild("WingWeb12", CubeListBuilder.create().texOffs(390, 36).addBox(0F, 0F, -3F, 18, 0, 24),
                PartPose.offsetAndRotation(8F, 2F, -8F, 0F, 0F, 0F));
        root.addOrReplaceChild("WingWeb21", CubeListBuilder.create().texOffs(0, 93).addBox(-31F, 0F, 0F, 31, 0, 25),
                PartPose.offsetAndRotation(-26F, 2F, -11F, 0F, 0F, 0F));
        root.addOrReplaceChild("Tail1", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, 0F, 0F, 8, 6, 11),
                PartPose.offsetAndRotation(0F, 3F, 17F, -0.5055611F, 0F, 0F));
        root.addOrReplaceChild("Tail2", CubeListBuilder.create().texOffs(40, 0).addBox(-2.5F, -2.5F, 0F, 5, 5, 10),
                PartPose.offsetAndRotation(0F, 10.96667F, 24F, -0.463431F, 0F, 0F));
        root.addOrReplaceChild("Tail3", CubeListBuilder.create().texOffs(75, 0).addBox(-2F, -2F, 0F, 4, 4, 11),
                PartPose.offsetAndRotation(0F, 15F, 32F, -0.6740814F, 0F, 0F));
        root.addOrReplaceChild("Tail4", CubeListBuilder.create().texOffs(0, 19).addBox(-1.5F, -1.5F, 0F, 3, 3, 6),
                PartPose.offsetAndRotation(0F, 21F, 39F, -0.4213009F, 0F, 0F));
        root.addOrReplaceChild("Tail5", CubeListBuilder.create().texOffs(20, 19).addBox(-1F, -1F, 0F, 2, 2, 5),
                PartPose.offsetAndRotation(0F, 23F, 44F, -0.2106504F, 0F, 0F));
        root.addOrReplaceChild("Tail6", CubeListBuilder.create().texOffs(0, 31).addBox(-0.5F, -0.5F, 0F, 1, 1, 5),
                PartPose.offsetAndRotation(0F, 24F, 48F, -0.2106504F, 0F, 0F));
        return LayerDefinition.create(mesh, 512, 128);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart UpperLeg21 = part(root(), "UpperLeg21");
        ModelPart LowerLeg21 = part(root(), "LowerLeg21");
        ModelPart FootBase21 = part(root(), "FootBase21");
        ModelPart FootTop21 = part(root(), "FootTop21");
        ModelPart UpperLeg11 = part(root(), "UpperLeg11");
        ModelPart LowerLeg11 = part(root(), "LowerLeg11");
        ModelPart FootBase11 = part(root(), "FootBase11");
        ModelPart FootTop11 = part(root(), "FootTop11");
        ModelPart UpperLeg12 = part(root(), "UpperLeg12");
        ModelPart LowerLeg12 = part(root(), "LowerLeg12");
        ModelPart FootBase12 = part(root(), "FootBase12");
        ModelPart FootTop12 = part(root(), "FootTop12");
        ModelPart UpperLeg22 = part(root(), "UpperLeg22");
        ModelPart LowerLeg22 = part(root(), "LowerLeg22");
        ModelPart FootBase22 = part(root(), "FootBase22");
        ModelPart FootTop22 = part(root(), "FootTop22");
        UpperLeg12.xRot = 1.101896F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        LowerLeg12.xRot = -0.4786337F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        FootTop12.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        FootBase12.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        UpperLeg22.xRot = 1.101896F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        LowerLeg22.xRot = -0.4786337F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        FootTop22.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        FootBase22.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        UpperLeg11.xRot = -0.8179311F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        LowerLeg11.xRot = -2.416618F + (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        FootTop11.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        FootBase11.xRot = (float) Math.cos(anim.limbSwing * 0.6662F + (float)Math.PI) * 1.4F * anim.limbSwingAmount;
        UpperLeg21.xRot = -0.8179311F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        LowerLeg21.xRot = -2.416618F + (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        FootTop21.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        FootBase21.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
    }
}
