package io.github.ike2117.wildycraft.combat;

import io.github.ike2117.wildycraft.block.EncounterData;
import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.entity.mob.WildyFearAttacker;
import io.github.ike2117.wildycraft.item.WildyArmorSet;
import io.github.ike2117.wildycraft.item.ArmorPiece;
import io.github.ike2117.wildycraft.item.EquipmentItems;
import io.github.ike2117.wildycraft.item.WildyArmorItem;
import io.github.ike2117.wildycraft.registry.ModEffects;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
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
    //? if >=1.21.2 {
    private static final DustParticleOptions FREEZING_AURA = new DustParticleOptions(0xFFFFFF, 1.0F);
    //?} else {
    /*private static final DustParticleOptions FREEZING_AURA = new DustParticleOptions(new org.joml.Vector3f(1.0F, 1.0F, 1.0F), 1.0F);
    *///?}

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
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            amount = (float) (amount * (1.0 - yakhideProjectileReduction(target)));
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
        String tune = EncounterData.getString(EncounterData.customData(weapon), "BaneTune");
        if (!tune.isEmpty() && tune.equals(EncounterData.typeId(target))) {
            amount *= 1F + (random.nextFloat() / 2.5F + 0.1F);
        }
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
        // An Inadequacy's hits grow 20% stronger per Fear level of the target, counted from 0 like the amplifier.
        if (attacker instanceof WildyFearAttacker) {
            MobEffectInstance fear = ModEffects.FEAR.on(target);
            if (fear != null) {
                amount = amount + amount * (fear.getAmplifier() * 0.2F);
            }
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
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            boost += wornBoostPercent(attacker, WildyArmorSet::rangeBoostPercent) / 100.0;
            if (ModEffects.RANGE_BOOST.isActive(attacker)) {
                boost += POTION_BOOST;
            }
        }
        if (wearsFullSet(target, WildyArmorSet.BLUE_DHIDE)) {
            freeze(attacker);
        }
        if (isMagic(source)) {
            boost += wornBoostPercent(attacker, WildyArmorSet::magicBoostPercent) / 100.0;
            if (ModEffects.MAGIC_BOOST.isActive(attacker)) {
                boost += POTION_BOOST;
            }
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

    /** The sum of a per-piece bonus of the Wildycraft armor {@code entity} wears, each piece in its own slot. */
    private static int wornBoostPercent(LivingEntity entity, PieceBonus bonus) {
        int percent = 0;
        for (ArmorPiece slot : ArmorPiece.values()) {
            if (entity.getItemBySlot(slot.slot()).getItem() instanceof WildyArmorItem armor && armor.piece() == slot) {
                percent += bonus.percent(armor.set(), slot);
            }
        }
        return percent;
    }

    @FunctionalInterface
    private interface PieceBonus {
        int percent(WildyArmorSet set, ArmorPiece piece);
    }

    /** Whether {@code entity} wears all four pieces of {@code set}. */
    private static boolean wearsFullSet(LivingEntity entity, WildyArmorSet set) {
        for (ArmorPiece slot : ArmorPiece.values()) {
            if (!(entity.getItemBySlot(slot.slot()).getItem() instanceof WildyArmorItem armor) || armor.set() != set) {
                return false;
            }
        }
        return true;
    }

    /**
     * The Blue d'hide Freezing Aura ({@code RSArmorEvent}): whoever strikes a wearer of the full set is slowed for 150
     * ticks, one level more than any Slowness they already have.
     */
    private static void freeze(LivingEntity attacker) {
        MobEffectInstance current = attacker.getEffect(slownessEffect());
        int amplifier = current != null ? current.getAmplifier() + 1 : 0;
        attacker.addEffect(new MobEffectInstance(slownessEffect(), 150, amplifier));
    }

    /**
     * Yak-hide's projectile protection ({@code RSArmorEvent}): the legs take 32% and the top 48% off projectile damage,
     * for any wearer.
     */
    private static double yakhideProjectileReduction(LivingEntity target) {
        double reduction = 0.0;
        if (target.getItemBySlot(ArmorPiece.LEGGINGS.slot()).is(ModItems.YAKHIDE_LEGS.get())) {
            reduction += 0.32;
        }
        if (target.getItemBySlot(ArmorPiece.CHESTPLATE.slot()).is(ModItems.YAKHIDE_TOP.get())) {
            reduction += 0.48;
        }
        return reduction;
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
                    updateAgility(player);
                }
                return;
            }
        }
    }

    /**
     * {@code AgilArmor.onArmorTick}: each worn Agile piece adds a level of ambient Speed, and the Boots of Lightness also
     * give Jump Boost IV, both renewed every tick for ten ticks.
     */
    static void updateAgility(Player player) {
        int speed = 0;
        for (ArmorPiece slot : ArmorPiece.values()) {
            if (player.getItemBySlot(slot.slot()).getItem() instanceof WildyArmorItem armor
                    && armor.set() == WildyArmorSet.AGILE) {
                speed++;
            }
        }
        if (player.getItemBySlot(ArmorPiece.BOOTS.slot()).is(ModItems.BOOTS_OF_LIGHTNESS.get())) {
            player.addEffect(new MobEffectInstance(jumpBoostEffect(), 10, 3, true, true));
        }
        if (speed > 0) {
            player.addEffect(new MobEffectInstance(speedEffect(), 10, speed - 1, true, true));
        }
    }

    /**
     * Called by every loader each tick for every living entity on both sides, before effects tick
     * ({@code RSLivingEvent.onLivingUpdate}): the full Moonclan set with the Moonclan Hat slows falls to 60% speed and
     * cancels fall damage.
     */
    public static void tickLiving(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            spawnFreezingAura(entity);
        }
        if (!entity.getItemBySlot(ArmorPiece.HELMET.slot()).is(ModItems.MOONCLAN_HAT.get())) {
            return;
        }
        for (ArmorPiece slot : new ArmorPiece[]{ArmorPiece.CHESTPLATE, ArmorPiece.LEGGINGS, ArmorPiece.BOOTS}) {
            if (!(entity.getItemBySlot(slot.slot()).getItem() instanceof WildyArmorItem armor)
                    || armor.set() != WildyArmorSet.MOONCLAN) {
                return;
            }
        }
        Vec3 motion = entity.getDeltaMovement();
        if (motion.y < 0.0) {
            entity.setDeltaMovement(motion.x, motion.y * 0.6, motion.z);
            entity.fallDistance = 0;
        }
    }

    /**
     * {@code RSParticleEffects}: a client-side dust particle around every entity wearing the full Blue d'hide set, each
     * tick, unless EnableRunescapeParticleEffects is off. 1.7.10 spawned "reddust" with red 0, which EntityReddustFX
     * turns into white dust. Its height was {@code posY + [0.5, 2) - 2}, where a player's {@code posY} was at eye level.
     */
    private static void spawnFreezingAura(LivingEntity entity) {
        if (!WildycraftConfig.enableRunescapeParticleEffects() || !wearsFullSet(entity, WildyArmorSet.BLUE_DHIDE)) {
            return;
        }
        RandomSource random = entity.getRandom();
        double height = random.nextDouble() * 1.5 + 0.12;
        double angle = random.nextDouble() * Math.PI * 2.0;
        entity.level().addParticle(FREEZING_AURA, entity.getX() + Math.cos(angle) / 2.0, entity.getY() + height,
                entity.getZ() + Math.sin(angle) / 2.0, 0.0, 0.0, 0.0);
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
        return new MobEffectInstance(slownessEffect(), 200, 5, true, true);
    }

    //? if >=1.20.5 {
    private static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> slownessEffect() {
    //?} else {
    /*private static net.minecraft.world.effect.MobEffect slownessEffect() {
    *///?}
        //? if >=1.21.2 {
        return MobEffects.SLOWNESS;
        //?} else {
        /*return MobEffects.MOVEMENT_SLOWDOWN;
        *///?}
    }

    //? if >=1.20.5 {
    private static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> speedEffect() {
    //?} else {
    /*private static net.minecraft.world.effect.MobEffect speedEffect() {
    *///?}
        //? if >=1.21.2 {
        return MobEffects.SPEED;
        //?} else {
        /*return MobEffects.MOVEMENT_SPEED;
        *///?}
    }

    //? if >=1.20.5 {
    private static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> jumpBoostEffect() {
    //?} else {
    /*private static net.minecraft.world.effect.MobEffect jumpBoostEffect() {
    *///?}
        //? if >=1.21.2 {
        return MobEffects.JUMP_BOOST;
        //?} else {
        /*return MobEffects.JUMP;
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
