package io.github.ike2117.wildycraft.prayer;

/** The classic 1-99 skill experience curve: level 2 at 83 XP, level 99 at 13,034,431 XP. */
public final class PrayerXp {
    /** XP_FOR_LEVEL[level] is the experience needed to reach that level; index 0 is unused. */
    private static final int[] XP_FOR_LEVEL = new int[PrayerRules.MAX_LEVEL + 1];
    public static final double MAX_XP;

    static {
        double points = 0.0;
        XP_FOR_LEVEL[1] = 0;
        for (int level = 1; level < PrayerRules.MAX_LEVEL; level++) {
            points += Math.floor(level + 300.0 * Math.pow(2.0, level / 7.0));
            XP_FOR_LEVEL[level + 1] = (int) Math.floor(points / 4.0);
        }
        MAX_XP = XP_FOR_LEVEL[PrayerRules.MAX_LEVEL];
    }

    private PrayerXp() {
    }

    /** XP needed to reach a level (1-99). */
    public static int xpForLevel(int level) {
        return XP_FOR_LEVEL[PrayerRules.clampLevel(level)];
    }

    /** The level for an amount of XP. */
    public static int levelForXp(double xp) {
        int level = PrayerRules.MIN_LEVEL;
        for (int next = 2; next <= PrayerRules.MAX_LEVEL; next++) {
            if (xp < XP_FOR_LEVEL[next]) {
                break;
            }
            level = next;
        }
        return level;
    }

    /** Progress from the current level to the next as 0..1 (1 at level 99). */
    public static float progress(double xp, int level) {
        if (level >= PrayerRules.MAX_LEVEL) {
            return 1.0F;
        }
        int start = xpForLevel(level);
        int end = xpForLevel(level + 1);
        return (float) Math.max(0.0, Math.min(1.0, (xp - start) / Math.max(1, end - start)));
    }
}
