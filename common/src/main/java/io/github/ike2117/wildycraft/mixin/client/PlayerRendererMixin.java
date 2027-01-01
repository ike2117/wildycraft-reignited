package io.github.ike2117.wildycraft.mixin.client;

//? if <26.1 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.prayer.AltarPose;
import io.github.ike2117.wildycraft.client.teleport.HomePose;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.equipment.TwoHanded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * Keeps an off-hand item that a scythe hides, such as a loaded crossbow, from posing the arm. No loader has an event for
 * arm poses; from 26.1 they are part of the render state, see {@code AvatarRendererMixin}.
 *
 * <p>Invariant (1.20.1, 1.21.1): {@code getArmPose(AbstractClientPlayer, InteractionHand)} is a private static method
 * that the renderer asks once per hand and frame. It answers {@code EMPTY} for an empty hand, before it looks at the
 * item or at Forge's and NeoForge's custom item poses, so answering that for the off hand is what an empty one does.
 ^/
@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Unique
    private final AltarPose wildycraft$altar = new AltarPose();

    @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$noOffHandPose(AbstractClientPlayer player, InteractionHand hand,
            CallbackInfoReturnable<HumanoidModel.ArmPose> cir) {
        if (TwoHanded.blocks(player, hand) || HomeTeleportClient.INSTANCE.isBusy(player)) {
            cir.setReturnValue(HumanoidModel.ArmPose.EMPTY);
        }
    }

    /^*
     * Sits a player down who is in a home teleport, and turns one towards the altar that they use. Invariant (1.20.1, 1.21.1): this gets the stack at the player's feet, on
     * 1.21.1 scaled, and only turns and moves the model from there. {@code ageInTicks} comes before the body's yaw and the partial tick.
     ^/
    //? if >=1.21 {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void wildycraft$sitDown(AbstractClientPlayer player, PoseStack stack, float age, float bodyYaw, float partial, float scale, CallbackInfo ci) {
    //?} else {
    /^@Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At("HEAD"), cancellable = true)
    private void wildycraft$sitDown(AbstractClientPlayer player, PoseStack stack, float age, float bodyYaw, float partial, CallbackInfo ci) {
    ^///?}
        HomePose home = HomeTeleportClient.INSTANCE.pose(player, partial);
        if (home != null) {
            home.applyRoot(stack, Mth.lerp(partial, player.xo, player.getX()), Mth.lerp(partial, player.yo, player.getY()),
                    Mth.lerp(partial, player.zo, player.getZ()));
            ci.cancel();
            return;
        }
        AltarAnimations.INSTANCE.sample(player, partial, wildycraft$altar);
        wildycraft$altar.applyRoot(stack);
    }
}
*///?}
