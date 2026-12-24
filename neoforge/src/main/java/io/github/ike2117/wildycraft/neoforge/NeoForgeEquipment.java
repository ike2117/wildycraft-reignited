package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

/** NeoForge's combat events for equipment. */
final class NeoForgeEquipment {
    private NeoForgeEquipment() {
    }

    static void init() {
        // After every other listener. Apothic raises a jump crit to the crit damage attribute at HIGH.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NeoForgeEquipment::onCriticalHit);
    }

    private static void onCriticalHit(CriticalHitEvent event) {
        ScytheCombat.onCritSettled(event.getEntity(), event.getTarget(), event.isCriticalHit(), event.getDamageMultiplier());
    }
}
