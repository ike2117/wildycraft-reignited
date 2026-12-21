package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;

/** GUI sprites (assets/wildycraft/textures/gui/sprites/prayer/...), created once. */
public final class PrayerSprites {
    public static final PrayerSprite BOOK = sprite("book", 288, 180);
    public static final PrayerSprite CELL = sprite("cell", 26, 26);
    public static final PrayerSprite CELL_HOVER = sprite("cell_hover", 26, 26);
    public static final PrayerSprite CELL_SELECTED = sprite("cell_selected", 26, 26);
    public static final PrayerSprite CELL_LOCKED = sprite("cell_locked", 26, 26);
    public static final PrayerSprite TAB = nineSlice("tab", 22, 18);
    public static final PrayerSprite TAB_SELECTED = nineSlice("tab_selected", 22, 18);
    public static final PrayerSprite BUTTON = nineSlice("button", 20, 16);
    public static final PrayerSprite BUTTON_HIGHLIGHTED = nineSlice("button_highlighted", 20, 16);
    public static final PrayerSprite BUTTON_DISABLED = nineSlice("button_disabled", 20, 16);
    public static final PrayerSprite XP_BAR = sprite("xp_bar", 122, 6);
    public static final PrayerSprite XP_BAR_FILL = sprite("xp_bar_fill", 120, 4);
    public static final PrayerSprite ORB = sprite("orb", 22, 22);
    public static final PrayerSprite ORB_FILL = sprite("orb_fill", 18, 18);
    public static final PrayerSprite ORB_FILL_LOW = sprite("orb_fill_low", 18, 18);
    public static final PrayerSprite ORB_GLOW = sprite("orb_glow", 26, 26);
    public static final PrayerSprite ORB_STAR = sprite("orb_star", 16, 16);
    public static final PrayerSprite ORB_STAR_ACTIVE = sprite("orb_star_active", 16, 16);
    public static final PrayerSprite LOCK = sprite("lock", 8, 8);

    /** Icon per slot and tier: ICONS[bit][tier]. Single-tier slots repeat their one icon. */
    private static final PrayerSprite[][] ICONS = new PrayerSprite[PrayerSlot.COUNT][3];
    private static final PrayerSprite[] OVERHEADS = new PrayerSprite[7];

    static {
        for (int bit = 0; bit < PrayerSlot.COUNT; bit++) {
            PrayerSlot slot = PrayerSlot.byBit(bit);
            for (int tier = 0; tier < 3; tier++) {
                String name = slot.tierCount() == 1 ? slot.key() : slot.key() + "_" + (tier + 1);
                ICONS[bit][tier] = sprite("icon/" + (slot.tierCount() == 1 || tier < slot.tierCount() ? name : slot.key()), 16, 16);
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
    public static PrayerSprite icon(PrayerSlot slot, int level) {
        return ICONS[slot.ordinal()][Math.max(0, slot.tier(level))];
    }

    /** The small icon for an overhead index 1-6. */
    public static PrayerSprite overhead(int index) {
        return OVERHEADS[Math.max(0, Math.min(6, index))];
    }

    private static PrayerSprite sprite(String path, int width, int height) {
        return new PrayerSprite(spriteId(path), width, height, 0);
    }

    /** A sprite whose .mcmeta declares nine-slice scaling with a 3-pixel border. */
    private static PrayerSprite nineSlice(String path, int width, int height) {
        return new PrayerSprite(spriteId(path), width, height, 3);
    }

    //? if >=26.1 {
    private static net.minecraft.resources.Identifier spriteId(String path) {
        return WildycraftMod.id("prayer/" + path);
    }
    //?} elif >=1.21 {
    /*private static net.minecraft.resources.ResourceLocation spriteId(String path) {
        return WildycraftMod.id("prayer/" + path);
    }
    *///?} else {
    /*private static net.minecraft.resources.ResourceLocation spriteId(String path) {
        return WildycraftMod.id("textures/gui/sprites/prayer/" + path + ".png");
    }
    *///?}
}
