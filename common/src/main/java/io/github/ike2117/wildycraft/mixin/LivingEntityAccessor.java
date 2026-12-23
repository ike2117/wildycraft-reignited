package io.github.ike2117.wildycraft.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * The damage a mob's invulnerability is measured against. Invariant (all versions): while {@code invulnerableTime} is
 * above 10, {@code LivingEntity} only lets through what a hit deals beyond {@code lastHurt}, and every hit that gets
 * through overwrites it. Nothing public reads or restores it. The scythe's weaker follow-up hits would lower it, and
 * so let other attackers damage a target that the first hit should protect.
 *
 * <p>Also the attack charge. Invariant (all versions): {@code attackStrengthTicker} counts the ticks since a player's
 * last swing, and {@code Player#attack} reads the charge from it before setting it to 0. A scythe hit lands after the
 * swing began, so it needs the count of that moment and must give back the count since. Vanilla can only set it to 0.
 *
 * <p>Also the equipment check. Invariant (all versions): {@code detectEquipmentUpdates} exchanges the attribute modifiers
 * of every item that changed since it last ran, tells the players around, and does nothing if none did. Vanilla only runs
 * it in an entity's own tick, on the server.
 */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurt")
    float wildycraft$getLastHurt();

    @Accessor("lastHurt")
    void wildycraft$setLastHurt(float amount);

    @Accessor("attackStrengthTicker")
    int wildycraft$getAttackCharge();

    @Accessor("attackStrengthTicker")
    void wildycraft$setAttackCharge(int ticks);

    @Invoker("detectEquipmentUpdates")
    void wildycraft$detectEquipmentUpdates();
}
