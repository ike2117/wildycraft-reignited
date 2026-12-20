package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import net.minecraft.resources.Identifier;

/** GUI sprite ids (assets/wildycraft/textures/gui/sprites/prayer/...), created once. */
public final class PrayerSprites {
    public static final Identifier BOOK = sprite("book");
    public static final Identifier CELL = sprite("cell");
    public static final Identifier CELL_HOVER = sprite("cell_hover");
    public static final Identifier CELL_SELECTED = sprite("cell_selected");
    public static final Identifier CELL_LOCKED = sprite("cell_locked");
    public static final Identifier TAB = sprite("tab");
    public static final Identifier TAB_SELECTED = sprite("tab_selected");
    public static final Identifier BUTTON = sprite("button");
    public static final Identifier BUTTON_HIGHLIGHTED = sprite("button_highlighted");
    public static final Identifier BUTTON_DISABLED = sprite("button_disabled");
    public static final Identifier XP_BAR = sprite("xp_bar");
    public static final Identifier XP_BAR_FILL = sprite("xp_bar_fill");
    public static final Identifier ORB = sprite("orb");
    public static final Identifier ORB_FILL = sprite("orb_fill");
    public static final Identifier ORB_FILL_LOW = sprite("orb_fill_low");
    public static final Identifier ORB_GLOW = sprite("orb_glow");
    public static final Identifier ORB_STAR = sprite("orb_star");
    public static final Identifier ORB_STAR_ACTIVE = sprite("orb_star_active");
    public static final Identifier LOCK = sprite("lock");

    /** Icon per slot and tier: ICONS[bit][tier]. Single-tier slots repeat their one icon. */
    private static final Identifier[][] ICONS = new Identifier[PrayerSlot.COUNT][3];
    private static final Identifier[] OVERHEADS = new Identifier[7];

    static {
        for (int bit = 0; bit < PrayerSlot.COUNT; bit++) {
            PrayerSlot slot = PrayerSlot.byBit(bit);
            for (int tier = 0; tier < 3; tier++) {
                String name = slot.tierCount() == 1 ? slot.key() : slot.key() + "_" + (tier + 1);
                ICONS[bit][tier] = sprite("icon/" + (slot.tierCount() == 1 || tier < slot.tierCount() ? name : slot.key()));
            }
        }
        OVERHEADS[0] = ICONS[PrayerSlot.PROTECT_FROM_MAGIC.ordinal()][0];
        for (int i = 1; i <= 6; i++) {
            OVERHEADS[i] = ICONS[PrayerSlot.PROTECT_FROM_MAGIC.ordinal() + i - 1][0];
        }
    }

    private PrayerSprites() {
    }

    /** The icon of a slot at a level: the highest unlocked tier, or the first tier while locked. */
    public static Identifier icon(PrayerSlot slot, int level) {
        return ICONS[slot.ordinal()][Math.max(0, slot.tier(level))];
    }

    /** The small icon for an overhead index 1-6. */
    public static Identifier overhead(int index) {
        return OVERHEADS[Math.max(0, Math.min(6, index))];
    }

    private static Identifier sprite(String path) {
        return WildycraftMod.id("prayer/" + path);
    }
}
