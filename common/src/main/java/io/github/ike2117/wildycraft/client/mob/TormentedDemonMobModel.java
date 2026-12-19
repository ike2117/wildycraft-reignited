package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelTormentedDemon. */
public final class TormentedDemonMobModel extends WildyMobModel {
    public TormentedDemonMobModel() {
        super(layer().bakeRoot());
    }

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(88, 17).addBox(-7.5F, -14F, -7.5F, 15, 14, 15),
                PartPose.offsetAndRotation(1F, -45F, -0.5F, 0.1047198F, 0F, 0F));
        root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(67, 58).addBox(-12.5F, -45F, -2F, 27, 11, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.1396263F, 0F, 0F));
        root.addOrReplaceChild("rightuparm", CubeListBuilder.create().texOffs(196, 82).addBox(-6F, -1F, -3F, 6, 18, 6),
                PartPose.offsetAndRotation(-12.5F, -43F, 0F, 0F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftuparm", CubeListBuilder.create().texOffs(159, 78).addBox(0F, -2F, -3F, 8, 19, 8),
                PartPose.offsetAndRotation(14.5F, -43F, 0F, 0F, 0F, -0.0523599F));
        root.addOrReplaceChild("rightthigh", CubeListBuilder.create().texOffs(43, 143).addBox(-5F, 0F, -5F, 8, 19, 8),
                PartPose.offsetAndRotation(-5F, -18F, 2F, -0.2617994F, -0.1919862F, 0F));
        root.addOrReplaceChild("leftthigh", CubeListBuilder.create().texOffs(90, 143).addBox(-4.5F, 0F, -5F, 7, 19, 7),
                PartPose.offsetAndRotation(7F, -18F, 2F, -0.4014257F, 0F, 0F));
        root.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(91, 100).addBox(-7F, -36F, -4.8F, 16, 19, 14),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("right_lowarm", CubeListBuilder.create().texOffs(196, 112).addBox(-6F, -35F, -7F, 6, 19, 6),
                PartPose.offsetAndRotation(-12.5F, -43F, 0F, 2.932153F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftlowarm", CubeListBuilder.create().texOffs(161, 109).addBox(1.5F, -35F, -13F, 7, 24, 7),
                PartPose.offsetAndRotation(13.5F, -43F, 0F, 2.565634F, 0F, -0.0523599F));
        root.addOrReplaceChild("lefthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(-12F, -14F, 1F, 4, 8, 4),
                PartPose.offsetAndRotation(1F, -45F, -0.5F, 0.2094395F, 0F, 1.570796F));
        root.addOrReplaceChild("lefthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(-12F, -23F, 1.1F, 3, 9, 3),
                PartPose.offsetAndRotation(1F, -45F, -0.5F, 0.1919862F, 0F, 1.570796F));
        root.addOrReplaceChild("leftgauntlet", CubeListBuilder.create().texOffs(200, 150).addBox(-0.5F, -38F, -14F, 9, 12, 9),
                PartPose.offsetAndRotation(14.5F, -43F, 0F, 2.565634F, 0F, -0.0523599F));
        root.addOrReplaceChild("righthorn1", CubeListBuilder.create().texOffs(55, 38).addBox(-12F, 6F, 1F, 4, 8, 4),
                PartPose.offsetAndRotation(1F, -45F, -0.5F, -0.2094395F, 0F, 1.570796F));
        root.addOrReplaceChild("righthorn2", CubeListBuilder.create().texOffs(56, 23).addBox(8.8F, -21F, 1.1F, 3, 9, 3),
                PartPose.offsetAndRotation(1F, -45F, -0.5F, 0.1919862F, 0F, -1.570796F));
        root.addOrReplaceChild("rightgauntlet", CubeListBuilder.create().texOffs(152, 145).addBox(-7.5F, -42F, -8.5F, 9, 12, 9),
                PartPose.offsetAndRotation(-12.5F, -43F, 0F, 2.932153F, 0F, 0.0523599F));
        root.addOrReplaceChild("rightlowerleg", CubeListBuilder.create().texOffs(47, 175).addBox(-3.5F, 5.5F, -18.9F, 7, 15, 7),
                PartPose.offsetAndRotation(-5F, -18F, 2F, 0.7679449F, -0.1919862F, 0.0872665F));
        root.addOrReplaceChild("leftlowerleg", CubeListBuilder.create().texOffs(95, 175).addBox(-4F, 6.5F, -17.9F, 6, 12, 6),
                PartPose.offsetAndRotation(7F, -18F, 2F, 0.5759587F, 0F, 0F));
        root.addOrReplaceChild("leftankle", CubeListBuilder.create().texOffs(103, 197).addBox(-4F, 21F, -2F, 4, 17, 4),
                PartPose.offsetAndRotation(8F, -18F, 2F, -0.1919862F, 0F, 0F));
        root.addOrReplaceChild("lefthoof", CubeListBuilder.create().texOffs(92, 226).addBox(-7F, 37F, -13F, 10, 5, 10),
                PartPose.offsetAndRotation(8F, -18F, 2F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightankle", CubeListBuilder.create().texOffs(57, 201).addBox(-2F, 20F, 4F, 5, 17, 5),
                PartPose.offsetAndRotation(-6F, -18F, 2F, -0.2443461F, -0.0872665F, 0.0698132F));
        root.addOrReplaceChild("righthoof", CubeListBuilder.create().texOffs(49, 229).addBox(-7F, 36F, -10F, 10, 6, 10),
                PartPose.offsetAndRotation(-6F, -18F, 2F, 0F, -0.1047198F, 0F));
        root.addOrReplaceChild("rightshoulderplate", CubeListBuilder.create().texOffs(164, 36).addBox(-12F, -2F, -5F, 12, 10, 10),
                PartPose.offsetAndRotation(-12.5F, -43F, 0F, 0F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftshoulderplate", CubeListBuilder.create().texOffs(164, 36).addBox(0F, -3F, -4F, 17, 10, 10),
                PartPose.offsetAndRotation(14.5F, -43F, 0F, 0F, 0F, -0.0523599F));
        root.addOrReplaceChild("rightclaw2", CubeListBuilder.create().texOffs(200, 177).addBox(-10.5F, -52F, -2F, 3, 15, 0),
                PartPose.offsetAndRotation(-12.5F, -43F, 0F, 2.932153F, 0F, 0.0523599F));
        root.addOrReplaceChild("rightclaw1", CubeListBuilder.create().texOffs(200, 177).addBox(-10.5F, -52F, -6F, 3, 15, 0),
                PartPose.offsetAndRotation(-12.5F, -43F, 0F, 2.932153F, 0F, 0.0523599F));
        root.addOrReplaceChild("leftclaw1", CubeListBuilder.create().texOffs(200, 177).addBox(8.5F, -49F, -8F, 3, 15, 0),
                PartPose.offsetAndRotation(14.5F, -43F, 0F, 2.565634F, 0F, -0.0523599F));
        root.addOrReplaceChild("leftclaw2", CubeListBuilder.create().texOffs(200, 177).addBox(8.5F, -49F, -12F, 3, 15, 0),
                PartPose.offsetAndRotation(14.5F, -43F, 0F, 2.565634F, 0F, -0.0523599F));
        root.addOrReplaceChild("toprib", CubeListBuilder.create().texOffs(10, 105).addBox(-8F, -34F, -6F, 18, 2, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("bottomchestpiece", CubeListBuilder.create().texOffs(67, 87).addBox(-2.3F, -38F, -7F, 11, 8, 2),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, -0.2792527F));
        root.addOrReplaceChild("ribsegment", CubeListBuilder.create().texOffs(11, 104).addBox(0F, -33.3F, -7F, 2, 6, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rib2", CubeListBuilder.create().texOffs(10, 104).addBox(-8F, -29.3F, -6F, 18, 2, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rightrib3", CubeListBuilder.create().texOffs(10, 104).addBox(-8F, -25.3F, -6F, 8, 2, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("leftrib3", CubeListBuilder.create().texOffs(30, 105).addBox(2F, -25.3F, -6F, 8, 2, 16),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rib3segment", CubeListBuilder.create().texOffs(43, 118).addBox(0F, -25.3F, 9F, 2, 2, 1),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(160, 211).addBox(0F, -21F, -4F, 2, 2, 26),
                PartPose.offsetAndRotation(0F, 0F, 0F, -0.5585054F, 0F, 0F));
        root.addOrReplaceChild("meleeIcon", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -76F, -0F, 12, 12, 0),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("rangeIcon", CubeListBuilder.create().texOffs(0, 12).addBox(-5.0F, -76F, -0F, 12, 12, 0),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("mageIcon", CubeListBuilder.create().texOffs(0, 24).addBox(-5.0F, -76F, -0F, 12, 12, 0),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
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
        rightthigh.xRot = -0.2617994F + (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        leftthigh.xRot = -0.4014257F + (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
        rightlowerleg.xRot = 0.7679449F + (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        leftlowerleg.xRot = 0.5759587F + (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
        rightankle.xRot = -0.2443461F + (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        leftankle.xRot = -0.1919862F + (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
        righthoof.xRot = (float) Math.cos(anim.limbSwing * 0.2662F) * 0.8F * anim.limbSwingAmount;
        lefthoof.xRot = (float) Math.cos(anim.limbSwing * 0.2662F + (float)Math.PI) * 0.8F * anim.limbSwingAmount;
        float timer = anim.customFloat;
        float animation = anim.attackAnim;
        if (timer < 40) {
            if (timer > 25) {
                setRotationRightArmZ((float) ((-40.0 + (Math.sin((float)((timer-25) * Math.PI/30))) * 40)/180*Math.PI));
                setRotationRightArmX((float) ((-20.0 + (timer - 25))/180*Math.PI));
                setRotationLeftArmZ(-(float) ((-40.0 + (Math.sin((float)((timer-25) * Math.PI/30))) * 40)/180*Math.PI));
                setRotationLeftArmX((float) ((-20.0 + (timer - 25))/180*Math.PI));
                setRotationHeadX((float) ((20.0 - (timer - 25) * 20.0/15.0)/180*Math.PI));
            } else if (timer > 20) {
                setRotationRightArmZ((float) ((-40.0 + Math.random() * 2)/180*Math.PI));
                setRotationRightArmX((float) ((-20.0)/180*Math.PI));
                setRotationLeftArmZ(-(float) ((-40.0 + Math.random() * 2)/180*Math.PI));
                setRotationLeftArmX((float) ((-20.0)/180*Math.PI));
            } else if (timer > 10) {
                setRotationRightArmZ((float) ((-40.0 + (20 - timer) * 7)/180*Math.PI));
                setRotationRightArmX((float) ((-20.0)/180*Math.PI));
                setRotationLeftArmZ(-(float) ((-40.0 + (20 - timer) * 7)/180*Math.PI));
                setRotationLeftArmX((float) ((-20.0)/180*Math.PI));
                setRotationHeadX((float) ((20.0 - (20 - timer) * 4)/180*Math.PI));
            } else {
                setRotationRightArmZ((float) ((30.0 + Math.random() * 4)/180*Math.PI));
                setRotationRightArmX((float) ((-20.0)/180*Math.PI));
                setRotationLeftArmZ(-(float) ((30.0 + Math.random() * 4)/180*Math.PI));
                setRotationLeftArmX((float) ((-20.0)/180*Math.PI));
            }
        } else {
            if (timer >310) {
                setRotationRightArmZ((float) ((30.0 + Math.random() * 4)/180*Math.PI));
                setRotationRightArmX((float) ((-20.0)/180*Math.PI));
                setRotationLeftArmZ(-(float) ((30.0 + Math.random() * 4)/180*Math.PI));
                setRotationLeftArmX((float) ((-20.0)/180*Math.PI));
            } else {
                if (animation > 0) {
                    if (anim.variant == 2) {
                        setRotationHeadX((float) (((Math.sin((float)((animation) * Math.PI/10))) * 20)/180*Math.PI));
                    } else if (anim.variant == 0) {
                        if (animation > 20) {
                            setRotationRightArmX((float) ((-80.0 - (animation - 30) * 8.0)/180*Math.PI));
                        }
                    } else if (anim.variant == 1) {
                        setRotationLeftArmX((float) ((-40.0 + (animation - 10) * 4)/180*Math.PI));
                    }
                } else {
                    setRotationRightArmZ(0);
                    setRotationRightArmX(0);
                    setRotationLeftArmZ(0);
                    setRotationLeftArmX(0);
                    setRotationHeadX(0);
                }
            }
        }
    }

    private void setRotationLeftArmX(float x) {
        part(root(), "leftshoulderplate").xRot = x;
        part(root(), "leftuparm").xRot = x;
        part(root(), "leftlowarm").xRot = x + 2.565634F;
        part(root(), "leftgauntlet").xRot = x + 2.565634F;
        part(root(), "leftclaw1").xRot = x + 2.565634F;
        part(root(), "leftclaw2").xRot = x + 2.565634F;
    }

    private void setRotationLeftArmZ(float x) {
        part(root(), "leftshoulderplate").zRot = x - 0.0523599F;
        part(root(), "leftuparm").zRot = x - 0.0523599F;
        part(root(), "leftlowarm").zRot = x - 0.0523599F;
        part(root(), "leftgauntlet").zRot = x - 0.0523599F;
        part(root(), "leftclaw1").zRot = x - 0.0523599F;
        part(root(), "leftclaw2").zRot = x - 0.0523599F;
    }

    private void setRotationRightArmX(float x) {
        part(root(), "rightshoulderplate").xRot = x;
        part(root(), "rightuparm").xRot = x;
        part(root(), "right_lowarm").xRot = x + 2.932153F;
        part(root(), "rightgauntlet").xRot = x + 2.932153F;
        part(root(), "rightclaw1").xRot = x + 2.932153F;
        part(root(), "rightclaw2").xRot = x + 2.932153F;
    }

    private void setRotationRightArmZ(float x) {
        part(root(), "rightshoulderplate").zRot = x + 0.0523599F;
        part(root(), "rightuparm").zRot = x + 0.0523599F;
        part(root(), "right_lowarm").zRot = x + 0.0523599F;
        part(root(), "rightgauntlet").zRot = x + 0.0523599F;
        part(root(), "rightclaw1").zRot = x + 0.0523599F;
        part(root(), "rightclaw2").zRot = x + 0.0523599F;
    }

    private void setRotationHeadX(float x) {
        part(root(), "head").xRot = x + 0.1047198F;
        part(root(), "righthorn1").xRot = -x - 0.2094395F;
        part(root(), "righthorn2").xRot = x + 0.1919862F;
        part(root(), "lefthorn1").xRot = x + 0.2094395F;
        part(root(), "lefthorn2").xRot = x + 0.1919862F;
    }
}
