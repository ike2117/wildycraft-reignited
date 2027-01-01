package io.github.ike2117.wildycraft.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.equipment.ScytheRenderState;
import io.github.ike2117.wildycraft.client.prayer.AltarRenderState;
//? if >=26.1 {
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//?} else {
/*import net.minecraft.client.model.PlayerModel;
*///?}
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns a held scythe about the wrist, independently of the forearm, and keeps what is held in a hand whose elbow bends at an altar. No loader has a hook between the arm and the item.
 *
 * <p>Invariant (all versions): {@code PlayerModel#translateToHand} moves the pose stack to the arm it is given, slim-arm
 * offset included, and only {@code ItemInHandLayer} and layers like it call it, right before their own fixed item
 * transform; TAIL is therefore between the two. {@code ScytheSwingPose#wrist} relies on that transform's exact values.
 * Before 26.1 the model carries the pose sampled by {@code setupAnim} of the same frame; from 26.1 the state does.
 */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    //? if >=26.1 {
    @Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;"
            + "Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
    private void wildycraft$wrist(AvatarRenderState state, HumanoidArm arm, PoseStack stack, CallbackInfo ci) {
        ScytheRenderState pose = (ScytheRenderState) state;
    //?} else {
    /*@Inject(method = "translateToHand", at = @At("TAIL"))
    private void wildycraft$wrist(HumanoidArm arm, PoseStack stack, CallbackInfo ci) {
        ScytheRenderState pose = (ScytheRenderState) this;
    *///?}
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        pose.wildycraft$scythePose().wrist(stack, arm, arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm);
        ((AltarRenderState) pose).wildycraft$altarPose().holdItem(stack, arm);
    }
}
