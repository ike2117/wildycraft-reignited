package io.github.ike2117.wildycraft.neoforge.compat;

import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade discovers this class by its annotation. Without Jade installed, nothing loads it. */
@WailaPlugin
public final class WildycraftJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PrayerAltarJadeProvider.INSTANCE, PrayerAltarBlock.class);
        registration.markAsClientFeature(PrayerAltarJadeProvider.UID);
    }
}
