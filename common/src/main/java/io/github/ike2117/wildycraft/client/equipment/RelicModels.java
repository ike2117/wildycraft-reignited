package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.WildyWhipItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}

/** Rigid plates and independently pivoted vertebrae. Local units are skin pixels, positive Y down. */
public final class RelicModels {
    private static final String TEXTURE = "textures/entity/torva_and_whip.png";
    //? if >=26.1 {
    private static final net.minecraft.client.renderer.rendertype.RenderType TYPE = RenderTypes.entityCutout(WildycraftMod.id(TEXTURE));
    //?} else {
    /*private static final RenderType TYPE = RenderType.entityCutout(WildycraftMod.id(TEXTURE));
    *///?}
    private static final ModelPart LINK = bake(box(0, 0, -.65F, 0, -.65F, 1.3F, 1.65F, 1.3F));
    private static final ModelPart TIP = bake(box(0, 0, -1.1F, 0, -.8F, 2.2F, 1, 1.6F)
            .texOffs(0, 0).addBox(-.55F, 1, -.5F, 1.1F, 1.2F, 1));
    private static final ModelPart CREST = bake(box(16, 0, -.65F, -10, -5.7F, 1.3F, 5, 10)
            .texOffs(16, 0).addBox(-.35F, -11, -4, .7F, 1, 6));
    private static final ModelPart FIN = bake(box(16, 0, -.55F, -4, -2, 1.1F, 5, 4)
            .texOffs(16, 0).addBox(-.3F, -5.5F, -.8F, .6F, 2, 2));
    private static final ModelPart PAULDRON = bake(box(0, 12, -3.2F, -3.6F, -3.35F, 6.4F, 3, 6.7F)
            .texOffs(0, 24).addBox(-3.5F, -.6F, -3.55F, 7, 1, 7.1F));
    private static final ModelPart TOE = bake(box(32, 0, -2.55F, 9.1F, -4, 5.1F, 3, 2)
            .texOffs(44, 0).addBox(-1.9F, 7.55F, -3.55F, .85F, 1.7F, .9F)
            .texOffs(44, 0).addBox(1.05F, 7.55F, -3.55F, .85F, 1.7F, .9F));
    private static final ModelPart TASSET = bake(box(32, 19, -.5F, 0, -2.65F, 1, 4, 5.3F));
    private static final ModelPart KNEE = bake(box(44, 12, -1.55F, 4, -3.2F, 3.1F, 2.8F, 1));
    private static final ModelPart BARBED = bake(box(50, 0, -.7F, 0, -.7F, 1.4F, 1.65F, 1.4F)
            .texOffs(44, 0).addBox(-.31F, .3F, -1.35F, .62F, .65F, .8F));
    private static final ModelPart FANG = bake(box(50, 0, -.8F, 0, -.8F, 1.6F, 1.4F, 1.6F)
            .texOffs(44, 0).addBox(-.45F, 1, -.5F, .9F, 1.5F, 1));
    private static final ModelPart CROWN = bake(box(16, 0, -1, -11, -5.9F, 2, 5, 9)
            .texOffs(16, 0).addBox(-.55F, -13, -4.5F, 1.1F, 3, 6)
            .texOffs(0, 24).addBox(-.5F, -7, -6, 1, 7, 1));
    private static final ModelPart HORN = bake(box(0, 21, -1, -5, -2, 2, 6, 4)
            .texOffs(16, 0).addBox(-.7F, -7, -1.5F, 1.4F, 3, 3)
            .texOffs(17, 0).addBox(-.36F, -9, -1, .72F, 2, 2));
    private static final ModelPart MANTLE = bake(box(0, 12, -3.7F, .5F, -3.8F, 7.4F, 2, 7.6F)
            .texOffs(0, 23).addBox(-3.8F, 2.5F, -3.9F, 7.6F, .7F, 7.8F)
            .texOffs(16, 0).addBox(-2.3F, -4.5F, -2.5F, 4.6F, 1, 5));
    private static final ModelPart EMBLEM = bake(box(0, 24, -2, -2, -3.8F, 4, 4, 1)
            .texOffs(16, 0).addBox(-1.6F, -1.6F, -4.1F, 3.2F, 3.2F, .6F)
            .texOffs(54, 12).addBox(-1, -1, -4.4F, 2, 2, .6F));
    private static final ModelPart GREAVE = bake(box(0, 24, -2, 3.7F, -3.45F, 4, 3.6F, 1)
            .texOffs(16, 0).addBox(-1.4F, 4.1F, -3.8F, 2.8F, 2.6F, .7F)
            .texOffs(0, 12).addBox(-1.9F, .3F, -3.2F, 3.8F, 3, 1));
    private static final ModelPart SPURS = bake(box(44, 0, -.55F, 6.3F, -4.4F, 1.1F, 3.8F, 1)
            .texOffs(44, 0).addBox(-.3F, 5.4F, -4.2F, .6F, 1, .6F)
            .texOffs(44, 0).addBox(-.45F, 8, 2.75F, .9F, 2, 1.5F));
    // Swept ridges follow the head, shoulder and spine independently.
    private static final ModelPart QUILL = bake(box(0, 12, -1.2F, -4, -1.8F, 2.4F, 5, 3.6F)
            .texOffs(0, 24).addBox(-1.35F, -3, -2, 2.7F, 1, 4)
            .texOffs(16, 0).addBox(-.8F, -6.5F, -1.15F, 1.6F, 3, 2.3F)
            .texOffs(16, 0).addBox(-.45F, -8, -.65F, .9F, 2, 1.3F));
    private static final ModelPart KEEL = bake(box(0, 12, -2.6F, -2.5F, -1, 5.2F, 5, 2)
            .texOffs(0, 24).addBox(-2.7F, -2.6F, -1.2F, 5.4F, 1, 2.4F)
            .texOffs(16, 0).addBox(-.65F, -2.4F, -1.5F, 1.3F, 4.8F, 3));
    private final Quaternionf rotation = new Quaternionf();

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    private static ModelPart bake(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("plate", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("plate");
    }

    public static boolean whip(ItemStack item) {
        return WildyWhipItem.isWhip(item) && WeaponModelPack.enabled();
    }

    private static boolean matches(ItemStack stack, String path) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && WildycraftMod.MOD_ID.equals(id.getNamespace()) && path.equals(id.getPath());
    }

    public void armor(HumanoidModel<?> model, ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        boolean shoulders = matches(chest, "torva_platebody");
        boolean knees = matches(legs, "torva_platelegs");
        boolean boots = matches(feet, "avernic_boots");
        boolean helmet = matches(head, "torva_full_helm");
        if (!helmet && !shoulders && !knees && !boots) {
            return;
        }
        boolean ornate = WeaponModelPack.enabled();
        if (ornate && shoulders) {
            stack.pushPose();
            model.body.translateAndRotate(stack);
            for (int i = 0; i < 3; i++) {
                stack.pushPose();
                stack.translate(0, .1F + i * .212F, .235F - .017F * i);
                stack.mulPose(rotation.rotationX(-.43F));
                stack.scale(1 - i * .17F, 1, 1);
                draw(KEEL, stack, out, light);
                stack.popPose();
            }
            stack.translate(0, .29F, -.065F);
            stack.scale(1.23F, 1.23F, 1);
            stack.mulPose(rotation.rotationZ(Mth.PI / 4));
            draw(EMBLEM, stack, out, light);
            stack.popPose();
        }
        if (helmet) {
            stack.pushPose();
            model.head.translateAndRotate(stack);
            draw(ornate ? CROWN : CREST, stack, out, light);
            for (int s = -1; s <= 1; s += 2) {
                stack.pushPose();
                stack.translate(s * .317F, -.27F, 0);
                stack.mulPose(rotation.rotationZ(s * .26F));
                if (ornate) {
                    stack.mulPose(rotation.rotationX(-.47F));
                    stack.scale(1.1F, 1.5F, 1.1F);
                }
                draw(ornate ? HORN : FIN, stack, out, light);
                stack.popPose();
            }
            stack.popPose();
        }
        limbs(model, shoulders, knees, boots, ornate, stack, out, light);
    }

    private void shoulder(ModelPart arm, int s, boolean ornate,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        stack.pushPose();
        arm.translateAndRotate(stack);
        stack.translate(s * .09F, 0, 0);
        stack.mulPose(rotation.rotationZ(s * -.17F));
        draw(PAULDRON, stack, out, light);
        if (ornate) {
            draw(MANTLE, stack, out, light);
            for (int i = 0; i < 2; i++) {
                stack.pushPose();
                stack.translate(s * .144F, -.11F, .18F - .32F * i);
                stack.mulPose(rotation.rotationXYZ(-.96F + 1.65F * i, 0, s * .79F));
                float size = 1.24F - .39F * i;
                stack.scale(size, size, size);
                draw(QUILL, stack, out, light);
                stack.popPose();
            }
        }
        stack.translate(s * .12F, -.15F, 0);
        if (ornate) {
            stack.mulPose(rotation.rotationZ(s * 1.08F));
        }
        stack.scale(.8F, ornate ? 1.49F : .6F, .9F);
        draw(FIN, stack, out, light);
        stack.popPose();
    }

    private void limbs(HumanoidModel<?> model, boolean shoulders, boolean knees, boolean boots, boolean ornate,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        for (int s = -1; s <= 1; s += 2) {
            if (shoulders) {
                shoulder(s < 0 ? model.rightArm : model.leftArm, s, ornate, stack, out, light);
            }
            if (!boots && !knees) {
                continue;
            }
            stack.pushPose();
            (s < 0 ? model.rightLeg : model.leftLeg).translateAndRotate(stack);
            if (knees) {
                draw(ornate ? GREAVE : KNEE, stack, out, light);
                stack.pushPose();
                stack.translate(s * .151F, 0, 0);
                stack.mulPose(rotation.rotationZ(-s * .21F));
                if (ornate) {
                    stack.scale(1.35F, 1.35F, 1.15F);
                }
                draw(TASSET, stack, out, light);
                stack.popPose();
            }
            if (boots) {
                draw(TOE, stack, out, light);
                if (ornate) {
                    draw(SPURS, stack, out, light);
                }
            }
            stack.popPose();
        }
    }

    public static void pose(HumanoidModel<?> model, HumanoidArm arm, ItemStack item, HumanoidArm attack, float swing) {
        if (!whip(item)) {
            return;
        }
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        if (attack != arm || swing <= 0) {
            // Undo most of vanilla's ITEM pose lift while retaining walking and idle bob.
            part.xRot += .25F;
        } else {
            float lift = Mth.sin(Mth.PI * (float) Math.sqrt(swing));
            part.xRot = -.32F - 2.48F * lift * (1 - .45F * swing);
            part.yRot *= .25F;
            part.zRot *= .3F;
        }
    }

    public void hand(HumanoidModel<?> model, ItemStack item, HumanoidArm arm, float swing, float age,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        stack.pushPose();
        part.translateAndRotate(stack);
        stack.translate(arm == HumanoidArm.RIGHT ? -.0625F : .0625F, .54F, -.07F);
        stack.mulPose(rotation.rotationXYZ(-part.xRot, -part.yRot, -part.zRot));
        lash(item, stack, out, light, swing, age);
        stack.popPose();
    }

    // The grip leads the tip through lift, overhead reversal, extension and recovery.
    private static float angle(float t, float u, float age) {
        float idle = .45F * Mth.cos(8 * u) + .1F * Mth.sin(age * .14F - 4 * u);
        float phase = t - .14F * u;
        float lift = (float) Mth.smoothstep(Mth.clamp(phase / .26F, 0, 1));
        float snap = (float) Mth.smoothstep(Mth.clamp((phase - .24F) / .19F, 0, 1));
        float drop = (float) Mth.smoothstep(Mth.clamp((phase - .65F) / .21F, 0, 1));
        return Mth.lerp(drop, Mth.lerp(snap, Mth.lerp(lift, idle, 4.65F), 1.43F), idle);
    }

    public void lash(ItemStack item, PoseStack stack,
            //? if >=26.1 {
            SubmitNodeCollector out,
            //?} else {
            /*MultiBufferSource out,
            *///?}
            int light, float swing, float age) {
        boolean tentacle = WildyWhipItem.isPoisonous(item);
        ModelPart link = tentacle ? BARBED : LINK;
        ModelPart tip = tentacle ? FANG : TIP;
        // A rigid short end projects beyond the knuckles, opposite the hanging links.
        stack.pushPose();
        stack.mulPose(rotation.rotationX(2.1F));
        stack.scale(1.1F, 1.8F, 1.1F);
        draw(link, stack, out, light);
        stack.popPose();
        float length = .078F + .086F * Mth.sin(swing * Mth.PI);
        for (int i = 0; i < 10; i++) {
            float a = angle(swing, i / 9F, age);
            stack.pushPose();
            stack.mulPose(rotation.rotationX(-a));
            float width = 1 - .047F * i;
            stack.scale(width, length * 7, width);
            draw(i == 9 ? tip : link, stack, out, light);
            stack.popPose();
            stack.translate(0, length * Mth.cos(a), -length * Mth.sin(a));
        }
    }

    private static void draw(ModelPart part, PoseStack stack,
            //? if >=26.1 {
            SubmitNodeCollector out, int light) {
        out.submitModelPart(part, stack, TYPE, light, OverlayTexture.NO_OVERLAY, null);
        //?} else {
        /*MultiBufferSource out, int light) {
        part.render(stack, out.getBuffer(TYPE), light, OverlayTexture.NO_OVERLAY);
        *///?}
    }
}
