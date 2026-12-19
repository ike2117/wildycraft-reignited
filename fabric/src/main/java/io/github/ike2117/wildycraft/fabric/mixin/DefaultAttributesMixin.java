package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.fabric.FabricEntityAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla's default attribute table is an immutable map built in its static initializer, and Fabric API is not there to
 * extend it, so lookups of Wildycraft's living entity types are answered from {@link FabricEntityAttributes}.
 */
@Mixin(DefaultAttributes.class)
abstract class DefaultAttributesMixin {
    @Inject(method = "getSupplier", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$getSupplier(EntityType<? extends LivingEntity> type,
                                               CallbackInfoReturnable<AttributeSupplier> cir) {
        AttributeSupplier supplier = FabricEntityAttributes.get(type);
        if (supplier != null) {
            cir.setReturnValue(supplier);
        }
    }

    @Inject(method = "hasSupplier", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$hasSupplier(EntityType<?> type, CallbackInfoReturnable<Boolean> cir) {
        if (FabricEntityAttributes.get(type) != null) {
            cir.setReturnValue(true);
        }
    }
}
