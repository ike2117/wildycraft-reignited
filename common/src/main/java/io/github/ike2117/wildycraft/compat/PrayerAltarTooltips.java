package io.github.ike2117.wildycraft.compat;

import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.prayer.PrayerProgression;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Shared HUD tooltip lines for Prayer Altars, consumed by optional block-info overlays such as Jade.
 */
public final class PrayerAltarTooltips {
    // Overlays ask again and again while a player looks at an altar, so each text is made once.
    private static final List<Component> OAK = make(PrayerAltarBlock.Tier.OAK, 0);
    private static final List<Component> DARK = make(PrayerAltarBlock.Tier.DARK, 0);
    /** By the number of lit candles. */
    private static final List<List<Component>> GILDED = IntStream.rangeClosed(0, PrayerProgression.MAX_CANDLES)
            .mapToObj(lit -> make(PrayerAltarBlock.Tier.GILDED, lit)).toList();

    private PrayerAltarTooltips() {
    }

    /** The lines for the Prayer Altar at {@code pos} as it is now. Shared, so not to be changed. */
    public static List<Component> lines(Level level, BlockPos pos, PrayerAltarBlock.Tier tier) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(pos, "pos");
        return switch (Objects.requireNonNull(tier, "tier")) {
            case OAK -> OAK;
            case GILDED -> GILDED.get(PrayerProgression.litCandles(level, pos));
            case DARK -> DARK;
        };
    }

    private static List<Component> make(PrayerAltarBlock.Tier tier, int lit) {
        List<Component> lines = new ArrayList<>(2);
        lines.add(Component.translatable("jade.wildycraft.prayer_altar.multiplier",
                PrayerProgression.formatXp(PrayerProgression.altarMultiplier(tier, lit))).withStyle(ChatFormatting.GOLD));
        if (tier.candleBonus()) {
            boolean all = lit >= PrayerProgression.MAX_CANDLES;
            String key = all ? "jade.wildycraft.prayer_altar.candles_max" : "jade.wildycraft.prayer_altar.candles";
            lines.add(Component.translatable(key, lit, PrayerProgression.MAX_CANDLES)
                    .withStyle(all ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        if (tier.saveChance() > 0.0) {
            int percent = (int) Math.round(tier.saveChance() * 100.0);
            lines.add(Component.translatable("jade.wildycraft.prayer_altar.save_chance", percent)
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        return List.copyOf(lines);
    }
}
