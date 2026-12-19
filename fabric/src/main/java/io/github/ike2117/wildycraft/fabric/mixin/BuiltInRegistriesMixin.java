package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.fabric.FabricApiCompat;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Without Fabric API, vanilla freezes its built-in registries during bootstrap, before Fabric Loader runs mod
 * initializers. Register this mod's content right before that freeze instead; with Fabric API it registers from
 * {@code onInitialize} as usual.
 */
@Mixin(BuiltInRegistries.class)
abstract class BuiltInRegistriesMixin {
    @Inject(method = "freeze", at = @At("HEAD"))
    private static void wildycraft$registerBeforeFreeze(CallbackInfo ci) {
        if (!FabricApiCompat.providesLateRegistration()) {
            WildycraftMod.registerContent();
        }
    }
}
