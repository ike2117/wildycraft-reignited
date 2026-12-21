package io.github.ike2117.wildycraft.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientScreenInputEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.prayer.InventoryPrayerOrb;
import io.github.ike2117.wildycraft.client.prayer.PrayerClientNetwork;
import io.github.ike2117.wildycraft.client.prayer.PrayerHud;
import io.github.ike2117.wildycraft.client.prayer.PrayerKeybinds;

/** Client-only setup, called by each loader's client entry point. */
public final class WildycraftClient {
    private WildycraftClient() {
    }

    public static void init() {
        PrayerClientNetwork.register();
        PrayerHud hud = new PrayerHud();
        PrayerKeybinds keys = new PrayerKeybinds(hud);
        keys.register();
        InventoryPrayerOrb orb = new InventoryPrayerOrb(hud);
        ClientTickEvent.CLIENT_POST.register(mc -> {
            AltarAnimations.INSTANCE.tick(mc);
            hud.clientTick(mc);
            keys.clientTick(mc);
        });
        ClientGuiEvent.RENDER_HUD.register(hud::renderHud);
        ClientGuiEvent.RENDER_POST.register(orb::afterScreenRender);
        ClientScreenInputEvent.MOUSE_CLICKED_PRE.register((mc, screen, event, doubleClick) -> orb.mouseClicked(mc, screen, event));
        ClientScreenInputEvent.MOUSE_SCROLLED_PRE.register((mc, screen, mouseX, mouseY, scrollX, scrollY) ->
                orb.mouseScrolled(mc, screen, mouseX, mouseY, scrollY));
    }
}
