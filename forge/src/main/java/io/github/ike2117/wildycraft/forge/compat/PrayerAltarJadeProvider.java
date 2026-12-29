package io.github.ike2117.wildycraft.forge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.PrayerAltarTooltips;
import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Jade block tooltip provider for all WildyCraft Prayer Altars (including wooden and EveryCompat variants). */
enum PrayerAltarJadeProvider implements IBlockComponentProvider {
    INSTANCE;

    static final ResourceLocation UID = WildycraftMod.id("prayer_altar");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (accessor.getBlock() instanceof PrayerAltarBlock altar) {
            tooltip.addAll(PrayerAltarTooltips.lines(accessor.getLevel(), accessor.getPosition(), altar.tier()));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
