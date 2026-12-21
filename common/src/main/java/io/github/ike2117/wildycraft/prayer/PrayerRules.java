package io.github.ike2117.wildycraft.prayer;

/**
 * Canonical prayer rules shared by the book screen and the server: unlock levels, exclusivity, drain and bonuses.
 * Every method is pure integer/float math on a 16-bit mask, so it is safe to call from tick and render code.
 *
 * <ul>
 *   <li>Attack and Strength coexist; Attack/Strength, Ranged and Magic exclude each other.</li>
 *   <li>An advanced prayer (Chivalry, Piety, Rigour, Augury) replaces every basic stat prayer and the other advanced
 *       prayers; a basic stat prayer replaces any advanced prayer.</li>
 *   <li>At most one overhead prayer is active. Rapid Heal combines with everything.</li>
 * </ul>
 */
public final class PrayerRules {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 99;
    public static final float PROTECT_MULTIPLIER = 0.60F;
    /**
     * Prayer bonus drain scaling, after Old School RuneScape's drain resistance of {@code 60 + 2 * bonus}: drain is
     * multiplied by {@code 30 / (30 + bonus)}, so every 30 points of bonus adds another full drain interval
     * (+30 halves the drain, +60 cuts it to a third). Bonus is clamped to [{@link #MIN_PRAYER_BONUS},
     * {@link #MAX_PRAYER_BONUS}]; at the floor a negative bonus doubles the drain.
     */
    public static final double PRAYER_BONUS_SCALE = 30.0;
    public static final double MIN_PRAYER_BONUS = -15.0;
    public static final double MAX_PRAYER_BONUS = 300.0;

    private static final float[] TIER_DAMAGE = {0.05F, 0.10F, 0.15F};
    private static final float[] TIER_CRIT = {0.05F, 0.15F, 0.25F};

    private PrayerRules() {
    }

    /** The mask after turning a slot on or off as a click in the book does, clearing conflicting slots. */
    public static int toggle(int mask, PrayerSlot slot, int level) {
        int clean = sanitizeMask(mask, level);
        if ((clean & slot.bit()) != 0) {
            return clean & ~slot.bit();
        }
        if (slot.tier(level) < 0) {
            return clean;
        }
        return (clean & ~conflicts(slot)) | slot.bit();
    }

    /** The bits that turning on {@code slot} clears. */
    public static int conflicts(PrayerSlot slot) {
        return switch (slot) {
            case ATTACK, STRENGTH -> PrayerSlot.RANGED.bit() | PrayerSlot.MAGIC.bit() | PrayerSlot.ADVANCED_BITS;
            case RANGED -> PrayerSlot.MELEE_BITS | PrayerSlot.MAGIC.bit() | PrayerSlot.ADVANCED_BITS;
            case MAGIC -> PrayerSlot.MELEE_BITS | PrayerSlot.RANGED.bit() | PrayerSlot.ADVANCED_BITS;
            case DEFENCE -> PrayerSlot.ADVANCED_BITS;
            case CHIVALRY, PIETY, RIGOUR, AUGURY -> PrayerSlot.BASIC_BITS | PrayerSlot.ADVANCED_BITS;
            case PROTECT_FROM_MAGIC, PROTECT_FROM_MISSILES, PROTECT_FROM_MELEE, RETRIBUTION, REDEMPTION, SMITE ->
                    PrayerSlot.OVERHEAD_BITS;
            case RAPID_HEAL -> 0;
        };
    }

    /**
     * The canonical form of any mask: unknown and locked bits cleared, and conflicts resolved deterministically
     * (the lowest advanced and overhead bit wins; melee beats ranged beats magic).
     */
    public static int sanitizeMask(int mask, int level) {
        int clean = mask & PrayerSlot.ALL_BITS;
        for (int bit = 0; bit < PrayerSlot.COUNT; bit++) {
            if ((clean & (1 << bit)) != 0 && PrayerSlot.byBit(bit).tier(level) < 0) {
                clean &= ~(1 << bit);
            }
        }
        int advanced = clean & PrayerSlot.ADVANCED_BITS;
        if (advanced != 0) {
            clean = (clean & ~PrayerSlot.ADVANCED_BITS & ~PrayerSlot.BASIC_BITS) | Integer.lowestOneBit(advanced);
        } else if ((clean & PrayerSlot.MELEE_BITS) != 0) {
            clean &= ~(PrayerSlot.RANGED.bit() | PrayerSlot.MAGIC.bit());
        } else if ((clean & PrayerSlot.RANGED.bit()) != 0) {
            clean &= ~PrayerSlot.MAGIC.bit();
        }
        int overhead = clean & PrayerSlot.OVERHEAD_BITS;
        return (clean & ~PrayerSlot.OVERHEAD_BITS) | Integer.lowestOneBit(overhead);
    }

    public static boolean has(int mask, PrayerSlot slot) {
        return (mask & slot.bit()) != 0;
    }

    /** Total drain of a (sanitized) mask in points per minute. */
    public static int drainPerMinute(int mask, int level) {
        int total = 0;
        for (int bit = 0; bit < PrayerSlot.COUNT; bit++) {
            if ((mask & (1 << bit)) != 0) {
                total += PrayerSlot.byBit(bit).drainPerMinute(level);
            }
        }
        return total;
    }

    /** The factor a total Prayer bonus applies to drain: {@code 30 / (30 + bonus)}, with the bonus clamped. */
    public static double drainMultiplier(double prayerBonus) {
        double bonus = Double.isFinite(prayerBonus) ? prayerBonus : 0.0;
        bonus = Math.max(MIN_PRAYER_BONUS, Math.min(MAX_PRAYER_BONUS, bonus));
        return PRAYER_BONUS_SCALE / (PRAYER_BONUS_SCALE + bonus);
    }

    /** Drain in points per minute after the Prayer bonus. */
    public static double effectiveDrainPerMinute(int mask, int level, double prayerBonus) {
        return drainPerMinute(mask, level) * drainMultiplier(prayerBonus);
    }

    /** Seconds the remaining points last at a drain rate, or -1 if nothing drains. */
    public static int durationSeconds(int points, double drainAccumulator, double drainPerMinute) {
        if (drainPerMinute <= 0) {
            return -1;
        }
        double remaining = Math.max(0.0, points - drainAccumulator);
        return (int) Math.floor(remaining * 60.0 / drainPerMinute);
    }

    /** The overhead icon (1-6) a mask shows, or 0. */
    public static int overhead(int mask) {
        int overhead = mask & PrayerSlot.OVERHEAD_BITS;
        if (overhead == 0) {
            return 0;
        }
        return PrayerSlot.byBit(Integer.numberOfTrailingZeros(overhead)).overheadIndex();
    }

    /** Extra melee damage as a fraction (Attack tiers, Chivalry, Piety). */
    public static float meleeDamage(int mask, int level) {
        float bonus = tierBonus(mask, PrayerSlot.ATTACK, level, TIER_DAMAGE);
        bonus = Math.max(bonus, has(mask, PrayerSlot.CHIVALRY) ? 0.10F : 0.0F);
        return Math.max(bonus, has(mask, PrayerSlot.PIETY) ? 0.15F : 0.0F);
    }

    /** Chance of a grounded, fully charged melee critical hit (Strength tiers, Chivalry, Piety). */
    public static float critChance(int mask, int level) {
        float chance = tierBonus(mask, PrayerSlot.STRENGTH, level, TIER_CRIT);
        chance = Math.max(chance, has(mask, PrayerSlot.CHIVALRY) ? 0.15F : 0.0F);
        return Math.max(chance, has(mask, PrayerSlot.PIETY) ? 0.25F : 0.0F);
    }

    /** Incoming combat damage reduction as a fraction (Defence tiers and every advanced prayer). */
    public static float defence(int mask, int level) {
        float bonus = tierBonus(mask, PrayerSlot.DEFENCE, level, TIER_DAMAGE);
        bonus = Math.max(bonus, has(mask, PrayerSlot.CHIVALRY) ? 0.10F : 0.0F);
        int strong = PrayerSlot.PIETY.bit() | PrayerSlot.RIGOUR.bit() | PrayerSlot.AUGURY.bit();
        return Math.max(bonus, (mask & strong) != 0 ? 0.15F : 0.0F);
    }

    /** Extra ranged damage as a fraction (Ranged tiers, Rigour). */
    public static float rangedDamage(int mask, int level) {
        float bonus = tierBonus(mask, PrayerSlot.RANGED, level, TIER_DAMAGE);
        return Math.max(bonus, has(mask, PrayerSlot.RIGOUR) ? 0.20F : 0.0F);
    }

    /** Extra magic damage as a fraction (Magic tiers, Augury). */
    public static float magicDamage(int mask, int level) {
        float bonus = tierBonus(mask, PrayerSlot.MAGIC, level, TIER_DAMAGE);
        return Math.max(bonus, has(mask, PrayerSlot.AUGURY) ? 0.20F : 0.0F);
    }

    private static float tierBonus(int mask, PrayerSlot slot, int level, float[] tiers) {
        if (!has(mask, slot)) {
            return 0.0F;
        }
        int tier = slot.tier(level);
        return tier < 0 ? 0.0F : tiers[tier];
    }

    public static int clampLevel(int level) {
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }
}
