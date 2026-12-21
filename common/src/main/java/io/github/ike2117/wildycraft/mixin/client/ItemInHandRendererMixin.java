package io.github.ike2117.wildycraft.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.prayer.AltarPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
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
    private final AltarPose wildycraft$hand = new AltarPose();
    @Unique
    private final Quaternionf wildycraft$rotation = new Quaternionf();

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
    private void wildycraft$altar(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            //? if >=26.1 {
            float swing, ItemStack item, float equip, PoseStack stack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
            //?} else {
            /*float swing, ItemStack item, float equip, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) {
            *///?}
        AltarAnimations.INSTANCE.sample(player, partial, wildycraft$hand);
        boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
        wildycraft$hand.applyHand(stack, wildycraft$rotation, right ? 1 : -1);
    }
}
