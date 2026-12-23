package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.equipment.TwoHanded;
//? if >=26.1 {
import net.minecraft.world.entity.PathfinderMob;
//?}
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link TemptGoalMixin} for animals with a brain, such as goats and axolotls. Invariant (all versions):
 * {@code playerHoldingTemptation} alone decides whether a player tempts, by asking {@code isTemptation} for the main
 * hand and then the off hand; the sensor clears the tempting player on its next scan when nobody does.
 */
@Mixin(TemptingSensor.class)
abstract class TemptingSensorMixin {
    //? if >=26.1 {
    @Shadow
    private boolean isTemptation(PathfinderMob mob, ItemStack stack) {
        throw new AssertionError("shadowed");
    }

    @Inject(method = "playerHoldingTemptation", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandFood(PathfinderMob mob, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (TwoHanded.offHandDisabled(player)) {
            cir.setReturnValue(isTemptation(mob, player.getMainHandItem()));
        }
    }
    //?} else {
    /*@Shadow
    private boolean isTemptation(ItemStack stack) {
        throw new AssertionError("shadowed");
    }

    @Inject(method = "playerHoldingTemptation", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandFood(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (TwoHanded.offHandDisabled(player)) {
            cir.setReturnValue(isTemptation(player.getMainHandItem()));
        }
    }
    *///?}
}
