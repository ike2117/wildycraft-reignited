package io.github.ike2117.wildycraft.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientScreenInputEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import io.github.ike2117.wildycraft.client.equipment.ScytheClient;
import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheSwitch;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
//? if >=1.21 {
import io.github.ike2117.wildycraft.client.prayer.DevotionTooltip;
//?}
import io.github.ike2117.wildycraft.client.prayer.InventoryPrayerOrb;
import io.github.ike2117.wildycraft.client.prayer.PrayerClientNetwork;
import io.github.ike2117.wildycraft.client.prayer.PrayerHud;
import io.github.ike2117.wildycraft.client.prayer.PrayerKeybinds;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.client.world.ArcticWindParticle;
import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.GielinorAmbience;
//? if >=26.1
import io.github.ike2117.wildycraft.client.world.GielinorBoatRenderers;
import io.github.ike2117.wildycraft.client.world.MagicStarParticle;
import io.github.ike2117.wildycraft.client.world.MireParticle;

/** Client-only setup, called by each loader's client entry point. */
public final class WildycraftClient {
    private WildycraftClient() {
    }

    public static void init() {
        PrayerClientNetwork.register();
        ScytheClient.init();
        //? if <1.21 || >=26.1 {
        ArcticWindParticle.register();
        MagicStarParticle.register();
        MireParticle.register();
        //?}
        //? if >=26.1
        GielinorBoatRenderers.register();
        //? if >=1.21 {
        DevotionTooltip.register();
        //?}
        PrayerHud hud = new PrayerHud();
        PrayerKeybinds keys = new PrayerKeybinds(hud);
        keys.register();
        InventoryPrayerOrb orb = new InventoryPrayerOrb(hud);
        GielinorAmbience ambience = new GielinorAmbience();
        ClientTickEvent.CLIENT_POST.register(mc -> {
            ambience.clientTick(mc);
            DistantFog.INSTANCE.clientTick(mc);
            AltarAnimations.INSTANCE.tick(mc);
            ScytheAnimations.INSTANCE.tick(mc);
            ScytheSwitch.INSTANCE.tick(mc);
            hud.clientTick(mc);
            keys.clientTick(mc);
        });
        //? if >=1.21 {
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> hud.renderHud(graphics, delta.getGameTimeDeltaPartialTick(false)));
        //?} else {
        /*ClientGuiEvent.RENDER_HUD.register(hud::renderHud);
        *///?}
        // After this mod's HUD, which its veil covers.
        HomeTeleportClient.init();
        //? if >=1.21 && <26.1 {
        /*ClientGuiEvent.RENDER_POST.register((screen, graphics, mouseX, mouseY, delta) ->
                orb.afterScreenRender(screen, graphics, mouseX, mouseY, delta.getGameTimeDeltaPartialTick(false)));
        *///?} else {
        ClientGuiEvent.RENDER_POST.register(orb::afterScreenRender);
        //?}
        //? if >=26.1 {
        ClientScreenInputEvent.MOUSE_CLICKED_PRE.register((mc, screen, event, doubleClick) ->
                orb.mouseClicked(mc, screen, event.x(), event.y(), event.button()));
        //?} else {
        /*ClientScreenInputEvent.MOUSE_CLICKED_PRE.register(orb::mouseClicked);
        *///?}
        //? if >=1.21 {
        ClientScreenInputEvent.MOUSE_SCROLLED_PRE.register((mc, screen, mouseX, mouseY, scrollX, scrollY) ->
                orb.mouseScrolled(mc, screen, mouseX, mouseY, scrollY));
        //?} else {
        /*ClientScreenInputEvent.MOUSE_SCROLLED_PRE.register(orb::mouseScrolled);
        *///?}
    }
}
