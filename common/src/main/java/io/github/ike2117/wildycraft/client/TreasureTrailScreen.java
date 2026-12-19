package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.item.TreasureTrailItem;
import io.github.ike2117.wildycraft.menu.TreasureTrailMenu;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class TreasureTrailScreen extends AbstractContainerScreen<TreasureTrailMenu> {
    public TreasureTrailScreen(TreasureTrailMenu menu, Inventory inventory, Component title) {
        //? if >=26.1 {
        super(menu, inventory, title, 176, 166);
        //?} else {
        /*super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        *///?}
    }

    private ItemStack activeScroll() {
        if (minecraft != null && minecraft.player != null) {
            ItemStack main = minecraft.player.getMainHandItem();
            if (main.is(ModItems.CLUE_SCROLL.get())) return main;
            ItemStack off = minecraft.player.getOffhandItem();
            if (off.is(ModItems.CLUE_SCROLL.get())) return off;
        }
        return menu.scroll;
    }

    //? if >=26.1 {
    @Override
    public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int x, int y, float tick) {
        super.extractBackground(graphics, x, y, tick);
        // 1.7.10 drawTexturedModalRect mapped 176x166 over a 256x256 UV space, expanding the parchment to fill the GUI.
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, WildycraftMod.id("textures/gui/treasure_trail.png"),
                leftPos, topPos, 0F, 0F, 176, 166, 256, 256);
    }

    @Override
    protected void extractLabels(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int x, int y) {
        graphics.text(font, title, (imageWidth - font.width(title)) / 2, 10, 0xFF404040, false);
        int row = 66;
        for (var line : font.split(Component.literal(TreasureTrailItem.clue(activeScroll())), 140)) {
            graphics.text(font, line, (imageWidth - font.width(line)) / 2, row, 0xFF302010, false);
            row += 11;
        }
    }
    //?} else {
    /*@Override
    protected void renderBg(net.minecraft.client.gui.GuiGraphics graphics, float tick, int x, int y) {
        graphics.blit(WildycraftMod.id("textures/gui/treasure_trail.png"), leftPos, topPos, 0, 0, 176, 166);
    }

    @Override
    protected void renderLabels(net.minecraft.client.gui.GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 10, 0x404040, false);
        int row = 66;
        for (var line : font.split(Component.literal(TreasureTrailItem.clue(activeScroll())), 140)) {
            graphics.drawString(font, line, (imageWidth - font.width(line)) / 2, row, 0x302010, false);
            row += 11;
        }
    }
    *///?}
}
