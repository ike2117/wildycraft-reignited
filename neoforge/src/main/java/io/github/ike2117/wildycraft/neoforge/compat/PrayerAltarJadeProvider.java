package io.github.ike2117.wildycraft.neoforge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.PrayerAltarTooltips;
import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Jade block tooltip provider for all WildyCraft Prayer Altars (including wooden and EveryCompat variants). */
enum PrayerAltarJadeProvider implements IBlockComponentProvider {
    INSTANCE;

    //? if >=26.1 {
    static final Identifier UID = WildycraftMod.id("prayer_altar");
    //?} else {
    /*static final ResourceLocation UID = WildycraftMod.id("prayer_altar");
    *///?}

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (accessor.getBlock() instanceof PrayerAltarBlock altar) {
            tooltip.addAll(PrayerAltarTooltips.lines(accessor.getLevel(), accessor.getPosition(), altar.tier()));
        }
    }

    //? if >=26.1 {
    @Override
    public Identifier getUid() {
        return UID;
    }
    //?} else {
    /*@Override
    public ResourceLocation getUid() {
        return UID;
    }
    *///?}
}
