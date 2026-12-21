package io.github.ike2117.wildycraft.mixin.client;

import io.github.ike2117.wildycraft.client.prayer.AltarRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In 26.1.2 setupAnim resets and poses each humanoid, including armor, before submission.
 * Blend once after vanilla has finished each model, only for avatar states.
 */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void wildycraft$altar(HumanoidRenderState state, CallbackInfo ci) {
        if (state instanceof AltarRenderState altar) {
            altar.wildycraft$altarPose().applyModel((HumanoidModel<?>) (Object) this);
        }
    }
}
