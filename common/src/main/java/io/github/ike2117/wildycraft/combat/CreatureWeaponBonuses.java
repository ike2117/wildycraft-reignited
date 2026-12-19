package io.github.ike2117.wildycraft.combat;

import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/**
 * The creature-specific weapons of 1.7.10, which the creatures themselves check when they are hit
 * ({@code attackEntityFrom}): only a direct melee hit ("mob" or "player" damage) from an attacker holding the weapon
 * counts.
 *
 * <ul>
 *     <li>Balmung against Dagannoths and the Dagannoth Mother: {@link #balmungDamage}.</li>
 *     <li>Silverlight against the Tormented Demon: the hit restores its fire shield's weakness.</li>
 *     <li>The Wolfbane Dagger against a Werewolf: the hit keeps it from turning into its wolf form.</li>
 * </ul>
 */
public final class CreatureWeaponBonuses {
    private CreatureWeaponBonuses() {
    }

    /** Whether {@code source} is a direct melee hit from a living attacker holding {@code weapon} in its main hand. */
    public static boolean isMeleeWith(DamageSource source, Supplier<? extends Item> weapon) {
        boolean melee = source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.is(DamageTypes.PLAYER_ATTACK);
        return melee && source.getEntity() instanceof LivingEntity attacker
                && attacker.getMainHandItem().is(weapon.get());
    }

    public static boolean isBalmungHit(DamageSource source) {
        return isMeleeWith(source, ModItems.BALMUNG);
    }

    public static boolean isSilverlightHit(DamageSource source) {
        return isMeleeWith(source, ModItems.SILVERLIGHT);
    }

    public static boolean isWolfbaneHit(DamageSource source) {
        return isMeleeWith(source, ModItems.WOLFBANE_DAGGER);
    }

    /** {@code EntityDagannoth.attackEntityFrom}: a Balmung hit deals 3 to 7 times its damage, plus 0 to 24. */
    public static float balmungDamage(float amount, RandomSource random) {
        return amount * (random.nextInt(5) + 3) + random.nextInt(25);
    }
}
