package io.github.ike2117.wildycraft.neoforge.mixin;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// OverrideVanillaSpawnCaps: 1.7.10 replaced EnumCreatureType.creature's maxNumberOfCreature with the Animal Spawn Cap.
// Reading the configuration on each call keeps a reloaded value in effect without a restart.
@Mixin(MobCategory.class)
abstract class MobCategoryMixin {
    @Inject(method = "getMaxInstancesPerChunk", at = @At("RETURN"), cancellable = true)
    private void wildycraft$animalSpawnCap(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == MobCategory.CREATURE && WildycraftConfig.overrideVanillaSpawnCaps()) {
            cir.setReturnValue(WildycraftConfig.animalSpawnCap());
        }
    }
}
