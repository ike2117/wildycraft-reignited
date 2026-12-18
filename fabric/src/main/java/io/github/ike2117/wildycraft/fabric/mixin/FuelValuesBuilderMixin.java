package io.github.ike2117.wildycraft.fabric.mixin;

//? if >=1.21.2 {
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.FuelValues;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Burns Wildycraft's wood for 300 ticks, as 1.7.10 burned every wood-material block, without adding it to the vanilla
 * log or plank item tags that would also make it a crafting ingredient. Each world builds its fuel table through
 * {@link FuelValues.Builder}; adding just before {@code build} keeps vanilla's own entries.
 */
@Mixin(FuelValues.Builder.class)
abstract class FuelValuesBuilderMixin {
    @Inject(method = "build", at = @At("HEAD"))
    private void wildycraft$woodFuel(CallbackInfoReturnable<FuelValues> cir) {
        FuelValues.Builder builder = (FuelValues.Builder) (Object) this;
        for (Supplier<? extends Item> wood : ModItems.woodFuels()) {
            builder.add(wood.get(), ModItems.WOOD_BURN_TIME);
        }
    }
}
//?}
