package io.github.ike2117.wildycraft.neoforge.mixin;

import io.github.ike2117.wildycraft.world.ModDimensions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Gielinor is a stable dimension like the vanilla ones, so worlds reopen without the experimental settings prompt.
@Mixin(WorldDimensions.class)
abstract class WorldDimensionsMixin {
    @Inject(method = "isVanillaLike", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$stableGielinor(ResourceKey<LevelStem> key, LevelStem stem, CallbackInfoReturnable<Boolean> cir) {
        if (ModDimensions.isStableGielinor(key, stem)) {
            cir.setReturnValue(true);
        }
    }
}
