package io.github.ike2117.wildycraft.client.prayer;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerRules;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Tooltip and summary text for prayers, presets and the orb. Built on hover only, never per frame otherwise. */
public final class PrayerTooltips {
    private PrayerTooltips() {
    }

    public static MutableComponent name(PrayerSlot slot, int level) {
        return Component.translatable(slot.nameKey(level));
    }

    /** Hover text for a prayer in the book's grid. */
    public static List<Component> slot(PrayerSlot slot, int level, boolean selected, double prayerBonus) {
        List<Component> lines = new ArrayList<>();
        lines.add(name(slot, level).withStyle(ChatFormatting.GOLD));
        int tier = slot.tier(level);
        if (tier < 0) {
            lines.add(Component.translatable("gui.wildycraft.prayer.locked", slot.minLevel()).withStyle(ChatFormatting.RED));
            lines.add(effect(slot, 0).withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }
        lines.add(effect(slot, tier).withStyle(ChatFormatting.GRAY));
        double drain = slot.drainPerMinute(level) * PrayerRules.drainMultiplier(prayerBonus);
        lines.add(Component.translatable("gui.wildycraft.prayer.drain", rate(drain)).withStyle(ChatFormatting.DARK_AQUA));
        if (tier + 1 < slot.tierCount()) {
            lines.add(Component.translatable("gui.wildycraft.prayer.next_tier",
                    Component.translatable(slot.nameKey(slot.unlockLevel(tier + 1))), slot.unlockLevel(tier + 1))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable(selected ? "gui.wildycraft.prayer.click_remove" : "gui.wildycraft.prayer.click_add")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        return lines;
    }

    /** What a slot does at a tier, with its numbers. */
    public static MutableComponent effect(PrayerSlot slot, int tier) {
        String key = "prayer.wildycraft." + slot.key() + ".desc";
        int level = slot.unlockLevel(Math.min(tier, slot.tierCount() - 1));
        int mask = slot.bit();
        boolean crits = slot == PrayerSlot.STRENGTH || slot == PrayerSlot.CHIVALRY || slot == PrayerSlot.PIETY;
        if (crits && Platform.isModLoaded(PrayerCombat.APOTHIC_ID)) {
            key += ".apothic";
        }
        return switch (slot) {
            case ATTACK, CHIVALRY, PIETY -> Component.translatable(key, percent(PrayerRules.meleeDamage(mask, level)),
                    percent(PrayerRules.critChance(mask, level)), percent(PrayerRules.defence(mask, level)));
            case STRENGTH -> Component.translatable(key, percent(PrayerRules.critChance(mask, level)));
            case DEFENCE -> Component.translatable(key, percent(PrayerRules.defence(mask, level)));
            case RANGED, RIGOUR -> Component.translatable(key, percent(PrayerRules.rangedDamage(mask, level)),
                    percent(PrayerRules.defence(mask, level)));
            case MAGIC, AUGURY -> Component.translatable(key, percent(PrayerRules.magicDamage(mask, level)),
                    percent(PrayerRules.defence(mask, level)));
            default -> Component.translatable(key);
        };
    }

    private static String percent(float fraction) {
        return Integer.toString(Math.round(fraction * 100.0F));
    }

    /** "M:SS", or a dash when nothing drains. */
    public static String duration(int seconds) {
        if (seconds < 0) {
            return "\u2014";
        }
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    /** A drain rate with at most one decimal ("12", "7.5"). */
    public static String rate(double perMinute) {
        double rounded = Math.round(perMinute * 10.0) / 10.0;
        return rounded == Math.rint(rounded) ? Long.toString((long) rounded) : Double.toString(rounded);
    }

    /** A signed Prayer bonus ("+3", "-2", "+0.5"). */
    public static String signed(double bonus) {
        String text = rate(Math.abs(bonus));
        return (bonus < 0.0 ? "-" : "+") + text;
    }

    /** Hover text for the inventory orb; {@code prayerBonus} is the player's total Prayer bonus. */
    public static List<Component> orb(PrayerData data, double prayerBonus) {
        List<Component> lines = new ArrayList<>();
        int preset = data.selectedPreset();
        lines.add(Component.literal(data.presetName(preset)).withStyle(ChatFormatting.GOLD)
                .append(Component.literal("  "))
                .append(Component.translatable(data.active() ? "gui.wildycraft.prayer.on" : "gui.wildycraft.prayer.off")
                        .withStyle(data.active() ? ChatFormatting.AQUA : ChatFormatting.GRAY)));
        lines.add(Component.translatable("gui.wildycraft.prayer.points", data.points(), data.level())
                .withStyle(ChatFormatting.WHITE));
        int mask = data.activeMask();
        double drain = PrayerRules.effectiveDrainPerMinute(mask, data.level(), prayerBonus);
        lines.add(Component.translatable("gui.wildycraft.prayer.drain", rate(drain)).withStyle(ChatFormatting.DARK_AQUA));
        if (prayerBonus != 0.0) {
            lines.add(Component.translatable("gui.wildycraft.prayer.bonus", signed(prayerBonus),
                    String.format(Locale.ROOT, "%.2f", PrayerRules.drainMultiplier(prayerBonus))).withStyle(ChatFormatting.DARK_AQUA));
        }
        lines.add(Component.translatable("gui.wildycraft.prayer.duration",
                duration(PrayerRules.durationSeconds(data.points(), data.drainAccumulator(), drain))).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.wildycraft.prayer.orb_controls").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
