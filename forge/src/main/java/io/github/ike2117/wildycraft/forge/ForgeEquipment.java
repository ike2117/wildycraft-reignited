package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;

/** Forge's combat events for equipment. */
final class ForgeEquipment {
    private ForgeEquipment() {
    }

    static void init() {
        // After every other listener. Apothic raises a jump crit to the crit damage attribute at HIGH.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgeEquipment::onCriticalHit);
    }

    /** Reads the answer as {@code ForgeHooks#getCriticalHit} does: vanilla's own, unless a listener allowed or denied it. */
    private static void onCriticalHit(CriticalHitEvent event) {
        boolean crit = event.getResult() == Event.Result.ALLOW
                || event.isVanillaCritical() && event.getResult() == Event.Result.DEFAULT;
        ScytheCombat.onCritSettled(event.getEntity(), event.getTarget(), crit, event.getDamageModifier());
    }
}
