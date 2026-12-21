package io.github.ike2117.wildycraft.prayer;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

/**
 * Prayer effects in combat. Damage hooks are called by each loader (NeoForge's incoming-damage event, a Fabric mixin)
 * and by Architectury's post-damage and death events; all of them run on the server.
 */
public final class PrayerCombat {
    /** Apothic Attributes' mod id, which is also its attribute namespace (Forge only on 1.20.1, as "attributeslib"). */
    //? if >=1.21 {
    public static final String APOTHIC_ID = "apothic_attributes";
    //?} else {
    /*public static final String APOTHIC_ID = "attributeslib";
    *///?}
    /** Per-swing crit chance bonus on Apothic's crit_chance while a grounded Strength-type prayer swing resolves. */
    //? if >=26.1 {
    public static final Identifier APOTHIC_SWING_MODIFIER = WildycraftMod.id("prayer_swing_crit_chance");
    private static final Identifier APOTHIC_CRIT_CHANCE = Identifier.fromNamespaceAndPath(APOTHIC_ID, "crit_chance");
    //?} elif >=1.21 {
    /*public static final ResourceLocation APOTHIC_SWING_MODIFIER = WildycraftMod.id("prayer_swing_crit_chance");
    private static final ResourceLocation APOTHIC_CRIT_CHANCE = ResourceLocation.fromNamespaceAndPath(APOTHIC_ID, "crit_chance");
    *///?} else {
    /*public static final UUID APOTHIC_SWING_MODIFIER = UUID.nameUUIDFromBytes(
            "wildycraft:prayer_swing_crit_chance".getBytes(java.nio.charset.StandardCharsets.UTF_8));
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
        int hit = 0;
        for (int i = 0; i < nearby.size() && i < RETRIBUTION_MAX_TARGETS; i++) {
            LivingEntity target = nearby.get(i);
            if (ServerCompat.hurt(target, world, player.damageSources().indirectMagic(player, player), damage)) {
                hit++;
            }
        }
        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.5, player.getZ(), 60,
                RETRIBUTION_RADIUS / 2.0, 0.3, RETRIBUTION_RADIUS / 2.0, 0.05);
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM,
                player.getSoundSource(), 0.6F, 1.6F);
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

    /** The vanilla crit rules, minus the airborne requirement (vanilla's own crit stays airborne-only). */
    private static boolean canGroundedCrit(ServerPlayer player, Entity target) {
        return target instanceof LivingEntity && player.onGround() && !player.onClimbable() && !player.isInWater()
                && !ServerCompat.isMobilityRestricted(player) && !player.isPassenger() && !player.isSprinting();
    }

    /**
     * Without Apothic Attributes: called when vanilla decided a fully charged swing is not a crit. Strength-type
     * prayers may turn a grounded swing into a normal vanilla crit, so a jump crit is never doubled.
     */
    public static boolean rollGroundedCrit(ServerPlayer player, Entity target) {
        if (Platform.isModLoaded(APOTHIC_ID) || !canGroundedCrit(player, target)) {
            return false;
        }
        PrayerData data = PrayerService.data(player);
        float chance = PrayerRules.critChance(data.effectiveMask(), data.level());
        return chance > 0.0F && player.getRandom().nextFloat() < chance;
    }

    /**
     * With Apothic Attributes: instead of a second, independent crit roll, the prayer's chance is added to Apothic's
     * own crit chance for this one grounded, fully charged swing, so Apothic rolls once with its crit damage. The
     * modifier carries this mod's id only and is removed when the swing ends (and by the next tick as a backstop).
     */
    public static void beginApothicSwing(ServerPlayer player, Entity target) {
        if (!Platform.isModLoaded(APOTHIC_ID) || player.getAttackStrengthScale(0.5F) <= 0.9F
                || !canGroundedCrit(player, target)) {
            return;
        }
        PrayerData data = PrayerService.data(player);
        float chance = PrayerRules.critChance(data.effectiveMask(), data.level());
        AttributeInstance critChance = apothicCritChance(player);
        if (chance <= 0.0F || critChance == null) {
            return;
        }
        //? if >=1.21 {
        critChance.addOrUpdateTransientModifier(new AttributeModifier(APOTHIC_SWING_MODIFIER, chance,
                AttributeModifier.Operation.ADD_VALUE));
        //?} else {
        /*// 1.20.1 has no addOrUpdate, and adding a modifier whose UUID is already present throws.
        critChance.removeModifier(APOTHIC_SWING_MODIFIER);
        critChance.addTransientModifier(new AttributeModifier(APOTHIC_SWING_MODIFIER, "Prayer swing crit chance", chance,
                AttributeModifier.Operation.ADDITION));
        *///?}
        data.setApothicSwing(true);
    }

    /** Removes the per-swing Apothic modifier if a swing added one. */
    public static void endApothicSwing(ServerPlayer player, PrayerData data) {
        if (!data.apothicSwing()) {
            return;
        }
        data.setApothicSwing(false);
        AttributeInstance critChance = apothicCritChance(player);
        if (critChance != null && critChance.getModifier(APOTHIC_SWING_MODIFIER) != null) {
            critChance.removeModifier(APOTHIC_SWING_MODIFIER);
        }
    }

    /** Apothic's crit chance attribute on the player, or null without Apothic. */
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
