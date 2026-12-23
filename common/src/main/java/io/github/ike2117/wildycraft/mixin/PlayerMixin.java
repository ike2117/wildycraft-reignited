package io.github.ike2117.wildycraft.mixin;

//? if >=1.21 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?}
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import io.github.ike2117.wildycraft.equipment.ScytheSwing;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if <26.1 {
/*import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}
//? if <1.21 {
/*import org.spongepowered.asm.mixin.injection.Redirect;
*///?}
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if <1.21 {
/*import net.minecraft.world.damagesource.DamageSource;
*///?}

/**
 * Strength-type prayers' grounded critical hits and the scythe's extra hits. No loader has an event that can turn a
 * non-crit into a crit before vanilla applies the multiplier, so this hooks the vanilla check directly.
 *
 * <p>Invariant (26.1.2): {@code Player#canCriticalAttack(Entity)} is private and only called from
 * {@code Player#attack(Entity)}, as {@code fullStrengthAttack && canCriticalAttack(entity)}, right before the crit
 * multiplier (and, on NeoForge, {@code CriticalHitEvent} with {@code isVanillaCritical}). Returning true therefore runs
 * the normal vanilla crit path once: 1.5x damage, particles, sound.
 *
 * <p>Invariant (1.20.1, 1.21.1): the crit flag is the third boolean local of {@code Player#attack(Entity)}, assigned
 * from the airborne check (twice on 1.20.1, then once more from Forge's or NeoForge's crit event) before the multiplier.
 * Only the first false store this swing may roll, so extra stores never add a second chance. A scythe's hit lands after
 * the click, and its crit was judged then: it replaces what vanilla makes of the stance now, but not the loader event.
 *
 * <p>Invariant (1.20.1): {@code Player#actuallyHurt} overrides the living entity version without calling it and is
 * where a player's health drops, so its RETURN is the post-damage hook that 1.21.1 gets from loader events.
 *
 * <p>Invariant (all versions): {@code Player#attack(Entity)} calls {@code setLastHurtMob} on itself exactly when the
 * target's hurt method accepted the hit, after its damage and knockback; blocked, refused and event-canceled attacks
 * never get there. No event reports that. RETURN covers every way out of the method, and by then the durability,
 * enchantment effects and statistics of the first hit are done.
 *
 * <p>Invariant (all versions): {@code Player#attack(Entity)} first fires the loader's attack event, then asks the target ({@code isAttackable}, {@code skipAttackInteraction}),
 * and returns if either says no. Nothing before the first read of {@code isAutoSpinAttack} (1.20.1: of an attribute)
 * changes the player. The server holds a scythe's attack back at that point, so a refused click is all vanilla's, and
 * calls the method again when the blade connects. The target is not asked twice, as asking has effects: an Interaction
 * records the click. The Forge and NeoForge mixins skip the event the same way. Fabric's callback cannot be skipped: it
 * is an injection at the head of the method itself, so it runs at the click and again at the impact, and can refuse
 * either. {@code client.PlayerAttackMixin} stops the client's prediction at the same point.
 *
 * <p>Invariant (all versions): {@code getAttackStrengthScale} is where {@code Player#attack(Entity)} and the methods it
 * calls read the charge, always with a partial tick of 0.5. It depends on the attack speed of the moment, which can
 * change while the blade is on its way, so during a swing's own hits it answers with the charge of the click.
 *
 * <p>Invariant (1.20.1): the vanilla sweep flag is the fourth boolean local of {@code Player#attack(Entity)}, after
 * full charge, sprint knockback and crit. It is only set for sword items (Forge: items that can sweep).
 *
 * <p>Invariant (all versions): {@code lastItemInMainHand} is the main hand's item as of the player's last tick. That tick
 * exchanges the attributes, compares the item with this one and restarts the cooldown if it is another, all before it
 * ends. An attack that comes between a swap and that tick does the same first if a scythe is involved. From 26.1 on,
 * the server asks {@code cannotAttackWithItem} before every attack, and before a spear's, which reads the attributes
 * without {@code Player#attack}.
 */
@Mixin(Player.class)
abstract class PlayerMixin implements ScytheSwinger {
    @Shadow
    private ItemStack lastItemInMainHand;

    @Unique
    private ScytheSwing wildycraft$scytheSwing;
    @Unique
    private long wildycraft$lastSwing;
    @Unique
    private long wildycraft$lastShownAttack;

    @Override
    public ScytheSwing wildycraft$getSwing() {
        return wildycraft$scytheSwing;
    }

    @Override
    public void wildycraft$setSwing(ScytheSwing swing) {
        wildycraft$scytheSwing = swing;
    }

    @Override
    public long wildycraft$getLastSwing() {
        return wildycraft$lastSwing;
    }

    @Override
    public void wildycraft$setLastSwing(long gameTime) {
        wildycraft$lastSwing = gameTime;
    }

    @Override
    public long wildycraft$getLastShownAttack() {
        return wildycraft$lastShownAttack;
    }

    @Override
    public void wildycraft$setLastShownAttack(long gameTime) {
        wildycraft$lastShownAttack = gameTime;
    }

    @Override
    public void wildycraft$settleSwap() {
        ItemStack before = lastItemInMainHand;
        if ((Object) this instanceof ServerPlayer player && ScytheCombat.isUnsettledSwap(player, before)) {
            // First, as settling posts the loader's equipment event, and a listener that attacks gets here again.
            lastItemInMainHand = player.getMainHandItem().copy();
            ScytheCombat.settleSwap(player, before);
        }
    }

    //? if >=26.1 {
    @Inject(method = "cannotAttackWithItem", at = @At("HEAD"))
    private void wildycraft$settleSwapBeforeStab(ItemStack stack, int tolerance, CallbackInfoReturnable<Boolean> cir) {
        wildycraft$settleSwap();
    }
    //?}

    /** Runs before anything else reads the charge or the attributes. */
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void wildycraft$beginAttack(Entity target, CallbackInfo ci) {
        wildycraft$settleSwap();
        if ((Object) this instanceof ServerPlayer player && ScytheCombat.ignores(player)) {
            ci.cancel();
            return;
        }
        //? if <26.1 {
        /*// Vanilla only crits a fully charged swing; read the charge before attack resets it.
        wildycraft$critRollPending = ((Player) (Object) this).getAttackStrengthScale(0.5F) > 0.9F;
        *///?}
    }

    //? if >=26.1 {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;cannotAttack(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean wildycraft$askTargetOnce(Player self, Entity target, Operation<Boolean> original) {
        return ScytheCombat.resolving(self) == null && original.call(self, target);
    }
    //?} elif >=1.21 {
    /*@WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;skipAttackInteraction(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean wildycraft$askTargetOnce(Entity target, Entity attacker, Operation<Boolean> original) {
        return ScytheCombat.resolving((Player) (Object) this) == null && original.call(target, attacker);
    }
    *///?} else {
    /*// Not a MixinExtras @WrapOperation: Forge 1.20.1 does not ship MixinExtras.
    @Redirect(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;skipAttackInteraction(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean wildycraft$askTargetOnce(Entity target, Entity attacker) {
        return ScytheCombat.resolving((Player) (Object) this) == null && target.skipAttackInteraction(attacker);
    }
    *///?}

    //? if >=1.21 {
    @Inject(method = "attack", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;isAutoSpinAttack()Z"))
    //?} else {
    /*@Inject(method = "attack", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/world/entity/ai/attributes/Attribute;)D"))
    *///?}
    private void wildycraft$holdScytheAttackBack(Entity target, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player && ScytheCombat.holdBack(player, target)) {
            ci.cancel();
        }
    }

    @Inject(method = "getAttackStrengthScale", at = @At("HEAD"), cancellable = true)
    private void wildycraft$chargeOfTheClick(float partial, CallbackInfoReturnable<Float> cir) {
        ScytheSwing swing = wildycraft$scytheSwing;
        if (swing != null && swing.isResolving()) {
            cir.setReturnValue(swing.scale());
        }
    }

    @Inject(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setLastHurtMob(Lnet/minecraft/world/entity/Entity;)V"))
    private void wildycraft$scytheHitLanded(Entity target, CallbackInfo ci) {
        if (wildycraft$scytheSwing != null) {
            wildycraft$scytheSwing.markLanded();
        }
    }

    /**
     * The swing stays in place while its extra hits land, so an attack they set off cannot start another one. An attack
     * with a scythe that gets here without a swing was refused, and the players around see the scythe swing at nothing.
     */
    @Inject(method = "attack", at = @At("RETURN"))
    private void wildycraft$finishScytheSwing(Entity target, CallbackInfo ci) {
        ScytheSwing swing = wildycraft$scytheSwing;
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }
        if (swing == null) {
            ScytheCombat.miss(player);
        } else if (!swing.exitNested() && swing.isResolving()) {
            ScytheCombat.finish(player, swing);
        }
    }

    //? if <1.21 {
    /*@ModifyVariable(method = "attack", at = @At("STORE"), ordinal = 3)
    private boolean wildycraft$noVanillaScytheSweep(boolean sweep) {
        return sweep && !ScytheOfViturItem.isScythe(((Player) (Object) this).getMainHandItem());
    }

    *///?}
    //? if >=26.1 {
    @Inject(method = "canCriticalAttack", at = @At("RETURN"), cancellable = true)
    private void wildycraft$prayerCrit(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }
        ScytheSwing swing = wildycraft$scytheSwing;
        if (swing != null && swing.isResolving()) {
            cir.setReturnValue(swing.rollCrit(player, target));
        } else if (!cir.getReturnValueZ() && PrayerCombat.rollGroundedCrit(player, target)) {
            cir.setReturnValue(true);
        }
    }
    //?} else {
    /*@Unique
    private boolean wildycraft$critRollPending;

    @ModifyVariable(method = "attack", at = @At("STORE"), ordinal = 2)
    private boolean wildycraft$prayerCrit(boolean crit, Entity target) {
        if (!wildycraft$critRollPending || !((Object) this instanceof ServerPlayer player)) {
            return crit;
        }
        ScytheSwing swing = wildycraft$scytheSwing;
        if (swing != null && swing.isResolving()) {
            wildycraft$critRollPending = false;
            return swing.rollCrit(player, target);
        }
        if (crit) {
            return true;
        }
        wildycraft$critRollPending = false;
        return PrayerCombat.rollGroundedCrit(player, target);
    }
    *///?}

    //? if <1.21 {

    /*@Unique
    private float wildycraft$healthBeforeHurt;

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void wildycraft$beforeHurt(DamageSource source, float amount, CallbackInfo ci) {
        wildycraft$healthBeforeHurt = ((Player) (Object) this).getHealth();
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"))
    private void wildycraft$afterHurt(DamageSource source, float amount, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        float dealt = wildycraft$healthBeforeHurt - self.getHealth();
        if (dealt > 0.0F) {
            PrayerCombat.onDamagePost(self, source, dealt);
        }
    }
    *///?}
}
