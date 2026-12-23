package io.github.ike2117.wildycraft.mixin.client;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.equipment.TwoHanded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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
    @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$noOffHandPose(AbstractClientPlayer player, InteractionHand hand,
            CallbackInfoReturnable<HumanoidModel.ArmPose> cir) {
        if (TwoHanded.blocks(player, hand)) {
            cir.setReturnValue(HumanoidModel.ArmPose.EMPTY);
        }
    }
}
*///?}
