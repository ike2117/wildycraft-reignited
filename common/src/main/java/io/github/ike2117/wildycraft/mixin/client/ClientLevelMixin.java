package io.github.ike2117.wildycraft.mixin.client;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.world.GielinorHaze;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * The sky over Gielinor's rivers, beaches and seas has the colour of the lands around them. The loaders have an event for the colour of
 * the fog, but none for that of the sky. Invariant (1.20.1, 1.21.1): {@code getSkyColor(Vec3, float)} blends the biomes' colours around
 * the camera and then darkens the result for the hour and the weather, so that a part of it stays the same part.
 ^/
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void wildycraft$skyOfTheLands(Vec3 position, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        cir.setReturnValue(GielinorHaze.INSTANCE.sky((ClientLevel) (Object) this, position, cir.getReturnValue()));
    }
}
*///?}
