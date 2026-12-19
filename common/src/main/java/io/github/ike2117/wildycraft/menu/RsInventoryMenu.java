package io.github.ike2117.wildycraft.menu;

import io.github.ike2117.wildycraft.combat.AccessoryCombatHandler;
import io.github.ike2117.wildycraft.item.WildyAmuletItem;
import io.github.ike2117.wildycraft.item.WildyGlovesItem;
import io.github.ike2117.wildycraft.item.WildyRingItem;
import io.github.ike2117.wildycraft.item.WildyShieldItem;
import io.github.ike2117.wildycraft.player.WildyExtendedInventory;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
//?}
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
*///?}
//? if <1.20.5 {
/*import net.minecraft.world.entity.Mob;
*///?}

/**
 * 1.7.10 {@code ContainerRSPlayer}: the Runescape inventory screen's menu, with the four Runescape slots, the worn armor
 * and the player's inventory. The server checks every placement, in the slots and in {@link WildyExtendedInventory}.
 */
public class RsInventoryMenu extends AbstractContainerMenu {
    public static final Component TITLE = Component.translatable("container.wildycraft.rs_inventory");

    public static final int ARMOR_START = WildyExtendedInventory.SIZE;
    public static final int INV_START = ARMOR_START + 4;
    public static final int HOTBAR_START = INV_START + 27;
    public static final int END = HOTBAR_START + 9;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final Player player;

    public RsInventoryMenu(int containerId, Inventory inventory) {
        super(ModMenus.RS_INVENTORY.get(), containerId);
        this.player = inventory.player;
        WildyExtendedInventory worn = WildyPlayerState.of(player).inventory();
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            addSlot(new AccessorySlot(worn, slot, 81, 8 + slot * 18));
        }
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            addSlot(new WornArmorSlot(inventory, player, ARMOR_SLOTS[i], 39 - i, 8, 8 + i * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return this.player == player && player.isAlive() && !player.isRemoved();
    }

    /**
     * Shift-click: worn items go to the inventory; jewelry, shields, swords, gloves and armor go to their slot, and
     * anything else between the inventory and the hotbar. 1.7.10 only moved items to the first hotbar slot.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size() || !slots.get(index).mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < INV_START) {
            if (!moveItemStackTo(stack, INV_START, END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else {
            int target = wornSlotFor(stack);
            if (target >= 0) {
                if (!moveItemStackTo(stack, target, target + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < HOTBAR_START) {
                if (!moveItemStackTo(stack, HOTBAR_START, END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, INV_START, HOTBAR_START, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    /** The menu slot a shift-click moves {@code stack} to from the inventory, or -1 for none. */
    private int wornSlotFor(ItemStack stack) {
        if (stack.getItem() instanceof WildyAmuletItem) {
            return WildyExtendedInventory.SLOT_AMULET;
        } else if (stack.getItem() instanceof WildyShieldItem || AccessoryCombatHandler.isSword(stack)) {
            return WildyExtendedInventory.SLOT_SHIELD;
        } else if (stack.getItem() instanceof WildyGlovesItem) {
            return WildyExtendedInventory.SLOT_GLOVES;
        } else if (stack.getItem() instanceof WildyRingItem) {
            return WildyExtendedInventory.SLOT_RING;
        }
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            if (slots.get(ARMOR_START + i).mayPlace(stack)) {
                return ARMOR_START + i;
            }
        }
        return -1;
    }

    /** One of the four Runescape slots ({@code SlotAmulet}, {@code SlotShield} and the like). */
    static final class AccessorySlot extends Slot {
        AccessorySlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return container.canPlaceItem(getContainerSlot(), stack);
        }
    }

    /** The vanilla armor slot, whose class is not public. */
    static final class WornArmorSlot extends Slot {
        private final Player owner;
        private final EquipmentSlot equipmentSlot;

        WornArmorSlot(Inventory inventory, Player owner, EquipmentSlot equipmentSlot, int slot, int x, int y) {
            super(inventory, slot, x, y);
            this.owner = owner;
            this.equipmentSlot = equipmentSlot;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            //? if >=26.1 {
            return owner.isEquippableInSlot(stack, equipmentSlot);
            //?} elif >=1.20.5 {
            /*return owner.getEquipmentSlotForItem(stack) == equipmentSlot;
            *///?} else {
            /*return Mob.getEquipmentSlotForItem(stack) == equipmentSlot;
            *///?}
        }

        @Override
        public boolean mayPickup(Player player) {
            ItemStack stack = getItem();
            if (!stack.isEmpty() && !player.isCreative() && hasBindingCurse(stack)) {
                return false;
            }
            return super.mayPickup(player);
        }

        //? if >=1.21.11 {
        @Override
        public Identifier getNoItemIcon() {
            return switch (equipmentSlot) {
                case HEAD -> InventoryMenu.EMPTY_ARMOR_SLOT_HELMET;
                case CHEST -> InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE;
                case LEGS -> InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS;
                default -> InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS;
            };
        }
        //?} else {
        /*@Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, switch (equipmentSlot) {
                case HEAD -> InventoryMenu.EMPTY_ARMOR_SLOT_HELMET;
                case CHEST -> InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE;
                case LEGS -> InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS;
                default -> InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS;
            });
        }
        *///?}

        private static boolean hasBindingCurse(ItemStack stack) {
            //? if >=1.20.5 {
            return EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
            //?} else {
            /*return EnchantmentHelper.hasBindingCurse(stack);
            *///?}
        }
    }
}
