package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelWerewolf. */
public final class WerewolfMobModel extends WildyMobModel {
    public WerewolfMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(96, 16).addBox(-4F, -8F, -7F, 8, 8, 8),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0.0698132F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(72, 47).addBox(-4F, -3F, -2F, 8, 13, 4),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.0349066F, 0F, 0F));
        root.addOrReplaceChild("rightarm", CubeListBuilder.create().texOffs(96, 46).addBox(-3F, -2F, -2F, 4, 14, 4),
                PartPose.offsetAndRotation(-6F, -1F, 0F, 0F, 0F, 0.0872665F));
        root.addOrReplaceChild("leftarm", CubeListBuilder.create().texOffs(96, 46).addBox(-1F, -2F, -2F, 4, 14, 4),
                PartPose.offsetAndRotation(6F, -1F, 0F, 0F, 0F, -0.0872665F));
        root.addOrReplaceChild("rightleg", CubeListBuilder.create().texOffs(112, 46).addBox(-2F, 0F, -1.7F, 4, 14, 4),
                PartPose.offsetAndRotation(-2F, 10F, 0F, 0F, 0F, 0.0349066F));
        root.addOrReplaceChild("leftleg", CubeListBuilder.create().texOffs(112, 46).addBox(-2F, 0F, -1.7F, 4, 14, 4),
                PartPose.offsetAndRotation(2F, 10F, 0F, 0F, 0F, -0.0349066F));
        root.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(81, 0).addBox(-2F, -4F, -12F, 4, 2, 6),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0.0698132F, 0F, 0F));
        root.addOrReplaceChild("leftear", CubeListBuilder.create().texOffs(86, 24).addBox(2F, -11F, -2F, 2, 3, 2),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0.0698132F, 0F, 0F));
        root.addOrReplaceChild("rightear", CubeListBuilder.create().texOffs(86, 24).addBox(-4F, -11F, -2F, 2, 3, 2),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0.0698132F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(80, 16).addBox(-1F, -1F, 0F, 2, 2, 5),
                PartPose.offsetAndRotation(0F, 9F, 1.5F, 0.4886922F, 0F, 0F));
        root.addOrReplaceChild("rightthumb", CubeListBuilder.create().texOffs(72, 20).addBox(-3.5F, 9F, 5F, 0, 2, 1),
                PartPose.offsetAndRotation(-5F, -1F, 0F, -0.6806784F, 0F, 0.0872665F));
        root.addOrReplaceChild("leftthumb", CubeListBuilder.create().texOffs(72, 20).addBox(2.5F, 9F, 5F, 0, 2, 1),
                PartPose.offsetAndRotation(6F, -1F, 0F, -0.6806784F, 0F, -0.0872665F));
        root.addOrReplaceChild("rightclaw1", CubeListBuilder.create().texOffs(72, 31).addBox(-4F, 11F, 1F, 1, 6, 0),
                PartPose.offsetAndRotation(-5F, -1F, 0F, 0F, 0F, 0.0872665F));
        root.addOrReplaceChild("rightclaw2", CubeListBuilder.create().texOffs(72, 31).addBox(-4F, 11F, 0F, 1, 6, 0),
                PartPose.offsetAndRotation(-5F, -1F, 0F, 0F, 0F, 0.0872665F));
        root.addOrReplaceChild("rightclaw3", CubeListBuilder.create().texOffs(72, 31).addBox(-4F, 11F, -1F, 1, 6, 0),
                PartPose.offsetAndRotation(-5F, -1F, 0F, 0F, 0F, 0.0872665F));
        root.addOrReplaceChild("leftclaw1", CubeListBuilder.create().texOffs(72, 31).addBox(3F, 11F, 1F, 1, 6, 0),
                PartPose.offsetAndRotation(5F, -1F, 0F, 0F, 0F, -0.0872665F));
        root.addOrReplaceChild("leftclaw2", CubeListBuilder.create().texOffs(72, 31).addBox(3F, 11F, 0F, 1, 6, 0),
                PartPose.offsetAndRotation(5F, -1F, 0F, 0F, 0F, -0.0872665F));
        root.addOrReplaceChild("leftclaw3", CubeListBuilder.create().texOffs(72, 31).addBox(3F, 11F, -1F, 1, 6, 0),
                PartPose.offsetAndRotation(5F, -1F, 0F, 0F, 0F, -0.0872665F));
        root.addOrReplaceChild("upperbody", CubeListBuilder.create().texOffs(80, 32).addBox(-9F, -4F, -3F, 18, 8, 6),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.1047198F, 0F, 0F));
        root.addOrReplaceChild("lowerjaw", CubeListBuilder.create().texOffs(104, 0).addBox(-2F, -1F, -12F, 4, 1, 6),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0.0698132F, 0F, 0F));
        root.addOrReplaceChild("backjaw", CubeListBuilder.create().texOffs(105, 9).addBox(-2F, -5F, -7.5F, 4, 2, 2),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0.3839724F, 0F, 0F));
        root.addOrReplaceChild("bipedHead", CubeListBuilder.create().texOffs(0,0).addBox(-4,-8,-4,8,8,8), PartPose.offset(0,0,0));
        root.addOrReplaceChild("bipedBody", CubeListBuilder.create().texOffs(16,16).addBox(-4,0,-2,8,12,4), PartPose.offset(0,0,0));
        root.addOrReplaceChild("bipedRightArm", CubeListBuilder.create().texOffs(40,16).addBox(-3,-2,-2,4,12,4), PartPose.offset(-5,2,0));
        root.addOrReplaceChild("bipedLeftArm", CubeListBuilder.create().texOffs(40,16).addBox(-1,-2,-2,4,12,4), PartPose.offset(5,2,0));
        root.addOrReplaceChild("bipedRightLeg", CubeListBuilder.create().texOffs(0,16).addBox(-2,0,-2,4,12,4), PartPose.offset(-2,12,0));
        root.addOrReplaceChild("bipedLeftLeg", CubeListBuilder.create().texOffs(0,16).addBox(-2,0,-2,4,12,4), PartPose.offset(2,12,0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart head = part(root(), "head");
        ModelPart body = part(root(), "body");
        ModelPart rightarm = part(root(), "rightarm");
        ModelPart leftarm = part(root(), "leftarm");
        ModelPart rightleg = part(root(), "rightleg");
        ModelPart leftleg = part(root(), "leftleg");
        ModelPart snout = part(root(), "snout");
        ModelPart leftear = part(root(), "leftear");
        ModelPart rightear = part(root(), "rightear");
        ModelPart tail = part(root(), "tail");
        ModelPart rightthumb = part(root(), "rightthumb");
        ModelPart leftthumb = part(root(), "leftthumb");
        ModelPart rightclaw1 = part(root(), "rightclaw1");
        ModelPart rightclaw2 = part(root(), "rightclaw2");
        ModelPart rightclaw3 = part(root(), "rightclaw3");
        ModelPart leftclaw1 = part(root(), "leftclaw1");
        ModelPart leftclaw2 = part(root(), "leftclaw2");
        ModelPart leftclaw3 = part(root(), "leftclaw3");
        ModelPart upperbody = part(root(), "upperbody");
        ModelPart lowerjaw = part(root(), "lowerjaw");
        ModelPart backjaw = part(root(), "backjaw");
        ModelPart bipedHead = part(root(), "bipedHead");
        ModelPart bipedBody = part(root(), "bipedBody");
        ModelPart bipedRightArm = part(root(), "bipedRightArm");
        ModelPart bipedLeftArm = part(root(), "bipedLeftArm");
        ModelPart bipedRightLeg = part(root(), "bipedRightLeg");
        ModelPart bipedLeftLeg = part(root(), "bipedLeftLeg");
        bipedHead.yRot = anim.netHeadYaw * 0.017453292F;
        bipedHead.xRot = anim.headPitch * 0.017453292F;
        bipedRightLeg.xRot = (float) Math.cos(anim.limbSwing * 0.6662F) * 1.4F * anim.limbSwingAmount;
        bipedLeftLeg.xRot = -bipedRightLeg.xRot;
        bipedRightArm.xRot = -(float) Math.cos(anim.limbSwing * 0.6662F) * anim.limbSwingAmount;
        bipedLeftArm.xRot = -bipedRightArm.xRot;
        rightleg.xRot = bipedRightLeg.xRot;
        leftleg.xRot = bipedLeftLeg.xRot;
        rightarm.xRot = bipedRightArm.xRot;
        leftarm.xRot = bipedLeftArm.xRot;
        rightclaw1.xRot = bipedRightArm.xRot;
        leftclaw1.xRot = bipedLeftArm.xRot;
        rightclaw2.xRot = bipedRightArm.xRot;
        leftclaw2.xRot = bipedLeftArm.xRot;
        rightclaw3.xRot = bipedRightArm.xRot;
        leftclaw3.xRot = bipedLeftArm.xRot;
        rightthumb.xRot = -0.6806784F + bipedRightArm.xRot;
        leftthumb.xRot = -0.6806784F + bipedLeftArm.xRot;
        head.visible = anim.flagA;
        body.visible = anim.flagA;
        rightarm.visible = anim.flagA;
        leftarm.visible = anim.flagA;
        rightleg.visible = anim.flagA;
        leftleg.visible = anim.flagA;
        snout.visible = anim.flagA;
        leftear.visible = anim.flagA;
        rightear.visible = anim.flagA;
        tail.visible = anim.flagA;
        rightthumb.visible = anim.flagA;
        leftthumb.visible = anim.flagA;
        rightclaw1.visible = anim.flagA;
        rightclaw2.visible = anim.flagA;
        rightclaw3.visible = anim.flagA;
        leftclaw1.visible = anim.flagA;
        leftclaw2.visible = anim.flagA;
        leftclaw3.visible = anim.flagA;
        upperbody.visible = anim.flagA;
        lowerjaw.visible = anim.flagA;
        backjaw.visible = anim.flagA;
        bipedHead.visible = !anim.flagA;
        bipedBody.visible = !anim.flagA;
        bipedRightArm.visible = !anim.flagA;
        bipedLeftArm.visible = !anim.flagA;
        bipedRightLeg.visible = !anim.flagA;
        bipedLeftLeg.visible = !anim.flagA;
    }
}
