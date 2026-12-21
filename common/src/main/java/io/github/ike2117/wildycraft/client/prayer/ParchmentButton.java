package io.github.ike2117.wildycraft.client.prayer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=26.1 {
import net.minecraft.client.input.InputWithModifiers;
//?}
import net.minecraft.network.chat.Component;

/** A teal-and-gold button that matches the prayer book's parchment. */
public final class ParchmentButton extends AbstractButton {
    private static final int TEXT = 0xFFFDF3D7;
    private static final int TEXT_DISABLED = 0xFF8A8270;

    private final Runnable onPress;

    public ParchmentButton(int x, int y, int width, int height, Component message, Runnable onPress) {
        super(x, y, width, height, message);
        this.onPress = onPress;
    }

    //? if >=26.1 {
    @Override
    public void onPress(InputWithModifiers input) {
        onPress.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        draw(graphics);
    }
    //?} else {
    /*@Override
    public void onPress() {
        onPress.run();
    }

    @Override
    protected void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        draw(graphics);
    }
    *///?}

    private void draw(GuiGraphicsExtractor graphics) {
        PrayerGui.blit(graphics, !active ? PrayerSprites.BUTTON_DISABLED
                : isHoveredOrFocused() ? PrayerSprites.BUTTON_HIGHLIGHTED : PrayerSprites.BUTTON, getX(), getY(), getWidth(), getHeight());
        Minecraft mc = Minecraft.getInstance();
        int textWidth = mc.font.width(getMessage());
        PrayerGui.text(graphics, mc.font, getMessage(), getX() + (getWidth() - textWidth) / 2, getY() + (getHeight() - 8) / 2,
                active ? TEXT : TEXT_DISABLED, active);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
