package io.github.ike2117.wildycraft.menu;

import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public final class TreasureTrailMenu extends AbstractContainerMenu {
    public final ItemStack scroll;

    public TreasureTrailMenu(int id, Inventory inventory) {
        super(ModMenus.TREASURE_TRAIL.get(), id);
        Player player = inventory.player;
        scroll = player.getMainHandItem().is(ModItems.CLUE_SCROLL.get()) ? player.getMainHandItem() : player.getOffhandItem();
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isHolding(ModItems.CLUE_SCROLL.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
