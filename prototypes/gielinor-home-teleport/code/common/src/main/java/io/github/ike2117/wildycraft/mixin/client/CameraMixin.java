package io.github.ike2117.wildycraft.mixin.client;

import io.github.ike2117.wildycraft.prototype.ProtoClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** THROWAWAY PROTOTYPE: lets a recording place the camera anywhere. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void wildycraft$rig(float partial, CallbackInfo ci) {
        ProtoClient.Rig rig = ProtoClient.rig;
        double[] at = rig == null ? null : rig.at(partial);
        if (at != null) {
            detached = true;
            setPosition(at[0], at[1], at[2]);
            setRotation((float) at[3], (float) at[4]);
        }
    }
}
