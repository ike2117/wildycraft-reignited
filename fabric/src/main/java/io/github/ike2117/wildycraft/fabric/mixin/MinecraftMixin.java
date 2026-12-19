package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.client.WildyKeyMappings;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Handles the Runescape inventory key with vanilla's key bindings, once per client tick. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "handleKeybinds", at = @At("TAIL"))
    private void wildycraft$handleKeybinds(CallbackInfo ci) {
        WildyKeyMappings.tick((Minecraft) (Object) this);
    }
}
