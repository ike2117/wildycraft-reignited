package io.github.ike2117.wildycraft.prayer;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.MeleeCrit;
import java.util.ArrayList;
import java.util.List;
//? if >=1.21 {
import java.util.Optional;
import net.minecraft.core.Holder;
//?} else {
/*import java.util.UUID;
*///?}
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Prayer effects in combat. Damage hooks are called by each loader (the event for incoming damage) and by
 * Architectury's post-damage and death events; all of them run on the server.
 */
public final class PrayerCombat {
    /** Apothic Attributes' mod id, which is also its attribute namespace ("attributeslib" on 1.20.1). */
    //? if >=1.21 {
    public static final String APOTHIC_ID = "apothic_attributes";
    //?} else {
    /*public static final String APOTHIC_ID = "attributeslib";
    *///?}
    /** The modifier on Apothic's crit_chance while a Strength-type prayer is in effect. */
    //? if >=26.1 {
    public static final Identifier APOTHIC_CRIT_MODIFIER = WildycraftMod.id("prayer_crit_chance");
    /** The copy of {@link MeleeCrit} on Apothic's crit_chance. */
    public static final Identifier ARMOR_CRIT_MODIFIER = WildycraftMod.id("armor_crit_chance");
    private static final Identifier NO_CRIT_MODIFIER = WildycraftMod.id("retribution_no_crit");
    private static final Identifier APOTHIC_CRIT_CHANCE = Identifier.fromNamespaceAndPath(APOTHIC_ID, "crit_chance");
    //?} elif >=1.21 {
    /*public static final ResourceLocation APOTHIC_CRIT_MODIFIER = WildycraftMod.id("prayer_crit_chance");
    public static final ResourceLocation ARMOR_CRIT_MODIFIER = WildycraftMod.id("armor_crit_chance");
    private static final ResourceLocation NO_CRIT_MODIFIER = WildycraftMod.id("retribution_no_crit");
    private static final ResourceLocation APOTHIC_CRIT_CHANCE = ResourceLocation.fromNamespaceAndPath(APOTHIC_ID, "crit_chance");
    *///?} else {
    /*public static final UUID APOTHIC_CRIT_MODIFIER = UUID.nameUUIDFromBytes(
            "wildycraft:prayer_crit_chance".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    public static final UUID ARMOR_CRIT_MODIFIER = UUID.nameUUIDFromBytes(
            "wildycraft:armor_crit_chance".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static final UUID NO_CRIT_MODIFIER = UUID.nameUUIDFromBytes(
            "wildycraft:retribution_no_crit".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static final ResourceLocation APOTHIC_CRIT_CHANCE = new ResourceLocation(APOTHIC_ID, "crit_chance");
    *///?}

    public static final float SMITE_FRACTION = 0.25F;
    public static final float REDEMPTION_THRESHOLD = 0.10F;
    public static final float REDEMPTION_HEAL_FRACTION = 0.25F;
    public static final float REDEMPTION_HEAL_CAP = 10.0F;
    public static final double RETRIBUTION_RADIUS = 3.5;
    public static final int RETRIBUTION_MAX_TARGETS = 32;
    public static final int RAPID_HEAL_INTERVAL = 80;
    /** Vanilla's food requirement for natural regeneration from food (FoodData#tick). */
    public static final int RAPID_HEAL_MIN_FOOD = 18;
    public static final float RAPID_HEAL_EXHAUSTION = 6.0F;

    private PrayerCombat() {
    }

    // ---- Damage classification (data-pack tags, extensible by other mods) ----

    public static boolean isMagic(DamageSource source) {
        return source.is(PrayerContent.PRAYER_MAGIC);
    }

    public static boolean isRanged(DamageSource source) {
        return !isMagic(source) && source.is(PrayerContent.PRAYER_RANGED);
    }

    /** Tagged melee damage, or any direct hit by a living attacker that is not ranged, magic or an explosion. */
    public static boolean isMelee(DamageSource source) {
        if (isMagic(source) || isRanged(source) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        if (source.is(PrayerContent.PRAYER_MELEE)) {
            return true;
        }
        Entity attacker = source.getEntity();
        return attacker instanceof LivingEntity && source.getDirectEntity() == attacker;
    }

    // ---- Incoming and outgoing damage ----

    /**
     * Applies offensive ranged/magic prayers of a player attacker, then the defending player's Defence reduction and
     * matching Protect prayer. Called before armor, so the result scales like vanilla damage.
     */
    public static float modifyIncomingDamage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0.0F || target.level().isClientSide()) {
            return amount;
        }
        float result = amount;
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != target) {
            result *= 1.0F + outgoingBonus(attacker, source);
        }
        if (target instanceof ServerPlayer defender && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            result *= incomingMultiplier(defender, source);
        }
        return result;
    }

    private static float outgoingBonus(ServerPlayer attacker, DamageSource source) {
        PrayerData data = PrayerService.data(attacker);
        int mask = data.effectiveMask();
        if (mask == 0) {
            return 0.0F;
        }
        if (isMagic(source)) {
            return PrayerRules.magicDamage(mask, data.level());
        }
        return isRanged(source) ? PrayerRules.rangedDamage(mask, data.level()) : 0.0F;
    }

    private static float incomingMultiplier(ServerPlayer defender, DamageSource source) {
        PrayerData data = PrayerService.data(defender);
        int mask = data.effectiveMask();
        if (mask == 0) {
            return 1.0F;
        }
        boolean magic = isMagic(source);
        boolean ranged = isRanged(source);
        boolean melee = isMelee(source);
        boolean combat = source.getEntity() != null || magic || ranged || melee || source.is(DamageTypeTags.IS_EXPLOSION);
        float multiplier = combat ? 1.0F - PrayerRules.defence(mask, data.level()) : 1.0F;
        boolean protect = magic && PrayerRules.has(mask, PrayerSlot.PROTECT_FROM_MAGIC)
                || ranged && PrayerRules.has(mask, PrayerSlot.PROTECT_FROM_MISSILES)
                || melee && PrayerRules.has(mask, PrayerSlot.PROTECT_FROM_MELEE);
        return protect ? multiplier * PrayerRules.PROTECT_MULTIPLIER : multiplier;
    }

    // ---- After damage: Smite and Redemption ----

    /** Architectury post-damage hook; {@code dealt} is the health actually lost. */
    public static void onDamagePost(LivingEntity victim, DamageSource source, float dealt) {
        if (!(victim instanceof ServerPlayer target) || dealt <= 0.0F) {
            return;
        }
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != target) {
            applySmite(attacker, target, dealt);
        }
        tryRedemption(target);
    }

    private static void applySmite(ServerPlayer attacker, ServerPlayer target, float dealt) {
        if (!PrayerRules.has(PrayerService.data(attacker).effectiveMask(), PrayerSlot.SMITE)) {
            return;
        }
        PrayerData victim = PrayerService.data(target);
        if (victim.points() <= 0 && victim.drainAccumulator() == 0.0) {
            return;
        }
        PrayerService.drain(target, victim, dealt * SMITE_FRACTION);
    }

    /** Below 10% health after surviving a hit, Redemption heals (capped) and uses up every Prayer point. */
    public static boolean tryRedemption(ServerPlayer player) {
        PrayerData data = PrayerService.data(player);
        if (!PrayerRules.has(data.effectiveMask(), PrayerSlot.REDEMPTION) || !player.isAlive()) {
            return false;
        }
        float health = player.getHealth();
        if (health <= 0.0F || health >= player.getMaxHealth() * REDEMPTION_THRESHOLD) {
            return false;
        }
        player.heal(redemptionHeal(player.getMaxHealth()));
        data.setPoints(0);
        data.setDrainAccumulator(0.0);
        ServerCompat.level(player).sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(),
                30, 0.4, 0.6, 0.4, 0.2);
        PrayerService.playSound(player, SoundEvents.TOTEM_USE, 1.3F);
        PrayerService.deactivate(player, data, PrayerService.Reason.REDEMPTION);
        return true;
    }

    public static float redemptionHeal(float maxHealth) {
        return Math.min(maxHealth * REDEMPTION_HEAL_FRACTION, REDEMPTION_HEAL_CAP);
    }

    // ---- Death: Retribution ----

    /**
     * Architectury death hook for players: prayers off, then Retribution's burst. Turning prayers off first keeps the
     * caster's own outgoing-damage prayers (Augury, Mystic Might) from scaling the burst.
     */
    public static void onPlayerDeath(ServerPlayer player, DamageSource source) {
        PrayerData data = PrayerService.data(player);
        boolean retribution = PrayerRules.has(data.effectiveMask(), PrayerSlot.RETRIBUTION);
        int level = data.level();
        PrayerService.deactivate(player, data, PrayerService.Reason.DEATH);
        if (retribution) {
            retribution(player, level);
        }
    }

    /** Damages up to 32 living things within 3.5 blocks, skipping the caster, spectators, creative players and allies. */
    public static int retribution(ServerPlayer player, int level) {
        ServerLevel world = ServerCompat.level(player);
        AABB box = player.getBoundingBox().inflate(RETRIBUTION_RADIUS);
        List<LivingEntity> nearby = new ArrayList<>(RETRIBUTION_MAX_TARGETS);
        float damage = 2.0F + 0.12F * level;
        double maxDistanceSq = RETRIBUTION_RADIUS * RETRIBUTION_RADIUS;
        world.getEntities(EntityTypeTest.forClass(LivingEntity.class), box,
                target -> isRetributionTarget(player, target) && target.distanceToSqr(player) <= maxDistanceSq,
                nearby, RETRIBUTION_MAX_TARGETS);
        int hit = hurtAll(player, world, nearby, damage);
        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.5, player.getZ(), 60,
                RETRIBUTION_RADIUS / 2.0, 0.3, RETRIBUTION_RADIUS / 2.0, 0.05);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM,
                player.getSoundSource(), 0.6F, 1.6F);
        return hit;
    }

    /** Deals Retribution's damage from one source instance, so {@link #beginCritScope} can stop it from critting. */
    private static int hurtAll(ServerPlayer player, ServerLevel world, List<LivingEntity> targets, float damage) {
        PrayerData data = PrayerService.data(player);
        DamageSource source = player.damageSources().indirectMagic(player, player);
        int hit = 0;
        data.setRetributionSource(source);
        try {
            for (int i = 0; i < targets.size() && i < RETRIBUTION_MAX_TARGETS; i++) {
                hit += ServerCompat.hurt(targets.get(i), world, source, damage) ? 1 : 0;
            }
        } finally {
            data.setRetributionSource(null);
        }
        return hit;
    }

    private static boolean isRetributionTarget(ServerPlayer caster, LivingEntity target) {
        if (target == caster || !target.isAlive() || target.isSpectator() || caster.isAlliedTo(target)) {
            return false;
        }
        return !(target instanceof Player other && other.isCreative());
    }

    // ---- Rapid Heal ----

    /**
     * Rapid Heal doubles slow natural regeneration: every 80 ticks it heals 1 health with the same 6.0 exhaustion
     * vanilla charges, but only while the natural regeneration game rule is on and food is at least 18.
     */
    public static void tickRapidHeal(ServerPlayer player, PrayerData data) {
        if (data.tickRapidHeal() % RAPID_HEAL_INTERVAL != 0) {
            return;
        }
        if (!ServerCompat.naturalRegeneration(ServerCompat.level(player)) || !player.isHurt()) {
            return;
        }
        if (player.getFoodData().getFoodLevel() < RAPID_HEAL_MIN_FOOD) {
            return;
        }
        player.heal(1.0F);
        player.causeFoodExhaustion(RAPID_HEAL_EXHAUSTION);
    }

    // ---- Critical hits ----

    /**
     * Whether a player's damage may use the prayer and armor crit bonuses: a direct hit of a melee damage type, dealt
     * with a melee weapon. Sweeps count, as they reuse the swing's source. Projectiles, spells, thorns, Retribution and
     * other mods' bonus damage types do not. Judged by the damage source, so damage caused in the middle of a swing gets
     * its own answer.
     */
    public static boolean isMeleeWeaponHit(ServerPlayer attacker, DamageSource source) {
        if (source.getEntity() != attacker || source.getDirectEntity() != attacker
                || !source.is(PrayerContent.PRAYER_MELEE) || !isMelee(source)) {
            return false;
        }
        // Other melee types come from the weapon itself, and a charged spear may be in the offhand.
        return !source.is(DamageTypes.PLAYER_ATTACK) || isMeleeWeapon(attacker.getMainHandItem());
    }

    /**
     * Fists count, as does anything that adds attack damage in the main hand: swords, axes, tools, tridents, modded
     * weapons. Other held items, such as a bow or a stick, do not.
     */
    public static boolean isMeleeWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        double[] damage = new double[1];
        //? if >=1.21 {
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                damage[0] += modifier.amount();
            }
        });
        //?} else {
        /*for (AttributeModifier modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                damage[0] += modifier.getAmount();
            }
        }
        *///?}
        return damage[0] > 0.0;
    }

    /**
     * The Strength-type prayers' crit chance is a flat modifier on Apothic's crit chance while they are in effect, and so
     * is the melee crit chance of worn armor, so both show on the attribute. Apothic rolls that attribute for all of a
     * player's damage, so the loaders call this before its roll and {@link #endCritScope} after it: anything but a melee
     * weapon hit loses both bonuses, and Retribution gets no crit chance at all. Only this mod's modifiers are added or
     * removed. Both calls happen within one damage event, so clients never see a change.
     */
    public static void beginCritScope(DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        PrayerData data = PrayerService.data(attacker);
        boolean suspended = data.critSuspended();
        boolean blocked = data.critBlocked();
        boolean retribution = source == data.retributionSource();
        double armorCrit = MeleeCrit.value(attacker);
        // Something may have changed the armor's crit chance earlier in this tick.
        boolean staleArmor = !suspended && armorCrit != data.mirroredArmorCrit();
        boolean meleeCrit = armorCrit > 0.0 || PrayerRules.critChance(data.effectiveMask(), data.level()) > 0.0F;
        if (!suspended && !retribution && !meleeCrit) {
            data.pushCritScope(false, false); // Nothing to withhold; the scope still has to balance endCritScope.
        } else {
            data.pushCritScope(!isMeleeWeaponHit(attacker, source), retribution);
        }
        if (staleArmor || suspended != data.critSuspended() || blocked != data.critBlocked()) {
            refreshCritScope(attacker, data);
        }
    }

    /** Ends the innermost {@link #beginCritScope}; must also run when the damage was canceled. */
    public static void endCritScope(DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        PrayerData data = PrayerService.data(attacker);
        boolean suspended = data.critSuspended();
        boolean blocked = data.critBlocked();
        data.popCritScope();
        if (suspended != data.critSuspended() || blocked != data.critBlocked()) {
            refreshCritScope(attacker, data);
        }
    }

    /**
     * Brings this mod's modifiers on Apothic's crit chance in line with the prayers in effect, the worn armor and the
     * current crit scope. Every player has that attribute, as Apothic is required, so a missing one is reported.
     */
    static void refreshApothicCrit(ServerPlayer player, PrayerData data) {
        AttributeInstance critChance = apothicCritChance(player);
        if (critChance == null) {
            WildycraftMod.LOGGER.error("Player {} has no {} attribute, so prayers and armor cannot add crit chance",
                    player.getScoreboardName(), APOTHIC_CRIT_CHANCE);
            return;
        }
        refreshCrit(critChance, player, data);
    }

    /** The same whenever it may be needed, which is too often to report a missing attribute again: joining did that. */
    private static void refreshCritScope(ServerPlayer player, PrayerData data) {
        AttributeInstance critChance = apothicCritChance(player);
        if (critChance != null) {
            refreshCrit(critChance, player, data);
        }
    }

    /** Copies the player's melee crit chance onto Apothic's crit chance if it changed. Allocation-free if it did not. */
    public static void refreshArmorCrit(ServerPlayer player, PrayerData data) {
        if (!data.critSuspended() && MeleeCrit.value(player) != data.mirroredArmorCrit()) {
            refreshCritScope(player, data);
        }
    }

    private static void refreshCrit(AttributeInstance critChance, ServerPlayer player, PrayerData data) {
        refreshNoCrit(critChance, data.critBlocked());
        boolean suspended = data.critSuspended();
        double prayerCrit = suspended ? 0.0 : PrayerRules.critChance(data.effectiveMask(), data.level());
        double armorCrit = suspended ? 0.0 : MeleeCrit.value(player);
        setModifier(critChance, APOTHIC_CRIT_MODIFIER, prayerCrit);
        setModifier(critChance, ARMOR_CRIT_MODIFIER, armorCrit);
        data.setMirroredArmorCrit(armorCrit);
    }

    /** Sets one of this mod's flat modifiers on the crit chance, or removes it at 0. */
    //? if >=26.1 {
    private static void setModifier(AttributeInstance critChance, Identifier id, double chance) {
    //?} elif >=1.21 {
    /*private static void setModifier(AttributeInstance critChance, ResourceLocation id, double chance) {
    *///?} else {
    /*private static void setModifier(AttributeInstance critChance, UUID id, double chance) {
    *///?}
        if (chance <= 0.0) {
            critChance.removeModifier(id);
            return;
        }
        //? if >=1.21 {
        critChance.addOrUpdateTransientModifier(new AttributeModifier(id, chance, AttributeModifier.Operation.ADD_VALUE));
        //?} else {
        /*// 1.20.1 has no addOrUpdate, and adding a modifier whose UUID is already present throws.
        AttributeModifier current = critChance.getModifier(id);
        if (current != null && current.getAmount() == chance) {
            return;
        }
        critChance.removeModifier(id);
        critChance.addTransientModifier(new AttributeModifier(id, "Wildycraft melee crit chance", chance,
                AttributeModifier.Operation.ADDITION));
        *///?}
    }

    /** A -100% total multiplier, so no crit chance from any source applies to the damage being resolved. */
    private static void refreshNoCrit(AttributeInstance critChance, boolean blocked) {
        critChance.removeModifier(NO_CRIT_MODIFIER);
        if (!blocked) {
            return;
        }
        //? if >=1.21 {
        critChance.addTransientModifier(new AttributeModifier(NO_CRIT_MODIFIER, -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        //?} else {
        /*critChance.addTransientModifier(new AttributeModifier(NO_CRIT_MODIFIER, "Retribution cannot crit", -1.0,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
        *///?}
    }

    /** Apothic's crit chance on the player; null only if Apothic no longer registers it or gives it to players. */
    @Nullable
    private static AttributeInstance apothicCritChance(ServerPlayer player) {
        //? if >=26.1 {
        Optional<Holder.Reference<Attribute>> attribute = BuiltInRegistries.ATTRIBUTE.get(APOTHIC_CRIT_CHANCE);
        //?} elif >=1.21 {
        /*Optional<Holder.Reference<Attribute>> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(APOTHIC_CRIT_CHANCE);
        *///?}
        //? if >=1.21 {
        return attribute.isPresent() ? player.getAttribute(attribute.get()) : null;
        //?} else {
        /*Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(APOTHIC_CRIT_CHANCE);
        return attribute == null ? null : player.getAttribute(attribute);
        *///?}
    }
}
