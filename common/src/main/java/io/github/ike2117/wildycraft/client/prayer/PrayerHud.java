package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerRules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The contextual Prayer orb beside the hotbar. It shows while prayers are active and briefly after any change, then
 * fades out (even when points are not full). Low points pulse red; running dry flashes a warning. One instance lives
 * for the client session, so its fade state is not static.
 */
public final class PrayerHud {
    public static final int SIZE = 22;
    private static final int LINGER_TICKS = 60;
    private static final int DEPLETED_FLASH_TICKS = 50;
    /** Default orb position: right of the hotbar, in vanilla's spot for the right-side offhand slot/attack indicator. */
    private static final int HOTBAR_OFFSET_X = 97;
    /** Extra shift past vanilla's right-side offhand slot (shown for left-handed players holding an offhand item). */
    private static final int OFFHAND_SLOT_SHIFT = 29;
    /** Extra shift past vanilla's hotbar attack indicator (shown on the right for right-handed players). */
    private static final int ATTACK_INDICATOR_SHIFT = 22;
    private static final float FADE_IN = 0.25F;
    private static final float FADE_OUT = 0.06F;
    private static final String[] NUMBERS = new String[PrayerRules.MAX_LEVEL + 1];

    static {
        for (int i = 0; i < NUMBERS.length; i++) {
            NUMBERS[i] = Integer.toString(i);
        }
    }

    private float alpha;
    private float previousAlpha;
    private int linger;
    private int depletedFlash;
    private int lastPoints = -1;
    private boolean lastActive;
    private int lastPreset = -1;
    private int ticks;

    /** Client tick: tracks changes and moves the fade. */
    public void clientTick(Minecraft mc) {
        ticks++;
        previousAlpha = alpha;
        PrayerData data = ClientPrayer.data(mc);
        if (data == null || !data.bookEquipped()) {
            alpha = Math.max(0.0F, alpha - FADE_IN);
            linger = 0;
            depletedFlash = 0;
            lastPoints = -1;
            return;
        }
        if (data.points() != lastPoints || data.active() != lastActive || data.selectedPreset() != lastPreset) {
            if (lastPoints > 0 && data.points() == 0) {
                depletedFlash = DEPLETED_FLASH_TICKS;
            }
            linger = LINGER_TICKS;
            lastPoints = data.points();
            lastActive = data.active();
            lastPreset = data.selectedPreset();
        }
        linger = Math.max(0, linger - 1);
        depletedFlash = Math.max(0, depletedFlash - 1);
        boolean visible = data.active() || linger > 0 || depletedFlash > 0;
        alpha = visible ? Math.min(1.0F, alpha + FADE_IN) : Math.max(0.0F, alpha - FADE_OUT);
    }

    /** Marks a user interaction (orb, key) so the HUD shows even if nothing else changed. */
    public void poke() {
        linger = LINGER_TICKS;
    }

    public float alpha() {
        return alpha;
    }

    /** HUD render callback. Allocation-free: cached strings and sprite ids only. */
    public void renderHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        float shown = Mth.lerp(deltaTracker.getGameTimeDeltaPartialTick(false), previousAlpha, alpha);
        PrayerData data = ClientPrayer.data(mc);
        if (shown <= 0.02F || data == null || mc.options.hideGui) {
            return;
        }
        int x = graphics.guiWidth() / 2 + HOTBAR_OFFSET_X + hotbarShift(mc);
        int y = graphics.guiHeight() - SIZE - 1;
        drawOrb(graphics, data, x, y, shown, ticks + deltaTracker.getGameTimeDeltaPartialTick(false));
        drawText(graphics, mc.font, data, x, y, shown);
    }

    /** Moves the orb clear of whatever vanilla draws right of the hotbar for the current hand and indicator settings. */
    private static int hotbarShift(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return 0;
        }
        if (player.getMainArm() == HumanoidArm.LEFT) {
            return player.getOffhandItem().isEmpty() ? 0 : OFFHAND_SLOT_SHIFT;
        }
        return mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR ? ATTACK_INDICATOR_SHIFT : 0;
    }

    /** Draws an orb with its fill, star and warnings at a position; shared with the inventory orb. */
    public static void drawOrb(GuiGraphicsExtractor graphics, PrayerData data, int x, int y, float alpha, float time) {
        boolean low = data.active() && isLow(data);
        boolean empty = data.points() <= 0;
        float pulse = low || empty ? 0.65F + 0.35F * Mth.sin(time * 0.35F) : 1.0F;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PrayerSprites.ORB, x, y, SIZE, SIZE, ARGB.white(alpha));
        int inner = SIZE - 4;
        int fill = Math.round(inner * (data.points() / (float) Math.max(1, data.level())));
        if (fill > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, low ? PrayerSprites.ORB_FILL_LOW : PrayerSprites.ORB_FILL,
                    inner, inner, 0, inner - fill, x + 2, y + 2 + inner - fill, inner, fill, ARGB.white(alpha * pulse));
        }
        if (data.active()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PrayerSprites.ORB_GLOW, x - 2, y - 2, SIZE + 4, SIZE + 4,
                    ARGB.white(alpha * (0.6F + 0.4F * Mth.sin(time * 0.15F))));
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, data.active() ? PrayerSprites.ORB_STAR_ACTIVE : PrayerSprites.ORB_STAR,
                x + 3, y + 3, 16, 16, ARGB.white(alpha * (empty ? pulse : 1.0F)));
    }

    private void drawText(GuiGraphicsExtractor graphics, Font font, PrayerData data, int x, int y, float alpha) {
        int textAlpha = Math.max(5, Math.round(alpha * 255.0F));
        boolean low = data.active() && isLow(data);
        float pulse = 0.5F + 0.5F * Mth.sin(ticks * 0.35F);
        int color = data.points() <= 0 || low ? ARGB.color(textAlpha, lerpColor(0xFF5555, 0xFFAAAA, pulse))
                : ARGB.color(textAlpha, data.active() ? 0x7FFFE8 : 0xD8D8D8);
        String points = NUMBERS[Math.max(0, Math.min(PrayerRules.MAX_LEVEL, data.points()))];
        graphics.text(font, points, x + SIZE + 3, y + 7, color, true);
        String preset = NUMBERS[data.selectedPreset() + 1];
        graphics.text(font, preset, x + SIZE + 3, y - 4, ARGB.color(textAlpha, 0xF2C14E), true);
        int overhead = PrayerRules.overhead(data.effectiveMask());
        if (overhead > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PrayerSprites.overhead(overhead), x + 3, y - 20, 16, 16,
                    ARGB.white(alpha));
        }
        if (depletedFlash > 0) {
            graphics.text(font, "!", x - 6, y + 7, ARGB.color(textAlpha, 0xFF5555), true);
        }
    }

    /** At or below a tenth of the maximum points (at least one point). */
    public static boolean isLow(PrayerData data) {
        return data.points() <= Math.max(1, data.level() / 10);
    }

    private static int lerpColor(int from, int to, float t) {
        return ARGB.srgbLerp(t, from, to) & 0xFFFFFF;
    }
}
