package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.teleport.BentPart;
import io.github.ike2117.wildycraft.equipment.WildyWhipItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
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
            // One low blade up the shin, as on the icon.
            .texOffs(48, 20).addBox(-.5F, 3.9F, -3.6F, 1, 2.6F, .9F));
    private static final ModelPart TASSET = bake(box(32, 19, -.5F, 0, -2.65F, 1, 4, 5.3F));
    private static final ModelPart KNEE = bake(box(44, 12, -1.55F, 4, -3.2F, 3.1F, 2.8F, 1));
    private static final ModelPart BARBED = bake(box(50, 0, -.7F, 0, -.7F, 1.4F, 1.65F, 1.4F)
            .texOffs(44, 0).addBox(-.31F, .3F, -1.35F, .62F, .65F, .8F));
    private static final ModelPart FANG = bake(box(50, 0, -.8F, 0, -.8F, 1.6F, 1.4F, 1.6F)
            .texOffs(44, 0).addBox(-.45F, 1, -.5F, .9F, 1.5F, 1));
    private static final float LINK_LENGTH = 1.65F / 16;
    private static final float JOINT = .01F;
    private final Quaternionf rotation = new Quaternionf();
    private final PlateTarget target = new PlateTarget();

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
        wings(model, head, feet, stack, out, light);
        ItemStack helm = plated(head, "torva_full_helm");
        ItemStack body = plated(chest, "torva_platebody");
        ItemStack greaves = plated(legs, "torva_platelegs");
        ItemStack boots = plated(feet, "avernic_boots");
        boolean shiny = helm.hasFoil() || body.hasFoil() || greaves.hasFoil() || boots.hasFoil();
        boolean plain = plain(helm) || plain(body) || plain(greaves) || plain(boots);
        if (!shiny && !plain) {
            return;
        }
        boolean ornate = WeaponModelPack.enabled();
        target.begin(out, ornate ? TorvaPlates.TYPE : TYPE, light, shiny, plain);
        try {
            if (ornate) {
                TorvaPlates.draw(model, helm, body, greaves, boots, stack, target);
            } else {
                crest(model.head, helm, stack);
                limbs(model, body, greaves, boots, stack);
            }
        } finally {
            target.end();
        }
    }

    private void wings(HumanoidModel<?> model, ItemStack head, ItemStack feet,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        boolean winged = matches(head, "helm_of_neitiznot")
                || matches(head, "neitiznot_faceguard");
        ItemStack helm = winged ? head : ItemStack.EMPTY;
        ItemStack boots = plated(feet, "primordial_boots");
        if (helm.isEmpty() && boots.isEmpty()) {
            return;
        }
        target.begin(out, ArmorWings.TYPE, light, helm.hasFoil() || boots.hasFoil(), plain(helm) || plain(boots));
        try {
            ArmorWings.draw(model, helm, boots, stack, target);
        } finally {
            target.end();
        }
    }

    /** The stack if it is this piece, which has plates, otherwise empty. */
    private static ItemStack plated(ItemStack stack, String piece) {
        return matches(stack, piece) ? stack : ItemStack.EMPTY;
    }

    private static boolean plain(ItemStack stack) {
        return !stack.isEmpty() && !stack.hasFoil();
    }

    private void crest(ModelPart head, ItemStack helm, PoseStack stack) {
        if (helm.isEmpty()) {
            return;
        }
        boolean foil = helm.hasFoil();
        stack.pushPose();
        head.translateAndRotate(stack);
        target.draw(CREST, stack, foil);
        for (int s = -1; s <= 1; s += 2) {
            stack.pushPose();
            stack.translate(s * .317F, -.27F, 0);
            stack.mulPose(rotation.rotationZ(s * .26F));
            target.draw(FIN, stack, foil);
            stack.popPose();
        }
        stack.popPose();
    }

    private void shoulder(ModelPart arm, int s, boolean foil, PoseStack stack) {
        stack.pushPose();
        arm.translateAndRotate(stack);
        stack.translate(s * .09F, 0, 0);
        stack.mulPose(rotation.rotationZ(s * -.17F));
        target.draw(PAULDRON, stack, foil);
        stack.translate(s * .12F, -.15F, 0);
        stack.scale(.8F, .6F, .9F);
        target.draw(FIN, stack, foil);
        stack.popPose();
    }

    /** Pieces without plates of their own are given as empty. */
    private void limbs(HumanoidModel<?> model, ItemStack chest, ItemStack legs, ItemStack feet, PoseStack stack) {
        for (int s = -1; s <= 1; s += 2) {
            if (!chest.isEmpty()) {
                shoulder(s < 0 ? model.rightArm : model.leftArm, s, chest.hasFoil(), stack);
            }
            if (feet.isEmpty() && legs.isEmpty()) {
                continue;
            }
            stack.pushPose();
            ModelPart leg = s < 0 ? model.rightLeg : model.leftLeg;
            leg.translateAndRotate(stack);
            if (!legs.isEmpty()) {
                target.draw(BentPart.worn(KNEE, leg), stack, legs.hasFoil());
                stack.pushPose();
                stack.translate(s * .151F, 0, 0);
                stack.mulPose(rotation.rotationZ(-s * .21F));
                target.draw(TASSET, stack, legs.hasFoil());
                stack.popPose();
            }
            if (!feet.isEmpty()) {
                target.draw(BentPart.worn(TOE, leg), stack, feet.hasFoil());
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

    /**
     * {@code shortArms} is for the baby models from 26.1 on, whose arms are less than half as long but not scaled, so that
     * the grip has to move up and the whip has to shrink.
     */
    public void hand(HumanoidModel<?> model, ItemStack item, HumanoidArm arm, float swing, float age, boolean shortArms,
            //? if >=26.1 {
            PoseStack stack, SubmitNodeCollector out, int light) {
            //?} else {
            /*PoseStack stack, MultiBufferSource out, int light) {
            *///?}
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        stack.pushPose();
        part.translateAndRotate(stack);
        if (shortArms) {
            stack.translate(0, .24F, -.03F);
        } else {
            stack.translate(arm == HumanoidArm.RIGHT ? -.0625F : .0625F, .54F, -.07F);
        }
        stack.mulPose(rotation.rotationXYZ(-part.xRot, -part.yRot, -part.zRot));
        if (shortArms) {
            stack.scale(.5F, .5F, .5F);
        }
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
        boolean foil = item.hasFoil();
        target.begin(out, TYPE, light, foil, !foil);
        try {
            links(tentacle ? BARBED : LINK, tentacle ? FANG : TIP, foil, stack, swing, age, firstPerson);
        } finally {
            target.end();
        }
    }

    private void links(ModelPart link, ModelPart tip, boolean foil, PoseStack stack, float swing, float age, boolean firstPerson) {
        // A rigid short end projects beyond the knuckles, opposite the hanging links.
        stack.pushPose();
        stack.mulPose(rotation.rotationX(firstPerson ? flick(fist(swing), 2.1F, 1.4F, 2.7F) : 2.1F));
        stack.scale(1.1F, 1.8F, 1.1F);
        target.draw(link, stack, foil);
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
            target.draw(i == 9 ? tip : link, stack, foil);
            stack.popPose();
            stack.translate(0, length * Mth.cos(a), -length * Mth.sin(a));
        }
    }
}
