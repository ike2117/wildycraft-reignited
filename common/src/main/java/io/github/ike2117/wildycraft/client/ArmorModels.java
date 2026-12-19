package io.github.ike2117.wildycraft.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The 1.7.10 armor models drawn instead of the flat armor layers: {@code ModelTopHat}, {@code ModelEarmuffs},
 * {@code ModelNosepeg}, {@code ModelSunHat} (Moonclan Hat) and {@code ModelMysticArmor}. Each part sits at the origin
 * and is drawn after the player's matching body part transform, as 1.7.10's biped parts shared the player's pivots.
 * Boxes that 1.7.10 replaced with empty parts or textured fully transparent are left out.
 */
public final class ArmorModels {
    /** 64x64 texture. */
    public final ModelPart topHat;
    /** 64x32 texture. */
    public final ModelPart earmuffs;
    /** 64x32 texture. */
    public final ModelPart nosepeg;
    /** 128x64 texture. */
    public final ModelPart sunHat;
    /** The Mystic hat, robe top (body and arms) and robe bottom or boots (legs). 128x64 texture. */
    public final ModelPart mysticHead;
    public final ModelPart mysticBody;
    public final ModelPart mysticRightArm;
    public final ModelPart mysticLeftArm;
    public final ModelPart mysticRightLeg;
    public final ModelPart mysticLeftLeg;

    public ArmorModels() {
        this.topHat = topHat();
        this.earmuffs = earmuffs();
        this.nosepeg = nosepeg();
        this.sunHat = sunHat();
        ModelPart mystic = mystic();
        this.mysticHead = mystic.getChild("head");
        this.mysticBody = mystic.getChild("body");
        this.mysticRightArm = mystic.getChild("right_arm");
        this.mysticLeftArm = mystic.getChild("left_arm");
        this.mysticRightLeg = mystic.getChild("right_leg");
        this.mysticLeftLeg = mystic.getChild("left_leg");
    }

    private static PartPose rotation(float x, float y, float z) {
        return PartPose.rotation(x, y, z);
    }

    private static ModelPart topHat() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("shape1", CubeListBuilder.create().texOffs(0, 22).addBox(-5.0F, -9.0F, -5.0F, 10, 1, 10),
                PartPose.ZERO);
        root.addOrReplaceChild("shape2", CubeListBuilder.create().texOffs(36, 0).addBox(-3.0F, -12.0F, -4.0F, 6, 3, 8),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    private static ModelPart earmuffs() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("left_earmuff", CubeListBuilder.create().texOffs(0, 0).addBox(4.0F, -6.0F, -2.0F, 1, 4, 4),
                PartPose.ZERO);
        root.addOrReplaceChild("right_earmuff", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -6.0F, -2.0F, 1, 4, 4),
                PartPose.ZERO);
        root.addOrReplaceChild("left_earmuff2", CubeListBuilder.create().texOffs(10, 0)
                .addBox(4.5F, -5.5F, -1.5F, 1, 3, 3), PartPose.ZERO);
        root.addOrReplaceChild("right_earmuff2", CubeListBuilder.create().texOffs(10, 0)
                .addBox(-5.5F, -5.5F, -1.5F, 1, 3, 3), PartPose.ZERO);
        root.addOrReplaceChild("left_stick", CubeListBuilder.create().texOffs(18, 0).addBox(4.5F, -9.0F, -0.5F, 0, 3, 1),
                PartPose.ZERO);
        root.addOrReplaceChild("right_stick", CubeListBuilder.create().texOffs(18, 0).addBox(-4.5F, -9.0F, -0.5F, 0, 3, 1),
                PartPose.ZERO);
        root.addOrReplaceChild("stick", CubeListBuilder.create().texOffs(0, 8).addBox(-4.5F, -9.0F, -0.5F, 9, 0, 1),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    private static ModelPart nosepeg() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("right_peg", CubeListBuilder.create().texOffs(0, 0).addBox(2.0F, -7.0F, -2.5F, 1, 4, 1),
                rotation(0.4461433F, 0.4461411F, 0.0F));
        root.addOrReplaceChild("left_peg", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -7.0F, -2.5F, 1, 4, 1),
                rotation(0.4461411F, -0.4461433F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    private static ModelPart sunHat() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(25, 46).addBox(-7.0F, -7.5F, -7.0F, 14, 1, 14),
                PartPose.ZERO);
        root.addOrReplaceChild("rim2", CubeListBuilder.create().texOffs(28, 32).addBox(-5.5F, -8.3F, -5.5F, 11, 1, 11),
                PartPose.ZERO);
        root.addOrReplaceChild("top", CubeListBuilder.create().texOffs(40, 11).addBox(-3.0F, -11.4F, -3.0F, 6, 3, 6),
                PartPose.ZERO);
        root.addOrReplaceChild("middlebit", CubeListBuilder.create().texOffs(35, 22)
                .addBox(-3.5F, -9.3F, -3.5F, 7, 1, 7), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    private static ModelPart mystic() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("hat1", CubeListBuilder.create().texOffs(0, 32).addBox(-5.5F, -10.0F, -5.5F, 11, 2, 11),
                PartPose.ZERO);
        head.addOrReplaceChild("hat2", CubeListBuilder.create().texOffs(0, 45).addBox(-3.5F, -13.0F, -3.5F, 7, 3, 7),
                PartPose.ZERO);
        head.addOrReplaceChild("hat3", CubeListBuilder.create().texOffs(28, 45).addBox(-3.0F, -14.6F, -5.0F, 6, 3, 6),
                rotation(-0.1487144F, 0.0F, 0.0F));
        head.addOrReplaceChild("hat4", CubeListBuilder.create().texOffs(0, 55).addBox(-2.5F, -16.0F, -6.0F, 5, 2, 5),
                rotation(-0.2602503F, 0.0F, 0.0F));
        head.addOrReplaceChild("hat5", CubeListBuilder.create().texOffs(44, 32)
                .addBox(-2.0F, -16.33333F, -8.4F, 4, 2, 4), rotation(-0.4461433F, 0.0F, 0.0F));
        head.addOrReplaceChild("hat6", CubeListBuilder.create().texOffs(44, 38)
                .addBox(-1.5F, -14.73333F, -12.86667F, 3, 2, 3), rotation(-0.7807508F, 0.0F, 0.0F));
        head.addOrReplaceChild("hat7", CubeListBuilder.create().texOffs(60, 32)
                .addBox(-1.0F, -11.86667F, -16.2F, 2, 2, 2), rotation(-1.07818F, 0.0F, 0.0F));
        head.addOrReplaceChild("hat8", CubeListBuilder.create().texOffs(60, 36)
                .addBox(-0.5F, -8.6F, -18.2F, 1, 2, 1), rotation(-1.33843F, 0.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4), PartPose.ZERO);
        body.addOrReplaceChild("stream1", CubeListBuilder.create().texOffs(96, 32)
                .addBox(-3.0F, 0.0F, -2.166667F, 1, 8, 1), PartPose.ZERO);
        body.addOrReplaceChild("stream2", CubeListBuilder.create().texOffs(92, 32).addBox(2.0F, 0.0F, -2.2F, 1, 8, 1),
                PartPose.ZERO);
        body.addOrReplaceChild("shoulder1", CubeListBuilder.create().texOffs(68, 39).addBox(2.0F, 0.0F, -2.5F, 7, 2, 5),
                rotation(0.0F, 0.0F, -0.1115358F));
        body.addOrReplaceChild("shoulder2", CubeListBuilder.create().texOffs(68, 32).addBox(-9.0F, 0.0F, -2.5F, 7, 2, 5),
                rotation(0.0F, 0.0F, 0.111544F));
        body.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(68, 46).addBox(-3.0F, -0.25F, -2.5F, 6, 2, 5),
                PartPose.ZERO);

        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4),
                PartPose.ZERO);
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4),
                PartPose.ZERO);

        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4), PartPose.ZERO);
        rightLeg.addOrReplaceChild("bot1", CubeListBuilder.create().texOffs(100, 32).addBox(-2.5F, 0.0F, -2.5F, 6, 10, 5),
                rotation(-0.1440071F, 0.0F, 0.0840071F));
        rightLeg.addOrReplaceChild("bot2", CubeListBuilder.create().texOffs(100, 48).addBox(-2.5F, 0.0F, -2.5F, 6, 10, 5),
                rotation(0.1440071F, 0.0F, 0.0840071F));
        // 1.7.10 set mirror before this one box only; the other boxes set it after addBox, where it does nothing.
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror()
                .addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4), PartPose.ZERO);
        leftLeg.addOrReplaceChild("bot3", CubeListBuilder.create().texOffs(100, 32).addBox(-3.5F, 0.0F, -2.5F, 6, 10, 5),
                rotation(-0.1440071F, 0.0F, -0.0840071F));
        leftLeg.addOrReplaceChild("bot4", CubeListBuilder.create().texOffs(100, 48).addBox(-3.5F, 0.0F, -2.5F, 6, 10, 5),
                rotation(0.1440071F, 0.0F, -0.0840071F));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }
}
