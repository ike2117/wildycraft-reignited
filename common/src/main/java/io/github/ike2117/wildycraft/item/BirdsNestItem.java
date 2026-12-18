package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
//? if >=1.21.2 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
*///?}

/**
 * The Bird's Nest ({@code BirdsNest}), dropped by Magic Leaves. Using it rolls one reward. The nest is used up only when
 * the whole reward fits in the inventory; otherwise nothing is given and the nest stays. Creative players keep it.
 */
public class BirdsNestItem extends Item {
    public BirdsNestItem(Properties properties) {
        super(properties);
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            open(player, player.getItemInHand(hand));
        }
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack nest = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            open(player, nest);
        }
        return InteractionResultHolder.sidedSuccess(nest, level.isClientSide());
    }
    *///?}

    private static void open(Player player, ItemStack nest) {
        ItemStack reward = rollReward(player.getRandom());
        boolean creative = player.getAbilities().instabuild;
        if (!creative && room(player.getInventory(), reward) < reward.getCount()) {
            return;
        }
        if (!player.getInventory().add(reward) && !reward.isEmpty()) {
            // Not expected after the room check; never lose the rest.
            player.drop(reward, false);
        }
        if (!creative) {
            nest.shrink(1);
        }
        player.containerMenu.broadcastChanges();
    }

    /** BirdsNest.onItemRightClick: one roll of 100. */
    static ItemStack rollReward(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 15) {
            return stack(Items.EGG, random.nextInt(4) + 1);
        } else if (roll < 30) {
            return stack(Items.WHEAT_SEEDS, random.nextInt(2) + 1);
        } else if (roll < 50) {
            return stack(Items.PUMPKIN_SEEDS, random.nextInt(2) + 1);
        } else if (roll < 70) {
            return stack(Items.MELON_SEEDS, random.nextInt(2) + 1);
        } else if (roll < 82) {
            return stack(Items.GOLD_NUGGET, random.nextInt(6) + 1);
        } else if (roll < 89) {
            return stack(ModItems.SAPPHIRE_RING.get(), 1);
        } else if (roll < 97) {
            return stack(Items.GOLDEN_APPLE, 1);
        }
        return stack(ModItems.DIAMOND_RING.get(), 1);
    }

    private static ItemStack stack(ItemLike item, int count) {
        return new ItemStack(item, count);
    }

    /**
     * How many of the reward {@link Inventory#add} can store: free main inventory slots, and partial stacks of the same
     * item in the main inventory or the offhand.
     */
    private static int room(Inventory inventory, ItemStack reward) {
        int room = 0;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            room += room(inventory, inventory.getItem(slot), reward, true);
        }
        return room + room(inventory, inventory.getItem(Inventory.SLOT_OFFHAND), reward, false);
    }

    private static int room(Inventory inventory, ItemStack slot, ItemStack reward, boolean emptyCounts) {
        int limit = Math.min(inventory.getMaxStackSize(), reward.getMaxStackSize());
        if (slot.isEmpty()) {
            return emptyCounts ? limit : 0;
        }
        //? if >=1.20.5 {
        boolean same = ItemStack.isSameItemSameComponents(slot, reward);
        //?} else {
        /*boolean same = ItemStack.isSameItemSameTags(slot, reward);
        *///?}
        return same ? Math.max(0, Math.min(limit, slot.getMaxStackSize()) - slot.getCount()) : 0;
    }
}
