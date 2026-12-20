package io.github.ike2117.wildycraft.prayer;

/**
 * The 16 prayer slots of the 4x4 book grid; the ordinal is the slot's bit in a preset mask. The five basic stat
 * prayers evolve: each has three tiers that unlock at increasing Prayer levels, and the highest unlocked tier is the
 * one that applies. Bonuses are fractions (0.05 = 5%); drain rates are Prayer points per minute.
 */
public enum PrayerSlot {
    ATTACK("attack", Kind.BASIC, new int[] {7, 16, 34}, new int[] {4, 8, 12}),
    STRENGTH("strength", Kind.BASIC, new int[] {4, 13, 31}, new int[] {4, 8, 12}),
    DEFENCE("defence", Kind.BASIC, new int[] {1, 10, 28}, new int[] {4, 8, 12}),
    RANGED("ranged", Kind.BASIC, new int[] {8, 26, 44}, new int[] {4, 8, 12}),
    MAGIC("magic", Kind.BASIC, new int[] {9, 27, 45}, new int[] {4, 8, 12}),
    RAPID_HEAL("rapid_heal", Kind.UTILITY, new int[] {22}, new int[] {2}),
    PROTECT_FROM_MAGIC("protect_from_magic", Kind.OVERHEAD, new int[] {37}, new int[] {15}),
    PROTECT_FROM_MISSILES("protect_from_missiles", Kind.OVERHEAD, new int[] {40}, new int[] {15}),
    PROTECT_FROM_MELEE("protect_from_melee", Kind.OVERHEAD, new int[] {43}, new int[] {15}),
    RETRIBUTION("retribution", Kind.OVERHEAD, new int[] {46}, new int[] {5}),
    REDEMPTION("redemption", Kind.OVERHEAD, new int[] {49}, new int[] {10}),
    SMITE("smite", Kind.OVERHEAD, new int[] {52}, new int[] {20}),
    CHIVALRY("chivalry", Kind.ADVANCED, new int[] {60}, new int[] {20}),
    PIETY("piety", Kind.ADVANCED, new int[] {70}, new int[] {25}),
    RIGOUR("rigour", Kind.ADVANCED, new int[] {74}, new int[] {25}),
    AUGURY("augury", Kind.ADVANCED, new int[] {77}, new int[] {25});

    /** Which exclusivity group a slot belongs to. */
    public enum Kind {
        BASIC, UTILITY, OVERHEAD, ADVANCED
    }

    public static final int COUNT = 16;
    public static final int ALL_BITS = (1 << COUNT) - 1;
    public static final int BASIC_BITS = 0b11111;
    public static final int MELEE_BITS = 0b00011;
    public static final int OVERHEAD_BITS = 0b111111 << 6;
    public static final int ADVANCED_BITS = 0b1111 << 12;

    private final String key;
    private final Kind kind;
    private final int[] unlockLevels;
    private final int[] drainPerMinute;

    PrayerSlot(String key, Kind kind, int[] unlockLevels, int[] drainPerMinute) {
        this.key = key;
        this.kind = kind;
        this.unlockLevels = unlockLevels;
        this.drainPerMinute = drainPerMinute;
    }

    /** Values in bit order, without allocating a copy. */
    public static PrayerSlot byBit(int bit) {
        return switch (bit) {
            case 0 -> ATTACK;
            case 1 -> STRENGTH;
            case 2 -> DEFENCE;
            case 3 -> RANGED;
            case 4 -> MAGIC;
            case 5 -> RAPID_HEAL;
            case 6 -> PROTECT_FROM_MAGIC;
            case 7 -> PROTECT_FROM_MISSILES;
            case 8 -> PROTECT_FROM_MELEE;
            case 9 -> RETRIBUTION;
            case 10 -> REDEMPTION;
            case 11 -> SMITE;
            case 12 -> CHIVALRY;
            case 13 -> PIETY;
            case 14 -> RIGOUR;
            case 15 -> AUGURY;
            default -> throw new IllegalArgumentException("No prayer slot for bit " + bit);
        };
    }

    public String key() {
        return key;
    }

    public Kind kind() {
        return kind;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public int tierCount() {
        return unlockLevels.length;
    }

    /** The Prayer level that unlocks a tier (0-based). */
    public int unlockLevel(int tier) {
        return unlockLevels[tier];
    }

    /** The level that unlocks the first tier. */
    public int minLevel() {
        return unlockLevels[0];
    }

    /** The highest tier unlocked at a level, or -1 if the slot is still locked. */
    public int tier(int level) {
        int tier = -1;
        for (int i = 0; i < unlockLevels.length; i++) {
            if (level >= unlockLevels[i]) {
                tier = i;
            }
        }
        return tier;
    }

    /** Drain in points per minute at a level, or 0 while locked. */
    public int drainPerMinute(int level) {
        int tier = tier(level);
        return tier < 0 ? 0 : drainPerMinute[tier];
    }

    /** The overhead icon index (1-6) of an overhead prayer, or 0 for any other slot. */
    public int overheadIndex() {
        return kind == Kind.OVERHEAD ? ordinal() - PROTECT_FROM_MAGIC.ordinal() + 1 : 0;
    }

    /** Translation key of the slot's current name: the tier name for evolving slots. */
    public String nameKey(int level) {
        if (tierCount() == 1) {
            return "prayer.wildycraft." + key;
        }
        return "prayer.wildycraft." + key + "." + Math.max(0, tier(level));
    }
}
