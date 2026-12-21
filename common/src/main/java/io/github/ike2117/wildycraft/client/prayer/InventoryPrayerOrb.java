package io.github.ike2117.wildycraft.client.prayer;

import dev.architectury.event.EventResult;
import io.github.ike2117.wildycraft.mixin.client.AbstractContainerScreenAccessor;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * The Prayer orb on the survival inventory screen, shown only while the book is in the Tome slot. Left click toggles
 * the quick prayers, right click opens the book, scrolling switches presets (live while active).
 */
public final class InventoryPrayerOrb {
    private static final int OFFSET_X = 4;
    private static final int OFFSET_Y = 4;
    /** Gap between the orb and the inventory's top edge when it moves above the panel. */
    private static final int EFFECTS_GAP_Y = 2;

    private final PrayerHud hud;

    public InventoryPrayerOrb(PrayerHud hud) {
        this.hud = hud;
    }

    /** Whether the orb is shown on a screen: the survival inventory, with the book in the Tome slot. */
    private static boolean shown(Screen screen, PrayerData data) {
        return screen instanceof InventoryScreen && data != null && data.bookEquipped();
    }

    /**
     * Whether vanilla is drawing the active effect cards in the column right of the inventory, where the orb normally
     * sits. Mirrors {@code EffectsInInventory}: room for the column and at least one active effect.
     */
    private static boolean effectsShown(Screen screen) {
        LocalPlayer player = Minecraft.getInstance().player;
        //? if >=26.1 {
        boolean column = screen instanceof InventoryScreen inventory && inventory.showsActiveEffects();
        //?} else {
        /*boolean column = screen instanceof InventoryScreen inventory && inventory.canSeeEffects();
        *///?}
        return column && player != null
                && !player.getActiveEffects().isEmpty();
    }

    /** Beside the top-right corner normally; above it, right-aligned, while effect cards fill the side column. */
    private static int orbX(Screen screen) {
        AbstractContainerScreenAccessor container = (AbstractContainerScreenAccessor) screen;
        int right = container.wildycraft$leftPos() + container.wildycraft$imageWidth();
        return effectsShown(screen) ? right - PrayerHud.SIZE : right + OFFSET_X;
    }

    private static int orbY(Screen screen) {
        int top = ((AbstractContainerScreenAccessor) screen).wildycraft$topPos();
        return effectsShown(screen) ? Math.max(0, top - PrayerHud.SIZE - EFFECTS_GAP_Y) : top + OFFSET_Y;
    }

    private static boolean inside(Screen screen, double mouseX, double mouseY) {
        int x = orbX(screen);
        int y = orbY(screen);
        return mouseX >= x && mouseX < x + PrayerHud.SIZE && mouseY >= y && mouseY < y + PrayerHud.SIZE;
    }

    public void afterScreenRender(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        PrayerData data = ClientPrayer.data(mc);
        if (!shown(screen, data)) {
            return;
        }
        PrayerHud.drawOrb(graphics, data, orbX(screen), orbY(screen), 1.0F, mc.gui.getGuiTicks() + partialTick);
        if (inside(screen, mouseX, mouseY)) {
            PrayerGui.tooltip(graphics, mc.font, PrayerTooltips.orb(data, mc.player == null ? 0.0 : PrayerBonus.value(mc.player)), mouseX, mouseY);
        }
    }

    public EventResult mouseClicked(Minecraft mc, Screen screen, double mouseX, double mouseY, int button) {
        if (!shown(screen, ClientPrayer.data(mc)) || !inside(screen, mouseX, mouseY)) {
            return EventResult.pass();
        }
        if (button == 0) {
            ClientPrayer.send(PrayerActionPayload.toggle());
            hud.poke();
        } else if (button == 1) {
            mc.setScreen(new PrayerBookScreen(screen));
        } else {
            return EventResult.pass();
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return EventResult.interruptTrue();
    }

    public EventResult mouseScrolled(Minecraft mc, Screen screen, double mouseX, double mouseY, double scrollY) {
        if (!shown(screen, ClientPrayer.data(mc)) || !inside(screen, mouseX, mouseY) || scrollY == 0.0) {
            return EventResult.pass();
        }
        ClientPrayer.send(PrayerActionPayload.cycle(scrollY > 0.0 ? -1 : 1));
        hud.poke();
        return EventResult.interruptTrue();
    }
}
