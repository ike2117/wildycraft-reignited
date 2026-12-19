package io.github.ike2117.wildycraft.client.mob;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Geometry and poses from the 1.7.10 ModelInadequacy; each arm's lower segments and claw hang from its upper segment. */
public final class InadequacyMobModel extends WildyMobModel {
    public InadequacyMobModel() {
        super(layer().bakeRoot());
    }

    /** The 1.7.10 geometry, also drawn small and unposed by the Trophy. */
    public static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("Body2", CubeListBuilder.create().texOffs(6, 161).addBox(-22F, -4F, -22F, 44, 14, 44),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body1", CubeListBuilder.create().texOffs(3, 162).addBox(-24F, 10F, -24F, 48, 10, 48),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body3", CubeListBuilder.create().texOffs(39, 172).addBox(-18F, 0F, -18F, 36, 11, 36),
                PartPose.offsetAndRotation(0F, -14F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body4", CubeListBuilder.create().texOffs(40, 184).addBox(-13F, 0F, -13F, 26, 7, 26),
                PartPose.offsetAndRotation(0F, -21F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Body5", CubeListBuilder.create().texOffs(29, 117).addBox(-9F, 0F, -9F, 18, 6, 18),
                PartPose.offsetAndRotation(0F, -27F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("neck1", CubeListBuilder.create().texOffs(84, 84).addBox(-9.5F, 0F, -9.5F, 19, 10, 19),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("neck2", CubeListBuilder.create().texOffs(23, 88).addBox(-9F, -14F, -0.5F, 18, 14, 10),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("fleshjoint1", CubeListBuilder.create().texOffs(87, 14).addBox(-8.5F, -17F, -9F, 17, 2, 17),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(149, 4).addBox(-5F, -26F, -5.5F, 10, 9, 10),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("headspike1", CubeListBuilder.create().texOffs(112, 3).addBox(-1.5F, -30F, -2F, 3, 4, 3),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(161, 36).addBox(-1.5F, -21F, -7F, 3, 4, 3),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lefthorn1", CubeListBuilder.create().texOffs(72, 3).addBox(-22F, -22F, -2F, 3, 8, 3),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 1.151917F));
        root.addOrReplaceChild("righthorn1", CubeListBuilder.create().texOffs(72, 3).addBox(19F, -21F, -2F, 3, 8, 3),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, -1.151917F));
        root.addOrReplaceChild("lefthorn2", CubeListBuilder.create().texOffs(62, 3).addBox(25.3F, -15F, -1.5F, 2, 13, 2),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, -0.715585F));
        root.addOrReplaceChild("righthorn2", CubeListBuilder.create().texOffs(62, 3).addBox(-26.3F, -15F, -1.5F, 2, 13, 2),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0.715585F));
        root.addOrReplaceChild("righthorn3", CubeListBuilder.create().texOffs(55, 3).addBox(8F, -29F, -1F, 1, 6, 1),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, -1.134464F));
        root.addOrReplaceChild("leftthorn3", CubeListBuilder.create().texOffs(55, 3).addBox(-9.5F, -30F, -1F, 1, 6, 1),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 1.134464F));
        PartDefinition frontrightarm1 = root.addOrReplaceChild("frontrightarm1", CubeListBuilder.create().texOffs(9, 22).addBox(-3F, -22F, -3F, 6, 22, 6),
                PartPose.offsetAndRotation(-14F, -1F, -14F, 0.715585F, 0.7853982F, 0F));
        PartDefinition frontrightarm2 = frontrightarm1.addOrReplaceChild("frontrightarm2", CubeListBuilder.create().texOffs(42, 22).addBox(-3F, -24F, -3F, 6, 24, 6),
                PartPose.offsetAndRotation(0F, -21F, 0F, -0.296706F, 0.0F, 0F));
        frontrightarm2.addOrReplaceChild("frontrightarm3", CubeListBuilder.create().texOffs(11, 55).addBox(-3.5F, -16F, 0F, 7, 16, 7),
                PartPose.offsetAndRotation(-0F, -22F, 2F, 1.204277F, 0.0F, 0F));
        frontrightarm2.addOrReplaceChild("frontrightclaw", CubeListBuilder.create().texOffs(44, 61).addBox(0F, -1F, -19F, 0, 12, 11),
                PartPose.offsetAndRotation(-0F, -22F, 2F, -0.4014258F, 0F, 0F));
        PartDefinition frontleftarm1 = root.addOrReplaceChild("frontleftarm1", CubeListBuilder.create().texOffs(9, 22).addBox(-3F, -22F, -3F, 6, 22, 6),
                PartPose.offsetAndRotation(14F, -1F, -14F, 0.715585F, -0.7853982F, 0F));
        PartDefinition frontleftarm2 = frontleftarm1.addOrReplaceChild("frontleftarm2", CubeListBuilder.create().texOffs(42, 22).addBox(-3F, -24F, -3F, 6, 24, 6),
                PartPose.offsetAndRotation(0F, -21F, 0F, -0.296706F, 0F, 0F));
        frontleftarm2.addOrReplaceChild("frontleftarm3", CubeListBuilder.create().texOffs(11, 55).addBox(-3.5F, -16F, 0F, 7, 16, 7),
                PartPose.offsetAndRotation(0F, -22F, 2F, 1.204277F, 0F, 0F));
        frontleftarm2.addOrReplaceChild("frontleftclaw", CubeListBuilder.create().texOffs(44, 61).addBox(0F, -1F, -19F, 0, 12, 11),
                PartPose.offsetAndRotation(0F, -22F, 2F, -0.4014258F, 0F, 0F));
        PartDefinition backrightarm1 = root.addOrReplaceChild("backrightarm1", CubeListBuilder.create().texOffs(9, 22).addBox(-3F, -22F, -3F, 6, 22, 6),
                PartPose.offsetAndRotation(-14F, -1F, 14F, -0.715585F, -0.7853982F, 0F));
        PartDefinition backrightarm2 = backrightarm1.addOrReplaceChild("backrightarm2", CubeListBuilder.create().texOffs(42, 22).addBox(-3F, -24F, -3F, 6, 24, 6),
                PartPose.offsetAndRotation(0F, -21F, 0F, 0.296706F, 0F, 0F));
        backrightarm2.addOrReplaceChild("backrightarm3", CubeListBuilder.create().texOffs(11, 55).addBox(-3.5F, -16F, -7F, 7, 16, 7),
                PartPose.offsetAndRotation(0F, -22F, -2F, -1.204277F, 0F, 0F));
        backrightarm2.addOrReplaceChild("backrightclaw", CubeListBuilder.create().texOffs(44, 61).addBox(0F, -1F, -19F, 0, 12, 11),
                PartPose.offsetAndRotation(0F, -22F, -2F, -0.4014258F, 3.1415926F, 0F));
        PartDefinition backleftarm1 = root.addOrReplaceChild("backleftarm1", CubeListBuilder.create().texOffs(9, 22).addBox(-3F, -22F, -3F, 6, 22, 6),
                PartPose.offsetAndRotation(14F, -1F, 14F, -0.715585F, 0.7853982F, 0F));
        PartDefinition backleftarm2 = backleftarm1.addOrReplaceChild("backleftarm2", CubeListBuilder.create().texOffs(42, 22).addBox(-3F, -24F, -3F, 6, 24, 6),
                PartPose.offsetAndRotation(0F, -21F, 0F, 0.296706F, 0F, 0F));
        backleftarm2.addOrReplaceChild("backleftarm3", CubeListBuilder.create().texOffs(11, 55).addBox(-3.5F, -16F, -7F, 7, 16, 7),
                PartPose.offsetAndRotation(0F, -22F, -2F, -1.204277F, 0F, 0F));
        backleftarm2.addOrReplaceChild("backleftclaw", CubeListBuilder.create().texOffs(44, 61).addBox(0F, -1F, -19F, 0, 12, 11),
                PartPose.offsetAndRotation(0F, -22F, -2F, -0.4014258F, 3.1415926F, 0F));
        root.addOrReplaceChild("Shape2", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 0.3346075F, -0.0371786F));
        root.addOrReplaceChild("Shape6", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 1.673038F, -0.0371786F));
        root.addOrReplaceChild("Shape11", CubeListBuilder.create().texOffs(5, 235).addBox(0F, -2F, -6F, 36, 4, 9),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -3.141593F, -0.1115358F));
        root.addOrReplaceChild("Shape5", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 1.33843F, -0.0743572F));
        root.addOrReplaceChild("Shape12", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -2.806985F, -0.0743572F));
        root.addOrReplaceChild("Shape10", CubeListBuilder.create().texOffs(8, 236).addBox(0F, -2F, -3F, 36, 4, 9),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 3.011467F, -0.1115358F));
        root.addOrReplaceChild("Shape14", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -2.13777F, 0F));
        root.addOrReplaceChild("Shape9", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 2.67686F, -0.0743572F));
        root.addOrReplaceChild("Shape8", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 2.342252F, -0.0371786F));
        root.addOrReplaceChild("Shape20", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -2F, 36, 4, 8),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -0.1301251F, 0F));
        root.addOrReplaceChild("Shape18", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -0.7993401F, -0.0743572F));
        root.addOrReplaceChild("Shape19", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -0.4647326F, -0.0371786F));
        root.addOrReplaceChild("Shape7", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 2.007645F, 0F));
        root.addOrReplaceChild("Shape16", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -1.468555F, -0.0743572F));
        root.addOrReplaceChild("Shape17", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -1.133948F, -0.1115358F));
        root.addOrReplaceChild("Shape15", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -1.803163F, -0.0371786F));
        root.addOrReplaceChild("Shape13", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, -2.472378F, -0.0371786F));
        root.addOrReplaceChild("Shape1", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 9),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("Shape4", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 1.003822F, -0.1115358F));
        root.addOrReplaceChild("Shape3", CubeListBuilder.create().texOffs(5, 232).addBox(0F, -2F, -6F, 36, 4, 12),
                PartPose.offsetAndRotation(0F, 22F, 0F, 0F, 0.669215F, -0.0743572F));
        root.addOrReplaceChild("lowerjaw", CubeListBuilder.create().texOffs(84, 84).addBox(-10.5F, -2F, -10F, 21, 7, 19),
                PartPose.offsetAndRotation(0F, -37F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("upperjaw", CubeListBuilder.create().texOffs(84, 34).addBox(-11.5F, -15F, -10F, 23, 8, 19),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("teeth1", CubeListBuilder.create().texOffs(84, 67).addBox(-10F, -7F, -9.5F, 20, 2, 9),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("middlejaw", CubeListBuilder.create().texOffs(85, 84).addBox(-11.5F, -7F, -1F, 23, 5, 10),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0F, 0F, 0F));
        root.addOrReplaceChild("lefttusk2", CubeListBuilder.create().texOffs(171, 81).addBox(8.5F, -16.6F, -6F, 2, 2, 8),
                PartPose.offsetAndRotation(0F, -35F, 0F, 1.308997F, 0F, 0F));
        root.addOrReplaceChild("righttusk1", CubeListBuilder.create().texOffs(171, 67).addBox(-11F, -14F, -10F, 3, 3, 10),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0.5759587F, 0F, 0F));
        root.addOrReplaceChild("lefttusk1", CubeListBuilder.create().texOffs(171, 67).addBox(8F, -14F, -10F, 3, 3, 10),
                PartPose.offsetAndRotation(0F, -35F, 0F, 0.5759587F, 0F, 0F));
        root.addOrReplaceChild("righttusk2", CubeListBuilder.create().texOffs(171, 81).addBox(-10.5F, -16.6F, -6F, 2, 2, 8),
                PartPose.offsetAndRotation(0F, -35F, 0F, 1.308997F, 0F, 0F));
        root.addOrReplaceChild("teeth2", CubeListBuilder.create().texOffs(124, 141).addBox(-10F, -4F, -9.5F, 20, 2, 9),
                PartPose.offsetAndRotation(0F, -37F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    protected void applyPose(MobAnimState anim) {
        ModelPart frontrightarm1 = part(root(), "frontrightarm1");
        ModelPart frontrightarm2 = part(frontrightarm1, "frontrightarm2");
        ModelPart frontrightarm3 = part(frontrightarm2, "frontrightarm3");
        ModelPart frontrightclaw = part(frontrightarm2, "frontrightclaw");
        ModelPart frontleftarm1 = part(root(), "frontleftarm1");
        ModelPart frontleftarm2 = part(frontleftarm1, "frontleftarm2");
        ModelPart frontleftarm3 = part(frontleftarm2, "frontleftarm3");
        ModelPart frontleftclaw = part(frontleftarm2, "frontleftclaw");
        ModelPart backrightarm1 = part(root(), "backrightarm1");
        ModelPart backrightarm2 = part(backrightarm1, "backrightarm2");
        ModelPart backrightarm3 = part(backrightarm2, "backrightarm3");
        ModelPart backrightclaw = part(backrightarm2, "backrightclaw");
        ModelPart backleftarm1 = part(root(), "backleftarm1");
        ModelPart backleftarm2 = part(backleftarm1, "backleftarm2");
        ModelPart backleftarm3 = part(backleftarm2, "backleftarm3");
        ModelPart backleftclaw = part(backleftarm2, "backleftclaw");
        ModelPart Shape2 = part(root(), "Shape2");
        ModelPart Shape6 = part(root(), "Shape6");
        ModelPart Shape11 = part(root(), "Shape11");
        ModelPart Shape5 = part(root(), "Shape5");
        ModelPart Shape12 = part(root(), "Shape12");
        ModelPart Shape10 = part(root(), "Shape10");
        ModelPart Shape14 = part(root(), "Shape14");
        ModelPart Shape9 = part(root(), "Shape9");
        ModelPart Shape8 = part(root(), "Shape8");
        ModelPart Shape20 = part(root(), "Shape20");
        ModelPart Shape18 = part(root(), "Shape18");
        ModelPart Shape19 = part(root(), "Shape19");
        ModelPart Shape7 = part(root(), "Shape7");
        ModelPart Shape16 = part(root(), "Shape16");
        ModelPart Shape17 = part(root(), "Shape17");
        ModelPart Shape15 = part(root(), "Shape15");
        ModelPart Shape13 = part(root(), "Shape13");
        ModelPart Shape1 = part(root(), "Shape1");
        ModelPart Shape4 = part(root(), "Shape4");
        ModelPart Shape3 = part(root(), "Shape3");
        ModelPart lowerjaw = part(root(), "lowerjaw");
        ModelPart teeth2 = part(root(), "teeth2");
        float time = anim.ageInTicks/4.0F;
        Shape1.yRot = time;
        Shape2.yRot = 0.3346075F + time;
        Shape3.yRot = 0.669215F + time;
        Shape4.yRot = 1.003822F + time;
        Shape5.yRot = 1.33843F + time;
        Shape6.yRot = 1.673038F + time;
        Shape7.yRot = 2.007645F + time;
        Shape8.yRot = 2.342252F + time;
        Shape9.yRot = 2.67686F + time;
        Shape10.yRot = 3.011467F + time;
        Shape11.yRot = -3.141593F + time;
        Shape12.yRot = -2.806985F + time;
        Shape13.yRot = -2.472378F + time;
        Shape14.yRot = -2.13777F + time;
        Shape15.yRot = -1.803163F + time;
        Shape16.yRot = -1.468555F + time;
        Shape17.yRot = -1.133948F + time;
        Shape18.yRot = -0.7993401F + time;
        Shape19.yRot = -0.4647326F + time;
        Shape20.yRot = -0.1301251F + time;
        frontrightarm1.xRot = 0.715585F + (float) Math.sin(time)/3.0F;
        frontrightarm1.yRot = 0.7853982F + (float) Math.sin(time * 1.2F )/3.0F;
        frontrightarm2.xRot = 0.296706F + (float) Math.sin(time * 1.1F)/2.0F;
        frontrightarm2.zRot = (float) Math.sin(time * 1.3F )/2.0F;
        frontrightarm3.xRot = 1.204277F + (float) Math.sin(time * 0.9F)/2.0F;
        frontrightarm3.zRot = (float) Math.sin(time * 1.1F )/2.0F;
        frontrightclaw.xRot = -0.418879F + (float) Math.sin(time * 0.9F)/2.0F;
        frontrightclaw.zRot = (float) Math.sin(time * 1.1F)/2.0F;
        frontleftarm1.xRot = 0.715585F + (float) Math.sin(time + 1.0F)/3.0F;
        frontleftarm1.yRot = -0.7853982F + (float) Math.sin(time * 1.15F  + 1.0F)/3.0F;
        frontleftarm2.xRot = 0.296706F + (float) Math.sin(time * 1.22F  + 1.0F)/2.0F;
        frontleftarm2.zRot = (float) Math.sin(time * 1.07F + 1.0F)/2.0F;
        frontleftarm3.xRot = 1.204277F + (float) Math.sin(time * 0.15F  + 1.0F)/2.0F;
        frontleftarm3.zRot = (float) Math.sin(time * 1.3F + 1.0F)/2.0F;
        frontleftclaw.xRot = -0.418879F + (float) Math.sin(time * 0.15F + 1.0F)/2.0F;
        frontleftclaw.zRot = (float) Math.sin(time * 1.3F + 1.0F)/2.0F;
        backrightarm1.xRot = -0.715585F + (float) Math.sin(time)/3.0F;
        backrightarm1.yRot = -0.7853982F + (float) Math.sin(time * 1.2F )/3.0F;
        backrightarm2.xRot = -0.296706F + (float) Math.sin(time * 1.1F)/2.0F;
        backrightarm2.zRot = (float) Math.sin(time * 1.3F )/2.0F;
        backrightarm3.xRot = -1.204277F + (float) Math.sin(time * 0.9F)/2.0F;
        backrightarm3.zRot = (float) Math.sin(time * 1.1F )/2.0F;
        backrightclaw.xRot = -0.418879F - (float) Math.sin(time * 0.9F)/2.0F;
        backrightclaw.zRot = (float) Math.sin(time * 1.1F)/2.0F;
        backleftarm1.xRot = -0.715585F + (float) Math.sin(time + 1.0F)/3.0F;
        backleftarm1.yRot = 0.7853982F + (float) Math.sin(time * 1.15F  + 1.0F)/3.0F;
        backleftarm2.xRot = -0.296706F + (float) Math.sin(time * 1.22F  + 1.0F)/2.0F;
        backleftarm2.zRot = (float) Math.sin(time * 1.07F + 1.0F)/2.0F;
        backleftarm3.xRot = -1.204277F + (float) Math.sin(time * 0.15F  + 1.0F)/2.0F;
        backleftarm3.zRot = (float) Math.sin(time * 1.3F + 1.0F)/2.0F;
        backleftclaw.xRot = -0.418879F - (float) Math.sin(time * 0.15F + 1.0F)/2.0F;
        backleftclaw.zRot = (float) Math.sin(time * 1.3F + 1.0F)/2.0F;
        lowerjaw.x = 0F; lowerjaw.y = -37F - (float) Math.sin(time)*2; lowerjaw.z = 0F;
        teeth2.x = 0F; teeth2.y = -37F - (float) Math.sin(time)*2; teeth2.z = 0F;
    }
}
