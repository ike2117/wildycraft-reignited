package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.equipment.TwoHanded;
//? if >=1.21 {
import java.util.function.Predicate;
//?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.TemptGoal;
//? if >=1.21 {
import net.minecraft.world.item.ItemStack;
//?} else {
/*import net.minecraft.world.item.crafting.Ingredient;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Food in the off hand of a scythe wielder does not tempt animals; no loader has an event for it. Invariant (all
 * versions): {@code shouldFollow} alone decides whether a player tempts, by testing {@code items} on the main hand and
 * then the off hand, and is asked again every time the goal continues. Brain-driven animals use
 * {@link TemptingSensorMixin}.
 */
@Mixin(TemptGoal.class)
abstract class TemptGoalMixin {
    @Shadow
    @Final
    //? if >=1.21 {
    private Predicate<ItemStack> items;
    //?} else {
    /*private Ingredient items;
    *///?}

    @Inject(method = "shouldFollow", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandFood(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (TwoHanded.offHandDisabled(target)) {
            cir.setReturnValue(items.test(target.getMainHandItem()));
        }
    }
}
