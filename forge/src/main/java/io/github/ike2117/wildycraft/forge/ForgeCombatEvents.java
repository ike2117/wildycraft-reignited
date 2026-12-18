package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The attacker's side of the equipment effects on {@link LivingHurtEvent}, the event 1.7.10 used. Forge fires it once
 * per hit that gets past invulnerability, before armor, for players and other entities. Armor and vulnerability need
 * the damage calculation itself, which {@code LivingEntityMixin} handles.
 */
final class ForgeCombatEvents {
    private ForgeCombatEvents() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(ForgeCombatEvents::onLivingHurt);
    }

    private static void onLivingHurt(LivingHurtEvent event) {
        event.setAmount(EquipmentCombatHandler.modifyOutgoingDamage(event.getEntity(), event.getSource(), event.getAmount()));
    }
}
