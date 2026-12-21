package io.github.ike2117.wildycraft.client.prayer;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Optional key bindings, unbound by default: toggle quick prayers and open the prayer book. */
public final class PrayerKeybinds {
    private static final int MAX_CLICKS_PER_TICK = 4;

    //? if >=26.1 {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.GAMEPLAY;
    //?} else {
    /*private static final String CATEGORY = KeyMapping.CATEGORY_GAMEPLAY;
    *///?}

    private final KeyMapping toggle = new KeyMapping("key.wildycraft.toggle_prayer", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), CATEGORY);
    private final KeyMapping openBook = new KeyMapping("key.wildycraft.open_prayer_book", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), CATEGORY);
    private final PrayerHud hud;

    public PrayerKeybinds(PrayerHud hud) {
        this.hud = hud;
    }

    public void register() {
        KeyMappingRegistry.register(toggle);
        KeyMappingRegistry.register(openBook);
    }

    /** Client tick: the keys only act in game (no screen open) with the book in the Tome slot. */
    public void clientTick(Minecraft mc) {
        boolean usable = mc.screen == null && ClientPrayer.bookEquipped(mc);
        for (int i = 0; i < MAX_CLICKS_PER_TICK && toggle.consumeClick(); i++) {
            if (usable) {
                ClientPrayer.send(PrayerActionPayload.toggle());
                hud.poke();
            }
        }
        for (int i = 0; i < MAX_CLICKS_PER_TICK && openBook.consumeClick(); i++) {
            if (usable) {
                openBook(mc);
            }
        }
    }

    /** Runs once per key press, not per tick. */
    private static void openBook(Minecraft mc) {
        mc.setScreen(new PrayerBookScreen(null));
    }
}
