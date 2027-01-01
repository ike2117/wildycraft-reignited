package io.github.ike2117.wildycraft.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.client.equipment.RelicModels;
import io.github.ike2117.wildycraft.client.equipment.ScytheSwingPose;
import io.github.ike2117.wildycraft.client.equipment.ScytheSwitch;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import io.github.ike2117.wildycraft.client.prayer.AltarPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.world.entity.player.PlayerModelPart;
//?} else {
/*import net.minecraft.client.renderer.entity.player.PlayerRenderer;
*///?}
import net.minecraft.client.renderer.ItemInHandRenderer;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In 26.1.2 (and 1.20.1 and 1.21.1, which take a buffer source instead of a node collector) the first push scopes one
 * hand before vanilla branches to empty-arm, map or item rendering. Its matching pop restores the camera transform and vanilla retains visibility decisions.
 */
@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Unique
    private final RelicModels wildycraft$links = new RelicModels();
    @Unique
    private final AltarPose wildycraft$hand = new AltarPose();
    @Unique
    private final ScytheSwingPose wildycraft$scythe = new ScytheSwingPose();
    @Unique
    private final Quaternionf wildycraft$rotation = new Quaternionf();

    // Each hand has a separate call. Cancel before its pose push so maps, shields and ordinary items all stay hidden.
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void wildycraft$twoHanded(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            //? if >=26.1 {
            float swing, ItemStack item, float equip, PoseStack stack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
            //?} else {
            /*float swing, ItemStack item, float equip, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) {
            *///?}
        AltarAnimations.INSTANCE.sample(player, partial, wildycraft$hand);
        if (hand == InteractionHand.MAIN_HAND && wildycraft$hand.handsShow() && !player.isInvisible()) {
            //? if >=26.1 {
            wildycraft$gesture(player, stack, collector, wildycraft$hand.light(light));
            //?} else {
            /*wildycraft$gesture(player, stack, buffers, wildycraft$hand.light(light));
            *///?}
        }
        if (hand == InteractionHand.OFF_HAND && ScytheOfViturItem.isScythe(player.getMainHandItem())) {
            ci.cancel();
            return;
        }
        if (RelicModels.whip(item)) {
            int side = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND) ? 1 : -1;
            stack.pushPose();
            wildycraft$hand.lowerHand(stack);
            // The fist goes up and back, then snaps down and forward ahead of the lash.
            float fist = RelicModels.fist(swing);
            stack.translate(side * RelicModels.flick(fist, .48F, .5F, .42F), RelicModels.flick(fist, -.495F, 0, -.36F),
                    RelicModels.flick(fist, -.91F, -.78F, -1));
            if (!player.isInvisible()) {
                //? if >=26.1 {
                wildycraft$arms(player, stack, collector, light, side, fist);
                //?} else {
                /*wildycraft$arms(player, stack, buffers, light, side, fist);
                *///?}
            }
            stack.translate(-side * .1F, 0, -.035F);
            stack.scale(-1, -1, 1);
            // Hanging straight at rest, the lash is thrown towards the crosshair, so that its length shows during the strike.
            stack.mulPose(wildycraft$rotation.rotationY(-side * RelicModels.flick(fist, 0, 0, .39F)));
            //? if >=26.1 {
            wildycraft$links.lash(item, stack, collector, light, swing, player.tickCount + partial, true);
            //?} else {
            /*wildycraft$links.lash(item, stack, buffers, light, swing, player.tickCount + partial, true);
            *///?}
            stack.popPose();
            ci.cancel();
        }
    }

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
    private void wildycraft$altar(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            //? if >=26.1 {
            float swing, ItemStack item, float equip, PoseStack stack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
            //?} else {
            /*float swing, ItemStack item, float equip, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) {
            *///?}
        // Sampled for this hand just before, at the head of the method.
        wildycraft$hand.lowerHand(stack);
    }

    // Vanilla passes partial, pitch, swing and equip in that order. Its cooldown-driven equip drop would
    // hide the weapon through almost the entire two-second recharge, including the moment of impact. So only the
    // cooldown after switching to the scythe keeps it (ScytheSwitch); the arms are drawn inside the same transform.
    // A scythe the player just switched away from does drop: vanilla shows it until it is out of view.
    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float wildycraft$swing(float value, AbstractClientPlayer player, float partial, float pitch,
            InteractionHand hand, float swing, ItemStack item) {
        return hand == InteractionHand.MAIN_HAND && ScytheOfViturItem.isScythe(item) ? 0 : value;
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float wildycraft$equip(float value, AbstractClientPlayer player, float partial, float pitch,
            InteractionHand hand, float swing, ItemStack item) {
        if (hand != InteractionHand.MAIN_HAND || !ScytheOfViturItem.isScythe(item)) {
            return value;
        }
        if (!ScytheAnimations.isHeld(player, item)) {
            return value * ScytheSwitch.TRAVEL;
        }
        return player instanceof LocalPlayer local ? ScytheSwitch.INSTANCE.drop(local, value, partial) * ScytheSwitch.TRAVEL : 0;
    }

    // The second renderItem call handles ordinary items after the vanilla hand translation (first is crossbows).
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;"
                    //? if >=26.1 {
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
                    //?} else {
                    /*+ "ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
                    *///?}
    private void wildycraft$cleave(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            //? if >=26.1 {
            float swing, ItemStack item, float equip, PoseStack stack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
            //?} else {
            /*float swing, ItemStack item, float equip, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) {
            *///?}
        if (hand == InteractionHand.MAIN_HAND && wildycraft$hand.weight() <= 0 && ScytheOfViturItem.isScythe(item)) {
            ScytheAnimations.INSTANCE.sampleHand(player, item, partial, wildycraft$scythe);
            if (!player.isInvisible()) {
                //? if >=26.1 {
                wildycraft$arms(player, stack, collector, light, 0, 0);
                //?} else {
                /*wildycraft$arms(player, stack, buffers, light, 0, 0);
                *///?}
            }
            wildycraft$scythe.applyFirstPerson(stack);
        }
    }

    /** Both arms in the altar gesture, in place of what the hands held. */
    @Unique
    //? if >=26.1 {
    private void wildycraft$gesture(AbstractClientPlayer player, PoseStack stack, SubmitNodeCollector buffers, int light) {
    //?} else {
    /*private void wildycraft$gesture(AbstractClientPlayer player, PoseStack stack, MultiBufferSource buffers, int light) {
    *///?}
        for (int side = -1; side <= 1; side += 2) {
            stack.pushPose();
            wildycraft$hand.applyArm(stack, side);
            wildycraft$arm(player, stack, buffers, light, side > 0);
            stack.popPose();
        }
    }

    /** Draws one bare or sleeved arm as it hangs from its shoulder. */
    @Unique
    //? if >=26.1 {
    private static void wildycraft$arm(AbstractClientPlayer player, PoseStack stack, SubmitNodeCollector buffers, int light, boolean right) {
        EntityRenderDispatcher renderers = Minecraft.getInstance().getEntityRenderDispatcher();
        var renderer = renderers.getPlayerRenderer(player);
        var skin = player.getSkin().body();
        if (right) {
            renderer.renderRightHand(stack, buffers, light, skin.texturePath(), player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
        } else {
            renderer.renderLeftHand(stack, buffers, light, skin.texturePath(), player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
        }
    }
    //?} else {
    /*private static void wildycraft$arm(AbstractClientPlayer player, PoseStack stack, MultiBufferSource buffers, int light, boolean right) {
        EntityRenderDispatcher renderers = Minecraft.getInstance().getEntityRenderDispatcher();
        if (!(renderers.getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        if (right) {
            renderer.renderRightHand(stack, buffers, light, player);
        } else {
            renderer.renderLeftHand(stack, buffers, light, player);
        }
    }
    *///?}

    @Unique
    private void wildycraft$arms(AbstractClientPlayer player, PoseStack stack,
            //? if >=26.1 {
            SubmitNodeCollector buffers, int light, int whipSide, float fist) {
            //?} else {
            /*MultiBufferSource buffers, int light, int whipSide, float fist) {
            *///?}
        int count = whipSide == 0 && wildycraft$scythe.reaching() ? 2 : 1;
        for (int i = 0; i < count; i++) {
            stack.pushPose();
            if (whipSide == 0) {
                wildycraft$scythe.arm(stack, i == 1);
            } else {
                // From elbow to fist: upright and tipped back for the wind-up, pointing ahead for the strike.
                stack.mulPose(wildycraft$rotation.rotationTo(0, 1, 0, -whipSide * RelicModels.flick(fist, .65F, .3F, .5F),
                        RelicModels.flick(fist, .9F, 1, .5F), RelicModels.flick(fist, -.58F, .12F, -1)));
                stack.translate(whipSide * .375F, -.595F, 0);
            }
            boolean right = whipSide == 0 ? (player.getMainArm() == HumanoidArm.RIGHT) == (i == 0) : whipSide > 0;
            wildycraft$arm(player, stack, buffers, light, right);
            stack.popPose();
        }
    }
}
