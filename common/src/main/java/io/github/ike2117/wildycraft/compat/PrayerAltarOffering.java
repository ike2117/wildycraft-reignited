package io.github.ike2117.wildycraft.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerPotions;
import io.github.ike2117.wildycraft.prayer.PrayerProgression;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What one offering gives at each altar, for recipe viewers such as JEI. The text is made once per offering, so drawing
 * it makes nothing new per frame.
 */
public record PrayerAltarOffering(ItemStack offering, double baseXp, boolean buryable, Component baseLine,
        Component oakXp, Component gildedXp, Component darkXp) {
    private static final int MAX_ENTRIES = 512;
    /** Far more items than any modpack has. */
    private static final int MAX_SCANNED_ITEMS = 1 << 18;

    public static PrayerAltarOffering of(ItemStack offering, double baseXp, boolean buryable) {
        Component baseLine = Component.translatable(
                buryable ? "jei.wildycraft.offering.bury" : "jei.wildycraft.offering.altar_only",
                PrayerProgression.formatXp(baseXp));
        Component gilded = Component.translatable("jei.wildycraft.offering.xp_range",
                PrayerProgression.formatXp(baseXp * PrayerAltarBlock.Tier.GILDED.multiplier()),
                PrayerProgression.formatXp(baseXp * maxGildedMultiplier()));
        return new PrayerAltarOffering(offering, baseXp, buryable, baseLine,
                xp(baseXp * PrayerAltarBlock.Tier.OAK.multiplier()), gilded,
                xp(baseXp * PrayerAltarBlock.Tier.DARK.multiplier()));
    }

    private static Component xp(double xp) {
        return Component.translatable("jei.wildycraft.offering.xp", PrayerProgression.formatXp(xp));
    }

    private static double maxGildedMultiplier() {
        return PrayerProgression.altarMultiplier(PrayerAltarBlock.Tier.GILDED, PrayerProgression.MAX_CANDLES);
    }

    /** The name and multiplier of the wooden altars. */
    public static Component oakLabel() {
        return Component.translatable("jei.wildycraft.offering.oak",
                PrayerProgression.formatXp(PrayerAltarBlock.Tier.OAK.multiplier()));
    }

    /** The name of the Gilded altar, and its multiplier without and with all candles. */
    public static Component gildedLabel() {
        return Component.translatable("jei.wildycraft.offering.gilded",
                PrayerProgression.formatXp(PrayerAltarBlock.Tier.GILDED.multiplier()),
                PrayerProgression.formatXp(maxGildedMultiplier()));
    }

    /** The name, multiplier and save chance of the Dark altar. */
    public static Component darkLabel() {
        return Component.translatable("jei.wildycraft.offering.dark",
                PrayerProgression.formatXp(PrayerAltarBlock.Tier.DARK.multiplier()),
                Math.round(PrayerAltarBlock.Tier.DARK.saveChance() * 100.0));
    }

    /** All items currently tagged in {@code #wildycraft:prayer_offerings}, sorted by base XP ascending. */
    public static List<PrayerAltarOffering> collectOfferings() {
        Set<Item> seen = new LinkedHashSet<>();
        List<PrayerAltarOffering> entries = new ArrayList<>();
        int count = 0;
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(PrayerContent.PRAYER_OFFERINGS)) {
            if (count++ >= MAX_ENTRIES) {
                WildycraftMod.LOGGER.warn("More than {} Prayer offerings; recipe viewers show only the first ones", MAX_ENTRIES);
                break;
            }
            Item item = holder.value();
            if (item == Items.AIR || !seen.add(item)) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            entries.add(of(stack, PrayerProgression.offeringXp(stack), stack.is(PrayerContent.PRAYER_BONES)));
        }
        entries.sort(Comparator.comparingDouble(PrayerAltarOffering::baseXp)
                .thenComparing(entry -> BuiltInRegistries.ITEM.getKey(entry.offering().getItem()).toString()));
        return List.copyOf(entries);
    }

    /**
     * Every registered Prayer Altar item, with the three main tiers first and modded wood altars included. Goes through
     * all items of the game, so keep the result.
     */
    public static List<ItemStack> collectAltars() {
        return altarItems(BuiltInRegistries.ITEM, MAX_SCANNED_ITEMS).stream().map(ItemStack::new).toList();
    }

    /** The main altars and those among the first {@code maxScanned} of {@code items}. */
    public static List<Item> altarItems(Iterable<Item> items, int maxScanned) {
        Set<Item> altars = new LinkedHashSet<>();
        altars.add(PrayerContent.gildedAltar());
        altars.add(PrayerContent.oakAltar());
        altars.add(PrayerContent.darkAltar());
        int scanned = 0;
        for (Item item : items) {
            if (scanned++ >= maxScanned || altars.size() >= MAX_ENTRIES) {
                WildycraftMod.LOGGER.warn("Stopped looking for Prayer Altars after {} items with {} found", scanned - 1,
                        altars.size());
                break;
            }
            if (item instanceof BlockItem block && block.getBlock() instanceof PrayerAltarBlock) {
                altars.add(item);
            }
        }
        return List.copyOf(altars);
    }

    /** All 12 dose variants of WildyCraft's Prayer potions, ordered by kind and highest dose first. */
    public static List<ItemStack> collectPotions() {
        List<ItemStack> stacks = new ArrayList<>(PrayerPotions.Kind.values().length * PrayerPotions.DOSES);
        for (PrayerPotions.Kind kind : PrayerPotions.Kind.values()) {
            for (int doses = PrayerPotions.DOSES; doses >= 1; doses--) {
                stacks.add(new ItemStack(PrayerPotions.item(kind, doses)));
            }
        }
        return List.copyOf(stacks);
    }
}
