package io.github.ike2117.wildycraft.client.prayer;

//? if <26.1 {
/*import com.mojang.blaze3d.systems.RenderSystem;
*///?}
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.1 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
import net.minecraft.network.chat.Component;

/**
 * The Prayer screens' drawing calls, one per kind of draw, so the screens read the same on every Minecraft version.
 * 26.1 draws through render pipelines with per-draw colors; 1.21.1 draws atlas sprites with a shader color; 1.20.1 has
 * no GUI sprite atlas, so it blits each PNG directly and does nine-slice scaling itself. Colors are ARGB ints.
 */
public final class PrayerGui {
    private static final int OPAQUE = -1;

    private PrayerGui() {
    }

    /** Draws a whole sprite at a size (nine-sliced if the sprite declares it). */
    public static void blit(GuiGraphicsExtractor graphics, PrayerSprite sprite, int x, int y, int width, int height) {
        blit(graphics, sprite, x, y, width, height, OPAQUE);
    }

    /** Draws a whole sprite at a size, tinted by an ARGB color (alpha fades it). */
    public static void blit(GuiGraphicsExtractor graphics, PrayerSprite sprite, int x, int y, int width, int height, int color) {
        //? if >=26.1 {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite.id(), x, y, width, height, color);
        //?} elif >=1.21 {
        /*setColor(graphics, color);
        graphics.blitSprite(sprite.id(), x, y, width, height);
        resetColor(graphics, color);
        *///?} else {
        /*setColor(graphics, color);
        if (sprite.border() > 0 && (width != sprite.width() || height != sprite.height())) {
            nineSlice(graphics, sprite, x, y, width, height);
        } else {
            graphics.blit(sprite.id(), x, y, width, height, 0.0F, 0.0F, sprite.width(), sprite.height(), sprite.width(),
                    sprite.height());
        }
        resetColor(graphics, color);
        *///?}
    }

    /** Draws the part of a sprite starting at (u, v), unscaled, tinted by an ARGB color. */
    public static void blitRegion(GuiGraphicsExtractor graphics, PrayerSprite sprite, int u, int v, int x, int y, int width,
            int height, int color) {
        //? if >=26.1 {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite.id(), sprite.width(), sprite.height(), u, v, x, y, width,
                height, color);
        //?} elif >=1.21 {
        /*setColor(graphics, color);
        graphics.blitSprite(sprite.id(), sprite.width(), sprite.height(), u, v, x, y, width, height);
        resetColor(graphics, color);
        *///?} else {
        /*setColor(graphics, color);
        graphics.blit(sprite.id(), x, y, u, v, width, height, sprite.width(), sprite.height());
        resetColor(graphics, color);
        *///?}
    }

    public static void text(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color, boolean shadow) {
        //? if >=26.1 {
        graphics.text(font, text, x, y, color, shadow);
        //?} else {
        /*graphics.drawString(font, text, x, y, color, shadow);
        *///?}
    }

    public static void text(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color, boolean shadow) {
        //? if >=26.1 {
        graphics.text(font, text, x, y, color, shadow);
        //?} else {
        /*graphics.drawString(font, text, x, y, color, shadow);
        *///?}
    }

    /**
     * Shows a multi-line tooltip at the mouse. From 26.1 it is queued for the end of the frame; before that it draws at
     * once, so callers draw tooltips last.
     */
    public static void tooltip(GuiGraphicsExtractor graphics, Font font, List<Component> lines, int mouseX, int mouseY) {
        //? if >=26.1 {
        graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        //?} else {
        /*graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        *///?}
    }

    public static void tooltip(GuiGraphicsExtractor graphics, Font font, Component line, int mouseX, int mouseY) {
        //? if >=26.1 {
        graphics.setTooltipForNextFrame(font, line, mouseX, mouseY);
        //?} else {
        /*graphics.renderTooltip(font, line, mouseX, mouseY);
        *///?}
    }

    /** White with the given opacity (0-1), as vanilla's ARGB.white. */
    public static int white(float alpha) {
        return color(channel(alpha), 0xFFFFFF);
    }

    /** An RGB color with an 8-bit alpha. */
    public static int color(int alpha, int rgb) {
        return (alpha & 0xFF) << 24 | rgb & 0xFFFFFF;
    }

    /** Per-channel linear blend of two RGB colors; t=0 gives {@code from}. */
    public static int lerpRgb(float t, int from, int to) {
        int r = lerpChannel(t, from >> 16 & 0xFF, to >> 16 & 0xFF);
        int g = lerpChannel(t, from >> 8 & 0xFF, to >> 8 & 0xFF);
        int b = lerpChannel(t, from & 0xFF, to & 0xFF);
        return r << 16 | g << 8 | b;
    }

    private static int lerpChannel(float t, int from, int to) {
        return from + (int) (t * (to - from));
    }

    private static int channel(float value) {
        return (int) Math.floor(Math.max(0.0F, Math.min(1.0F, value)) * 255.0F);
    }
    //? if <26.1 {

    /*/^* Applies an ARGB tint as the shader color; opaque white leaves state untouched. ^/
    private static void setColor(GuiGraphicsExtractor graphics, int color) {
        if (color == OPAQUE) {
            return;
        }
        RenderSystem.enableBlend();
        graphics.setColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F,
                (color >>> 24) / 255.0F);
    }

    private static void resetColor(GuiGraphicsExtractor graphics, int color) {
        if (color != OPAQUE) {
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
    *///?}
    //? if <1.21 {

    /*/^*
     * Nine-slice scaling for 1.20.1, which only reads the .mcmeta scaling from 1.20.2: corners stay put, edges and the
     * middle stretch.
     ^/
    private static void nineSlice(GuiGraphicsExtractor graphics, PrayerSprite sprite, int x, int y, int width, int height) {
        int border = sprite.border();
        for (int row = 0; row < 3; row++) {
            int dy = sliceStart(row, border, height);
            int dh = sliceSize(row, border, height);
            int v = sliceStart(row, border, sprite.height());
            int vh = sliceSize(row, border, sprite.height());
            for (int col = 0; col < 3; col++) {
                graphics.blit(sprite.id(), x + sliceStart(col, border, width), y + dy, sliceSize(col, border, width), dh,
                        sliceStart(col, border, sprite.width()), v, sliceSize(col, border, sprite.width()), vh,
                        sprite.width(), sprite.height());
            }
        }
    }

    /^* Offset of slice 0 (first border), 1 (middle) or 2 (last border) along a length. ^/
    private static int sliceStart(int slice, int border, int length) {
        return slice == 0 ? 0 : slice == 1 ? border : length - border;
    }

    private static int sliceSize(int slice, int border, int length) {
        return slice == 1 ? Math.max(0, length - 2 * border) : border;
    }
    *///?}
}
