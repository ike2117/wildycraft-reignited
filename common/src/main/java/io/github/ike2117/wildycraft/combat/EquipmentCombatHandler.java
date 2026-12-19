package io.github.ike2117.wildycraft.combat;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.item.ArmorPiece;
import io.github.ike2117.wildycraft.item.EquipmentItems;
import io.github.ike2117.wildycraft.item.WildyArmorItem;
import io.github.ike2117.wildycraft.registry.ModEffects;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.ai.attributes.Attributes;
//?}

/**
 * The combat and armor effects of the ported equipment, shared by every loader. Each loader calls these from its own
 * damage hooks, on the server only:
 *
 * <ol>
 *     <li>{@link #modifyOutgoingDamage} once per hit that gets past invulnerability, before armor, like the 1.7.10
 *     {@code LivingHurtEvent} handler {@code RSArmorEvent}.</li>
 *     <li>{@link #specialArmorDamage} in place of the vanilla armor calculation, like Forge 1.7.10
 *     {@code ISpecialArmor}.</li>
 *     <li>{@link #vulnerabilityMultiplier} after armor, where 1.7.10 applied the Resistance effect.</li>
 * </ol>
 *
 * Worn armor also refreshes the health boost through {@link #tickWornArmor}.
 */
public final class EquipmentCombatHandler {
    private static final int HEALTH_BOOST_DURATION = 200;
    /** Refresh the boost once it has run this low, instead of every tick, to keep packets down. */
    private static final int HEALTH_BOOST_REFRESH_AT = 180;

    /**
     * The Bandos Godsword applied Resistance with amplifier -2, which multiplies damage by 30/25. Modern effects clamp
     * negative amplifiers, so the vulnerability is tracked here instead and ends after the same 300 ticks.
     */
    private static final long VULNERABILITY_TICKS = 300L;
    private static final float VULNERABILITY_MULTIPLIER = 30.0F / 25.0F;
    private static final Map<LivingEntity, Long> VULNERABLE_UNTIL = new WeakHashMap<>();

    /** The Super Ranging and Super Magic Potions' damage bonus to ranged and magic hits. */
    private static final double POTION_BOOST = 0.5;

    /** 1.7.10 Forge reduced damage by 4% per armor point of non-special armor worn with special armor. */
    private static final double ORDINARY_ARMOR_RATIO_PER_POINT = 0.04;

    private EquipmentCombatHandler() {
    }

    /**
     * {@code RSArmorEvent.onLivingHurt}: the attacker's godsword effects and bonuses, then the defence of a player's
     * Runescape inventory ({@link AccessoryCombatHandler}).
     *
     * @return the damage to apply before armor
     */
    public static float modifyOutgoingDamage(LivingEntity target, DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            amount = modifyAttack(attacker, target, source, amount);
        }
        if (target instanceof Player defender) {
            amount = AccessoryCombatHandler.defend(defender, source, amount);
        }
        return amount;
    }

    /** The attacker's side: the godsword effects, the Bandos melee bonus, potions and the Runescape inventory. */
    private static float modifyAttack(LivingEntity attacker, LivingEntity target, DamageSource source, float amount) {
        ItemStack weapon = attacker.getMainHandItem();
        RandomSource random = attacker.getRandom();
        if (weapon.is(ModItems.BANDOS_GODSWORD.get()) && random.nextInt(4) == 0) {
            makeVulnerable(target);
        }
        if (weapon.is(ModItems.ZAMORAK_GODSWORD.get()) && random.nextInt(4) == 0) {
            target.addEffect(slowness());
        }
        if (weapon.is(ModItems.SARADOMIN_GODSWORD.get()) && random.nextInt(4) == 0) {
            attacker.heal(amount / 5.0F);
        }
        if (weapon.is(ModItems.ARMADYL_GODSWORD.get()) && random.nextInt(10) == 0) {
            int wholeAmount = (int) amount;
            amount = amount + amount * random.nextInt(4) + (wholeAmount > 0 ? random.nextInt(wholeAmount) : 0);
        }
        // 1.7.10 summed every bonus that applies to the hit into one multiplier.
        double boost = 0.0;
        if (!source.is(DamageTypeTags.IS_PROJECTILE) && !isMagic(source)) {
            int meleeBoostPercent = 0;
            for (ArmorPiece slot : ArmorPiece.values()) {
                if (attacker.getItemBySlot(slot.slot()).getItem() instanceof WildyArmorItem armor
                        && armor.piece() == slot) {
                    meleeBoostPercent += armor.set().meleeBoostPercent(slot);
                }
            }
            boost += meleeBoostPercent / 100.0;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) && ModEffects.RANGE_BOOST.isActive(attacker)) {
            boost += POTION_BOOST;
        }
        if (isMagic(source) && ModEffects.MAGIC_BOOST.isActive(attacker)) {
            boost += POTION_BOOST;
        }
        if (attacker instanceof Player player) {
            boolean projectile = source.is(DamageTypeTags.IS_PROJECTILE);
            boolean magic = isMagic(source);
            boost += AccessoryCombatHandler.attackBoost(player, target, projectile, magic);
            if (!projectile && !magic) {
                amount += AccessoryCombatHandler.offHandSwordDamage(player, amount);
            }
        }
        if (boost != 0.0) {
            amount = (float) (amount * (1.0 + boost));
        }
        return amount;
    }

    /**
     * Damage after armor when the target wears special armor (Adamant, Dragon or Bandos): each special piece absorbs
     * its fixed ratio and each other piece 4% per armor point, up to all of the damage.
     *
     * @return the damage after armor, or NaN to keep the vanilla armor calculation
     */
    public static float specialArmorDamage(LivingEntity target, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return Float.NaN;
        }
        boolean special = false;
        double ratio = 0.0;
        for (ArmorPiece slot : ArmorPiece.values()) {
            ItemStack worn = target.getItemBySlot(slot.slot());
            if (worn.getItem() instanceof WildyArmorItem armor && armor.set().isSpecialArmor()) {
                special = true;
                ratio += armor.set().specialRatio(armor.piece());
            } else {
                ratio += ORDINARY_ARMOR_RATIO_PER_POINT * EquipmentItems.ordinaryDefense(worn, slot.slot());
            }
        }
        if (!special) {
            return Float.NaN;
        }
        return (float) (amount * (1.0 - Math.min(ratio, 1.0)));
    }

    /** Extra damage taken after armor while a Bandos Godsword's vulnerability lasts. */
    public static float vulnerabilityMultiplier(LivingEntity target, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_EFFECTS) || source.is(DamageTypeTags.BYPASSES_RESISTANCE)) {
            return 1.0F;
        }
        synchronized (VULNERABLE_UNTIL) {
            Long until = VULNERABLE_UNTIL.get(target);
            if (until == null) {
                return 1.0F;
            }
            // A real Resistance effect would have replaced the negative amplifier.
            if (target.level().getGameTime() >= until || hasResistance(target)) {
                VULNERABLE_UNTIL.remove(target);
                return 1.0F;
            }
        }
        return VULNERABILITY_MULTIPLIER;
    }

    /** Ends a Bandos Godsword's vulnerability, as drinking milk removed its Resistance effect in 1.7.10. */
    public static void clearVulnerability(LivingEntity target) {
        synchronized (VULNERABLE_UNTIL) {
            VULNERABLE_UNTIL.remove(target);
        }
    }

    //? if >=1.20.5 {

    /**
     * The whole pipeline for loaders that report armor as a reduction of the pre-armor damage (NeoForge's
     * {@code DamageContainer}): outgoing modifiers, armor and vulnerability.
     *
     * @param damage           damage before armor
     * @param vanillaReduction the vanilla armor reduction of {@code damage}; armor has already been worn down
     * @return the reduction to apply instead
     */
    public static float armorReduction(LivingEntity target, DamageSource source, float damage, float vanillaReduction) {
        float modified = modifyOutgoingDamage(target, source, damage);
        float afterArmor = specialArmorDamage(target, source, modified);
        if (Float.isNaN(afterArmor)) {
            afterArmor = modified == damage ? damage - vanillaReduction : vanillaArmorDamage(target, source, modified);
        }
        return damage - afterArmor * vulnerabilityMultiplier(target, source);
    }

    private static float vanillaArmorDamage(LivingEntity target, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return amount;
        }
        return CombatRules.getDamageAfterAbsorb(target, amount, source, target.getArmorValue(),
                (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
    }
    //?}

    /**
     * Called by each worn piece every tick on the server. The first worn Wildycraft piece refreshes the health boost
     * of all worn pieces, so it runs once per tick.
     */
    public static void tickWornArmor(Player player, ItemStack stack) {
        for (ArmorPiece slot : ArmorPiece.values()) {
            ItemStack worn = player.getItemBySlot(slot.slot());
            if (worn.getItem() instanceof WildyArmorItem) {
                if (worn == stack) {
                    updateHealthBoost(player);
                }
                return;
            }
        }
    }

    /**
     * {@code RSArmor.onArmorTick}: worn pieces add up to an ambient Health Boost of their total points, renewed while
     * worn. The boost of a piece depends on the slot it is worn in, as in 1.7.10. Re-adding the effect lowers maximum
     * health for a moment, so current health is restored afterwards.
     */
    static void updateHealthBoost(Player player) {
        if (!WildycraftConfig.enableHealthBoosts()) {
            return;
        }
        int boost = 0;
        for (ArmorPiece slot : ArmorPiece.values()) {
            if (player.getItemBySlot(slot.slot()).getItem() instanceof WildyArmorItem armor) {
                boost += armor.set().healthBoost(slot);
            }
        }
        if (boost <= 0) {
            return;
        }
        int amplifier = boost - 1;
        MobEffectInstance current = player.getEffect(MobEffects.HEALTH_BOOST);
        if (current != null && current.getAmplifier() == amplifier && current.isAmbient()
                && current.getDuration() > HEALTH_BOOST_REFRESH_AT) {
            return;
        }
        float health = player.getHealth();
        player.removeEffect(MobEffects.HEALTH_BOOST);
        player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, HEALTH_BOOST_DURATION, amplifier, true, true));
        player.setHealth(health);
    }

    private static void makeVulnerable(LivingEntity target) {
        // 1.7.10 does not let a negative amplifier replace an existing Resistance effect.
        if (hasResistance(target)) {
            return;
        }
        long until = target.level().getGameTime() + VULNERABILITY_TICKS;
        synchronized (VULNERABLE_UNTIL) {
            VULNERABLE_UNTIL.merge(target, until, Math::max);
        }
    }

    /** Magic damage in the 1.7.10 sense: magic, indirect magic and thorns, which witches also resist. */
    private static boolean isMagic(DamageSource source) {
        return source.is(DamageTypeTags.WITCH_RESISTANT_TO);
    }

    private static MobEffectInstance slowness() {
        //? if >=1.21.2 {
        return new MobEffectInstance(MobEffects.SLOWNESS, 200, 5, true, true);
        //?} else {
        /*return new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 5, true, true);
        *///?}
    }

    private static boolean hasResistance(LivingEntity entity) {
        //? if >=1.21.2 {
        return entity.hasEffect(MobEffects.RESISTANCE);
        //?} else {
        /*return entity.hasEffect(MobEffects.DAMAGE_RESISTANCE);
        *///?}
    }
}
