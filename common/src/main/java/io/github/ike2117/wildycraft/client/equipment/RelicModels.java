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
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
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
    private static final float LINK_LENGTH = 1.65F / 16;
    private static final float JOINT = .01F;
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
        if (WeaponModelPack.enabled()) {
            TorvaPlates.draw(model, helmet ? head : ItemStack.EMPTY, shoulders ? chest : ItemStack.EMPTY,
                    knees ? legs : ItemStack.EMPTY, boots ? feet : ItemStack.EMPTY, stack, out, light);
            return;
        }
        if (helmet) {
            stack.pushPose();
            model.head.translateAndRotate(stack);
            boolean foil = head.hasFoil();
            draw(CREST, stack, out, light, foil);
            for (int s = -1; s <= 1; s += 2) {
                stack.pushPose();
                stack.translate(s * .317F, -.27F, 0);
                stack.mulPose(rotation.rotationZ(s * .26F));
                draw(FIN, stack, out, light, foil);
                stack.popPose();
            }
            stack.popPose();
        }
        limbs(model, shoulders ? chest : ItemStack.EMPTY, knees ? legs : ItemStack.EMPTY, boots ? feet : ItemStack.EMPTY,
                stack, out, light);
    }

    private void shoulder(ModelPart arm, int s, boolean foil,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        stack.pushPose();
        arm.translateAndRotate(stack);
        stack.translate(s * .09F, 0, 0);
        stack.mulPose(rotation.rotationZ(s * -.17F));
        draw(PAULDRON, stack, out, light, foil);
        stack.translate(s * .12F, -.15F, 0);
        stack.scale(.8F, .6F, .9F);
        draw(FIN, stack, out, light, foil);
        stack.popPose();
    }

    /** Pieces without plates of their own are given as empty. */
    private void limbs(HumanoidModel<?> model, ItemStack chest, ItemStack legs, ItemStack feet,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        for (int s = -1; s <= 1; s += 2) {
            if (!chest.isEmpty()) {
                shoulder(s < 0 ? model.rightArm : model.leftArm, s, chest.hasFoil(), stack, out, light);
            }
            if (feet.isEmpty() && legs.isEmpty()) {
                continue;
            }
            stack.pushPose();
            (s < 0 ? model.rightLeg : model.leftLeg).translateAndRotate(stack);
            if (!legs.isEmpty()) {
                draw(KNEE, stack, out, light, legs.hasFoil());
                stack.pushPose();
                stack.translate(s * .151F, 0, 0);
                stack.mulPose(rotation.rotationZ(-s * .21F));
                draw(TASSET, stack, out, light, legs.hasFoil());
                stack.popPose();
            }
            if (!feet.isEmpty()) {
                draw(TOE, stack, out, light, feet.hasFoil());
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
        lash(item, stack, out, light, swing, age, false);
        stack.popPose();
    }

    /** One value over a swing: lifted from rest to the wind-up, snapped to the strike, held there, then let back to rest. */
    public static float flick(float phase, float rest, float windUp, float strike) {
        float lift = (float) Mth.smoothstep(Mth.clamp(phase / .26F, 0, 1));
        float snap = (float) Mth.smoothstep(Mth.clamp((phase - .24F) / .19F, 0, 1));
        float drop = (float) Mth.smoothstep(Mth.clamp((phase - .65F) / .21F, 0, 1));
        return Mth.lerp(drop, Mth.lerp(snap, Mth.lerp(lift, rest, windUp), strike), rest);
    }

    /** The phase of the fist in first person, which sinks back to rest until the very end of the swing. */
    public static float fist(float swing) {
        return settle(swing, 1);
    }

    // First person lets go of the strike sooner than flick does and spreads the return out until the given phase. It starts
    // gently, because the lash is out of view for the last part. Flick holds the strike from .43 to .65, so the jump is hidden.
    private static float settle(float phase, float end) {
        if (phase < .45F) {
            return phase;
        }
        float back = (phase - .45F) / (end - .45F);
        return .65F + .21F * back * Mth.sqrt(back);
    }

    // The grip leads the tip through lift, overhead reversal, extension and recovery.
    private static float angle(float t, float u, float age, boolean firstPerson) {
        float idle = .45F * Mth.cos(8 * u) + .1F * Mth.sin(age * .14F - 4 * u);
        float phase = t - .14F * u;
        // Thrown further back in first person, the lash would swing into the camera. The tip ends the swing at phase .86.
        return firstPerson ? flick(settle(phase, .86F), idle, 3.7F, 1.8F) : flick(phase, idle, 4.65F, 1.43F);
    }

    public void lash(ItemStack item, PoseStack stack,
            //? if >=26.1 {
            SubmitNodeCollector out,
            //?} else {
            /*MultiBufferSource out,
            *///?}
            int light, float swing, float age, boolean firstPerson) {
        boolean tentacle = WildyWhipItem.isPoisonous(item);
        ModelPart link = tentacle ? BARBED : LINK;
        ModelPart tip = tentacle ? FANG : TIP;
        //? if >=26.1 {
        boolean foil = item.hasFoil();
        //?} else {
        /*// One for all links, as each one with a glint is a new object.
        VertexConsumer links = ItemRenderer.getFoilBufferDirect(out, TYPE, false, item.hasFoil());
        *///?}
        // A rigid short end projects beyond the knuckles, opposite the hanging links.
        stack.pushPose();
        stack.mulPose(rotation.rotationX(firstPerson ? flick(fist(swing), 2.1F, 1.4F, 2.7F) : 2.1F));
        stack.scale(1.1F, 1.8F, 1.1F);
        //? if >=26.1 {
        draw(link, stack, out, light, foil);
        //?} else {
        /*link.render(stack, links, light, OverlayTexture.NO_OVERLAY);
        *///?}
        stack.popPose();
        float length = .078F + .086F * Mth.sin(swing * Mth.PI);
        for (int i = 0; i < 10; i++) {
            float a = angle(swing, i / 9F, age, firstPerson);
            stack.pushPose();
            stack.mulPose(rotation.rotationX(-a));
            float width = 1 - .047F * i;
            // Each link reaches a little past both of its joints, so that no gap opens where the lash bends.
            stack.translate(0, -JOINT, 0);
            stack.scale(width, (length + 2 * JOINT) / LINK_LENGTH, width);
            //? if >=26.1 {
            draw(i == 9 ? tip : link, stack, out, light, foil);
            //?} else {
            /*(i == 9 ? tip : link).render(stack, links, light, OverlayTexture.NO_OVERLAY);
            *///?}
            stack.popPose();
            stack.translate(0, length * Mth.cos(a), -length * Mth.sin(a));
        }
    }

    /**
     * With the glint of an enchanted item if {@code foil} is set. Not the armor glint: that one is pulled towards the
     * camera like the flat armor layer, and only shows where the depths match.
     */
    private static void draw(ModelPart part, PoseStack stack,
            //? if >=26.1 {
            SubmitNodeCollector out, int light, boolean foil) {
        out.submitModelPart(part, stack, TYPE, light, OverlayTexture.NO_OVERLAY, null, false, foil);
        //?} else {
        /*MultiBufferSource out, int light, boolean foil) {
        part.render(stack, ItemRenderer.getFoilBufferDirect(out, TYPE, false, foil), light, OverlayTexture.NO_OVERLAY);
        *///?}
    }
}
