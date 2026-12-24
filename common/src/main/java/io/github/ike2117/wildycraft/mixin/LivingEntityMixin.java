package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.equipment.TwoHanded;
//? if <1.21 {
/*import io.github.ike2117.wildycraft.equipment.WhipPoison;
*///?}
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
//? if <1.21 {
/*import net.minecraft.world.damagesource.DamageSource;
*///?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Turns the off hand off while the main hand holds a scythe (see {@link TwoHanded}). The interaction events only stop
 * new clicks; no event common to all loaders covers an item already in use, totems or equipment changes.
 *
 * <p>Invariant (all versions): every item use starts in {@code startUsingItem}, is continued each tick on both sides by
 * {@code updatingUsingItem}, which reads {@code getUsedItemHand} only while an item is in use, and is let go in
 * {@code releaseUsingItem}. Changing the hotbar slot ends a main-hand use but not an off-hand one. Blocking is decided by
 * {@code isBlocking}, and from 26.1 by {@code getItemBlockingWith}, which {@code isBlocking} calls.
 *
 * <p>Invariant (all versions): {@code checkTotemDeathProtection} has two {@code ItemStack} locals, a copy of the totem
 * found (null until then) and the hand being checked, in that order. Only the off hand's very stack is replaced.
 *
 * <p>Invariant (all versions): the second {@code ItemStack} local of {@code collectEquipmentChanges} is the slot's
 * current item. It is compared with a copy from the last tick to remove and add attribute modifiers and enchantment
 * effects and to tell other players, so hiding the off-hand item there acts like unequipping it, and showing it again
 * like equipping it. The slot is not changed.
 *
 * <p>Invariant (all versions): {@code collectEquipmentChanges} returns null if nothing changed, and otherwise a map, after
 * the modifiers of the old items are gone and those of the new ones are in place. The loaders' equipment change event comes
 * before both, so it would read the old melee crit chance.
 *
 * <p>Invariant (1.20.1): the only call of {@code setHealth} in {@code LivingEntity#actuallyHurt} is where health drops,
 * after the last damage event, which any listener may still have changed or canceled. A player has their own version of
 * the method, which the PlayerMixin covers. NeoForge has an event for this.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Shadow
    private void detectEquipmentUpdates() {
        throw new AssertionError();
    }

    /** Whether the last equipment check hid an off-hand item, so that other players believe the off hand is empty. */
    @Unique
    private boolean wildycraft$offHandHidden;

    @Unique
    private boolean wildycraft$usesDisabledHand() {
        LivingEntity self = (LivingEntity) (Object) this;
        return self.isUsingItem() && TwoHanded.blocks(self, self.getUsedItemHand());
    }

    @Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandUse(InteractionHand hand, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (TwoHanded.blocks(self, hand)) {
            ci.cancel();
            return;
        }
        // Other players are told an off-hand use has begun after this tick's equipment check, and look the item up only
        // once. Show them an item the scythe was hiding first, or they draw the arm at rest until it is used again.
        // The flag goes first: the check tells other mods of the item, and one may start a use of its own.
        if (wildycraft$offHandHidden && hand == InteractionHand.OFF_HAND && self instanceof ServerPlayer) {
            wildycraft$offHandHidden = false;
            detectEquipmentUpdates();
        }
    }

    /** Drops an off-hand use that was running when the scythe came out. */
    @Inject(method = "updatingUsingItem", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/LivingEntity;getUsedItemHand()Lnet/minecraft/world/InteractionHand;"))
    private void wildycraft$endOffHandUse(CallbackInfo ci) {
        if (wildycraft$usesDisabledHand()) {
            ((LivingEntity) (Object) this).stopUsingItem();
            ci.cancel();
        }
    }

    /** Letting go in the tick of the switch must not fire an off-hand bow. */
    @Inject(method = "releaseUsingItem", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandRelease(CallbackInfo ci) {
        if (wildycraft$usesDisabledHand()) {
            ((LivingEntity) (Object) this).stopUsingItem();
            ci.cancel();
        }
    }

    /** An attack can land between the switch and the next tick, when the shield is still raised. */
    //? if >=26.1 {
    @Inject(method = "getItemBlockingWith", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandBlock(CallbackInfoReturnable<ItemStack> cir) {
        if (wildycraft$usesDisabledHand()) {
            cir.setReturnValue(null);
        }
    }
    //?} else {
    /*@Inject(method = "isBlocking", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandBlock(CallbackInfoReturnable<Boolean> cir) {
        if (wildycraft$usesDisabledHand()) {
            cir.setReturnValue(false);
        }
    }
    *///?}

    /** Held-item perks such as steering a pig with a carrot on a stick. {@code isHolding(Item)} calls this one. */
    @Inject(method = "isHolding(Ljava/util/function/Predicate;)Z", at = @At("HEAD"), cancellable = true)
    private void wildycraft$holdsOnlyScythe(Predicate<ItemStack> predicate, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (TwoHanded.offHandDisabled(self)) {
            cir.setReturnValue(predicate.test(self.getMainHandItem()));
        }
    }

    @ModifyVariable(method = "checkTotemDeathProtection", at = @At("STORE"), ordinal = 1)
    private ItemStack wildycraft$noOffHandTotem(ItemStack held) {
        return TwoHanded.visible((LivingEntity) (Object) this, held);
    }

    @ModifyVariable(method = "collectEquipmentChanges", at = @At("STORE"), ordinal = 1)
    private ItemStack wildycraft$noOffHandEquipment(ItemStack current) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemStack visible = TwoHanded.visible(self, current);
        if (visible != current) {
            wildycraft$offHandHidden = true;
        } else if (wildycraft$offHandHidden && current == self.getOffhandItem()) {
            wildycraft$offHandHidden = false;
        }
        return visible;
    }

    @Inject(method = "collectEquipmentChanges", at = @At("RETURN"))
    private void wildycraft$mirrorArmorCrit(CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {
        if (cir.getReturnValue() != null && (Object) this instanceof ServerPlayer player) {
            PrayerCombat.refreshArmorCrit(player, PrayerService.data(player));
        }
    }
    //? if <1.21 {

    /*@Unique
    private float wildycraft$healthBeforeHurt;

    @Inject(method = "actuallyHurt", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void wildycraft$beforeHealthDrops(DamageSource source, float amount, CallbackInfo ci) {
        wildycraft$healthBeforeHurt = ((LivingEntity) (Object) this).getHealth();
    }

    @Inject(method = "actuallyHurt", require = 1, allow = 1, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void wildycraft$afterHealthDropped(DamageSource source, float amount, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        WhipPoison.afterDamage(self, source, wildycraft$healthBeforeHurt - self.getHealth());
    }
    *///?}
}
