package io.github.ike2117.wildycraft.prayer;

//? if >=1.21 && <26.1 {
/*import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.trading.ItemCost;
*///?}
//? if <26.1 {
/*import io.github.ike2117.wildycraft.WildycraftMod;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.MerchantOffer;
*///?}

/**
 * What a Monk buys and sells before 26.1. From then on the same trades are data: {@code data/wildycraft/villager_trade/monk} in
 * {@code common/versions/26.1.2}. Change both; the test {@code prayer.monk_trades} compares each with one list.
 */
public final class MonkTrades {
    private MonkTrades() {
    }
    //? if <26.1 {

    /*private static final int LEVELS = 5;
    /^* By how much demand and reputation move a price. ^/
    private static final float STEADY = 0.05F;
    private static final float LIVELY = 0.2F;
    private static final int BOOK_PRICE = 28;
    private static final int BOOK_USES = 12;
    private static final int BOOK_XP = 30;

    /^* Adds the Monk's trades to those of its five levels. Levels that other mods add stay as they are. ^/
    public static void addTo(Int2ObjectMap<List<ItemListing>> trades) {
        for (int level = 1; level <= LEVELS; level++) {
            List<ItemListing> listings = trades.get(level);
            if (listings == null) {
                WildycraftMod.LOGGER.error("A Monk has no trades at level {}, as there is no such level", level);
                continue;
            }
            listings.addAll(ofLevel(level));
        }
    }

    /^* The two trades of a level from 1 to 5. A villager always offers both. ^/
    private static List<ItemListing> ofLevel(int level) {
        return switch (level) {
            case 1 -> List.of(buys(Items.CHARCOAL, 16, 16, 2), sells(potion(PrayerPotions.Kind.PRAYER), 2, 12, 1));
            case 2 -> List.of(buys(Items.HONEYCOMB, 8, 12, 10), sells(PrayerContent.BIG_BONES.get(), 3, 12, 5));
            case 3 -> List.of(buys(Items.AMETHYST_SHARD, 8, 12, 20), sells(potion(PrayerPotions.Kind.PRAYER), 2, 12, 10));
            case 4 -> List.of(buys(Items.GLOW_INK_SAC, 4, 12, 30), sells(PrayerContent.ENDER_BONES.get(), 8, 8, 15));
            case 5 -> List.of(MonkTrades::devotionBook, sells(potion(PrayerPotions.Kind.REGENERATION), 6, 6, 30));
            default -> throw new IllegalArgumentException("Villagers have levels 1 to 5, not " + level);
        };
    }

    /^* A full one. One at a time, as potions do not stack: a larger result would be lost in part by a shift-click, or make a stack that must not be. ^/
    private static Item potion(PrayerPotions.Kind kind) {
        return PrayerPotions.item(kind, PrayerPotions.DOSES);
    }

    /^* The Monk gives one emerald for so many of an item. ^/
    private static ItemListing buys(Item item, int count, int uses, int xp) {
        return (villager, random) -> offer(item, count, new ItemStack(Items.EMERALD), uses, xp);
    }

    /^* The Monk gives one of an item for so many emeralds. ^/
    private static ItemListing sells(Item item, int emeralds, int uses, int xp) {
        return (villager, random) -> offer(Items.EMERALD, emeralds, new ItemStack(item), uses, xp);
    }
    *///?}
    //? if >=1.21 && <26.1 {

    /*private static MerchantOffer offer(Item cost, int count, ItemStack result, int uses, int xp) {
        return new MerchantOffer(new ItemCost(cost, count), result, uses, xp, STEADY);
    }

    /^* Devotion III for emeralds and a book. Only the first cost, the emeralds, ever changes. None if a data pack has removed the enchantment. ^/
    private static MerchantOffer devotionBook(Entity villager, RandomSource random) {
        Optional<Holder.Reference<Enchantment>> devotion = villager.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(PrayerBonus.DEVOTION);
        if (devotion.isEmpty()) {
            WildycraftMod.LOGGER.error("A Monk has no Devotion book to sell, as there is no enchantment {}", PrayerBonus.DEVOTION.location());
            return null;
        }
        ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(devotion.get(), PrayerBonus.DEVOTION_MAX_LEVEL));
        return new MerchantOffer(new ItemCost(Items.EMERALD, BOOK_PRICE), Optional.of(new ItemCost(Items.BOOK)), book, BOOK_USES, BOOK_XP, LIVELY);
    }
    *///?}
    //? if <1.21 {

    /*private static MerchantOffer offer(Item cost, int count, ItemStack result, int uses, int xp) {
        return new MerchantOffer(new ItemStack(cost, count), result, uses, xp, STEADY);
    }

    /^* Devotion III for emeralds and a book. Only the first cost, the emeralds, ever changes. ^/
    private static MerchantOffer devotionBook(Entity villager, RandomSource random) {
        Enchantment devotion = PrayerBonus.DEVOTION.get();
        ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(devotion, PrayerBonus.DEVOTION_MAX_LEVEL));
        return new MerchantOffer(new ItemStack(Items.EMERALD, BOOK_PRICE), new ItemStack(Items.BOOK), book, BOOK_USES, BOOK_XP, LIVELY);
    }
    *///?}
}
