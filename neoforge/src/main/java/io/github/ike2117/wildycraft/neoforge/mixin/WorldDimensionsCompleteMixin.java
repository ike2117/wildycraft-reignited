package io.github.ike2117.wildycraft.neoforge.mixin;

//? if <26.1 {
/*import com.mojang.serialization.Lifecycle;
import io.github.ike2117.wildycraft.world.ModDimensions;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Before 26.1 the baked dimensions are experimental whenever there are more than the three vanilla ones; with
// Gielinor added and every dimension stable they stay stable (see ModDimensions.isStableCompleteWithGielinor).
@Mixin(WorldDimensions.Complete.class)
abstract class WorldDimensionsCompleteMixin {
    @Inject(method = "lifecycle", at = @At("RETURN"), cancellable = true)
    private void wildycraft$stableWithGielinor(CallbackInfoReturnable<Lifecycle> cir) {
        if (cir.getReturnValue() != Lifecycle.stable()
                && ModDimensions.isStableCompleteWithGielinor(((WorldDimensions.Complete) (Object) this).dimensions())) {
            cir.setReturnValue(Lifecycle.stable());
        }
    }
}
*///?}
