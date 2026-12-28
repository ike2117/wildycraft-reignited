package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.WhipPoison;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@Mod(WildycraftMod.MOD_ID)
public final class WildycraftNeoForge {
    public WildycraftNeoForge(IEventBus modEventBus) {
        WildycraftMod.init();
        NeoForgeWoods.init(modEventBus);
        NeoForgePrayer.init(modEventBus);
        NeoForgeHomeTeleport.init(modEventBus);
        NeoForge.EVENT_BUS.addListener(WildycraftNeoForge::afterDamage);
    }

    /** What a hit took after armor, effects and absorption. */
    private static void afterDamage(LivingDamageEvent.Post event) {
        //? if >=26.1 {
        float dealt = event.getHealthDamage();
        //?} else {
        /*float dealt = event.getNewDamage();
        *///?}
        WhipPoison.afterDamage(event.getEntity(), event.getSource(), dealt);
    }
}
