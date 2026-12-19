package io.github.ike2117.wildycraft.world.structure;

import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.world.WildyLoot;
import java.util.Random;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** The chest contents the 1.7.10 Gielinor structures generate, by the loot kind stored in the .wstruct files. */
public final class StructureLoot {
    /** bkf3: dungeon loot and a 1 in 5 Dragon Hoe. */
    public static final int BLACK_KNIGHTS = 1;
    /** DarkWizardsTower: dungeon loot, a 1 in 3 Ice Staff and 10 or 20 Water Runes. */
    public static final int DARK_WIZARDS_STAFF = 2;
    /** DarkWizardsTower: dungeon loot and up to 2 Ender Pearls. */
    public static final int DARK_WIZARDS_PEARLS = 3;
    /** Pyramid: dungeon loot and 4 diamonds. */
    public static final int PYRAMID_DUNGEON_DIAMONDS = 4;
    /** Pyramid: 4 diamonds. */
    public static final int PYRAMID_DIAMONDS = 5;
    /** Pyramid: 10 Spinach Rolls and a Blood Staff. */
    public static final int PYRAMID_SPINACH_BLOOD_STAFF = 6;
    public static final int PYRAMID_RING_OF_WEALTH = 7;
    public static final int PYRAMID_SAPPHIRE = 8;
    public static final int PYRAMID_RUBY = 9;
    /** WorldGenHandler's Wilderness ruins: dungeon loot and a 1 in 5 Adamant Platebody. */
    public static final int RUINS = 20;
    /** FremSeerHouse upstairs: dungeon loot, a Freeze Staff, a 1 in 3 Ice Battlestaff and 30 or 60 Water Runes. */
    public static final int SEER_UPSTAIRS = 21;
    /** FremSeerHouse trapped chest: dungeon loot and a 1 in 3 Dragon Pickaxe. */
    public static final int SEER_TRAPPED = 22;

    private StructureLoot() {
    }

    /** Fills a chest in upstream's order of random calls. */
    public static void fill(Container chest, int kind, Random rand, RegistryAccess registries) {
        RandomSource random = RandomSource.create(rand.nextLong());
        switch (kind) {
            case BLACK_KNIGHTS -> {
                dungeon(chest, random, registries);
                if (random.nextInt(5) == 0) put(chest, random, ModItems.DRAGON_HOE.get(), 1);
            }
            case DARK_WIZARDS_STAFF -> {
                dungeon(chest, random, registries);
                int poss = random.nextInt(3);
                if (poss == 2) put(chest, random, ModItems.ICE_STAFF.get(), 1);
                if (poss > 0) put(chest, random, ModItems.WATER_RUNE.get(), 10 * poss);
            }
            case DARK_WIZARDS_PEARLS -> {
                dungeon(chest, random, registries);
                int poss = random.nextInt(3);
                if (poss > 0) put(chest, random, Items.ENDER_PEARL, poss);
            }
            case PYRAMID_DUNGEON_DIAMONDS -> {
                dungeon(chest, random, registries);
                put(chest, random, Items.DIAMOND, 4);
            }
            case PYRAMID_DIAMONDS -> put(chest, random, Items.DIAMOND, 4);
            case PYRAMID_SPINACH_BLOOD_STAFF -> {
                put(chest, random, ModItems.SPINACH_ROLL.get(), 10);
                put(chest, random, ModItems.BLOOD_STAFF.get(), 1);
            }
            case PYRAMID_RING_OF_WEALTH -> put(chest, random, ModItems.RING_OF_WEALTH.get(), 1);
            case PYRAMID_SAPPHIRE -> put(chest, random, ModItems.SAPPHIRE.get(), 1);
            case PYRAMID_RUBY -> put(chest, random, ModItems.RUBY.get(), 1);
            case RUINS -> {
                dungeon(chest, random, registries);
                if (random.nextInt(5) == 0) put(chest, random, ModItems.ADAMANT_PLATEBODY.get(), 1);
            }
            case SEER_UPSTAIRS -> {
                dungeon(chest, random, registries);
                int poss = random.nextInt(3);
                if (poss == 2) put(chest, random, ModItems.ICE_BATTLESTAFF.get(), 1);
                put(chest, random, ModItems.FREEZE_STAFF.get(), 1);
                if (poss > 0) put(chest, random, ModItems.WATER_RUNE.get(), 30 * poss);
            }
            case SEER_TRAPPED -> {
                dungeon(chest, random, registries);
                if (random.nextInt(3) == 0) put(chest, random, ModItems.DRAGON_PICKAXE.get(), 1);
            }
            default -> throw new IllegalArgumentException("unknown structure loot " + kind);
        }
    }

    private static void dungeon(Container chest, RandomSource random, RegistryAccess registries) {
        WildyLoot.fillDungeonChest(chest, random, registries);
    }

    private static void put(Container chest, RandomSource random, ItemLike item, int count) {
        Item asItem = item.asItem();
        chest.setItem(random.nextInt(chest.getContainerSize()), new ItemStack(asItem, count));
    }
}
