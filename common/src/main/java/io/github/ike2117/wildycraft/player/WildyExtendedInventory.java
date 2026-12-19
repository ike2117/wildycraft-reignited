package io.github.ike2117.wildycraft.player;

import io.github.ike2117.wildycraft.item.WildyAmuletItem;
import io.github.ike2117.wildycraft.item.WildyGlovesItem;
import io.github.ike2117.wildycraft.item.WildyRingItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 1.7.10 {@code InventoryExtendedRS}: the four Runescape equipment slots of a player. Unlike 1.7.10, which only checked
 * items in its GUI slots, the slot rules are enforced here too, so no code path can place an amulet in the ring slot.
 * The off-hand slot takes anything, as 1.7.10 {@code SlotShield} did. Every change marks the owning state dirty so it
 * is sent to the player and to everyone tracking them.
 */
public final class WildyExtendedInventory implements Container {
    public static final int SLOT_AMULET = 0;
    public static final int SLOT_SHIELD = 1;
    public static final int SLOT_GLOVES = 2;
    public static final int SLOT_RING = 3;
    public static final int SIZE = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final Runnable onChange;

    WildyExtendedInventory(Runnable onChange) {
        this.onChange = onChange;
    }

    /** Whether {@code stack} may be worn in {@code slot}. */
    public static boolean isValid(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_AMULET -> stack.getItem() instanceof WildyAmuletItem;
            case SLOT_SHIELD -> true;
            case SLOT_GLOVES -> stack.getItem() instanceof WildyGlovesItem;
            case SLOT_RING -> stack.getItem() instanceof WildyRingItem;
            default -> false;
        };
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < SIZE ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, count);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack removed = ContainerHelper.takeItem(items, slot);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) {
            return;
        }
        if (!stack.isEmpty() && !isValid(slot, stack)) {
            return;
        }
        int limit = Math.min(getMaxStackSize(), stack.getMaxStackSize());
        if (stack.getCount() > limit) {
            stack.setCount(limit);
        }
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isValid(slot, stack);
    }

    @Override
    public void setChanged() {
        onChange.run();
    }

    /** The extended inventory can be opened anywhere, like the player's own inventory. */
    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        items.replaceAll(stack -> ItemStack.EMPTY);
        setChanged();
    }
}
