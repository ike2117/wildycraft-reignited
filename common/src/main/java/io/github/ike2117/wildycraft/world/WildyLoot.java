package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

public final class WildyLoot {
    private record Entry(Item item, int weight, int max) {}

    private static final Entry[] DUNGEON = {
            new Entry(Items.SADDLE, 10, 1), new Entry(Items.IRON_INGOT, 10, 4),
            new Entry(Items.BREAD, 10, 1), new Entry(Items.WHEAT, 10, 4),
            new Entry(Items.GUNPOWDER, 10, 4), new Entry(Items.STRING, 10, 4),
            new Entry(Items.BUCKET, 10, 1), new Entry(Items.GOLDEN_APPLE, 1, 1),
            new Entry(Items.REDSTONE, 10, 4), new Entry(Items.MUSIC_DISC_13, 4, 1),
            new Entry(Items.MUSIC_DISC_CAT, 4, 1), new Entry(Items.NAME_TAG, 10, 1),
            new Entry(Items.GOLDEN_HORSE_ARMOR, 2, 1), new Entry(Items.IRON_HORSE_ARMOR, 5, 1),
            new Entry(Items.DIAMOND_HORSE_ARMOR, 1, 1), new Entry(Items.ENCHANTED_BOOK, 1, 1)
    };

    public static ChestBlockEntity placeChest(Player player) {
        BlockPos pos = BlockPos.containing(player.getX(), Math.max(5, player.getY() - 1), player.getZ());
        if (!player.level().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState())) return null;
        return player.level().getBlockEntity(pos) instanceof ChestBlockEntity chest ? chest : null;
    }

    public static void fillDungeonChest(Container chest, RandomSource random) {
        RegistryAccess registries = chest instanceof ChestBlockEntity block && block.getLevel() != null
                ? block.getLevel().registryAccess() : null;
        fillDungeonChest(chest, random, registries);
    }

    /**
     * ChestGenHooks.DUNGEON_CHEST: eight weighted rolls into random slots. The registries enchant the book even where
     * the chest has no level yet, as in a chunk under generation.
     */
    public static void fillDungeonChest(Container chest, RandomSource random, RegistryAccess registries) {
        int total = 0;
        for (Entry entry : DUNGEON) total += entry.weight;
        for (int i = 0; i < 8; i++) {
            int roll = random.nextInt(total);
            for (Entry entry : DUNGEON) {
                roll -= entry.weight;
                if (roll >= 0) continue;
                ItemStack stack = new ItemStack(entry.item, 1 + random.nextInt(entry.max));
                if (entry.item == Items.ENCHANTED_BOOK) {
                    //? if >=1.21 {
                    if (registries != null) {
                        stack = net.minecraft.world.item.enchantment.EnchantmentHelper.enchantItem(random,
                                new ItemStack(Items.BOOK), 30, registries, java.util.Optional.empty());
                    }
                    //?} else {
                    /*stack = net.minecraft.world.item.enchantment.EnchantmentHelper.enchantItem(random,
                            new ItemStack(Items.BOOK), 30, true);
                    *///?}
                }
                chest.setItem(random.nextInt(chest.getContainerSize()), stack);
                break;
            }
        }
    }
}
