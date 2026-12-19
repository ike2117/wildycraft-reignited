package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.menu.RsInventoryMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * 1.7.10 {@code GuiRSInventory}: the four Runescape slots beside the player model, the worn armor and the inventory. The
 * Runescape inventory key closes it again.
 */
public class RsInventoryScreen extends AbstractContainerScreen<RsInventoryMenu> {
    //? if >=26.1 {
    private static final Identifier TEXTURE = WildycraftMod.id("textures/gui/rs_inventory.png");
    private static final int LABEL_COLOR = 0xFF404040;
    private static final int TITLE_COLOR = 0xFFFFFFFF;
    //?} else {
    /*private static final ResourceLocation TEXTURE = WildycraftMod.id("textures/gui/rs_inventory.png");
    private static final int LABEL_COLOR = 0x404040;
    private static final int TITLE_COLOR = 0xFFFFFF;
    *///?}
    private static final String[] SLOT_LABELS = {"Amulet", "Shield", "Gloves", "Ring"};

    private float xMouse;
    private float yMouse;

    public RsInventoryScreen(RsInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.xMouse = mouseX;
        this.yMouse = mouseY;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, leftPos + 26, topPos + 8, leftPos + 75, topPos + 78,
                30, 0.0625F, xMouse, yMouse, minecraft.player);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, imageWidth / 2 - font.width(title) / 2, -9, TITLE_COLOR, false);
        for (int slot = 0; slot < SLOT_LABELS.length; slot++) {
            graphics.text(font, SLOT_LABELS[slot], 100, 12 + slot * 18, LABEL_COLOR, false);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (WildyKeyMappings.RS_INVENTORY.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
    //?} else {
    /*@Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        //? if <1.20.2 {
        /^renderBackground(graphics);
        ^///?}
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        this.xMouse = mouseX;
        this.yMouse = mouseY;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        //? if >=1.20.5 {
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, leftPos + 26, topPos + 8, leftPos + 75, topPos + 78,
                30, 0.0625F, xMouse, yMouse, minecraft.player);
        //?} else {
        /^InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, leftPos + 51, topPos + 75, 30,
                leftPos + 51 - xMouse, topPos + 75 - 50 - yMouse, minecraft.player);
        ^///?}
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, -9, TITLE_COLOR, false);
        for (int slot = 0; slot < SLOT_LABELS.length; slot++) {
            graphics.drawString(font, SLOT_LABELS[slot], 100, 12 + slot * 18, LABEL_COLOR, false);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (WildyKeyMappings.RS_INVENTORY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?}
}
