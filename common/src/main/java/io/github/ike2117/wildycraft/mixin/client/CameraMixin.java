package io.github.ike2117.wildycraft.mixin.client;

//? if <1.21 {
/*import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/^*
 * Moves the camera a little further back during a home teleport. NeoForge has an event for this; Forge 1.20.1 has none.
 *
 * <p>Invariant (1.20.1): {@code setup} asks {@code getMaxZoom} once, and only for a detached camera, how far back it can go
 * without entering a block, starting from the usual distance.
 ^/
@Mixin(Camera.class)
abstract class CameraMixin {
    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"))
    private double wildycraft$furtherBack(double distance) {
        return HomeTeleportClient.INSTANCE.holdsCamera() ? HomeTeleportClient.CAMERA_DISTANCE : distance;
    }
}
*///?}
