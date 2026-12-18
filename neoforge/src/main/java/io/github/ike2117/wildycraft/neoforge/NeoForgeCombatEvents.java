package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Runs the equipment effects as part of NeoForge's armor reduction. The incoming damage event fires before
 * invulnerability frames, so it only attaches the modifier; NeoForge calls it once per hit that gets past them, with
 * the damage before armor, for players and other entities alike.
 */
final class NeoForgeCombatEvents {
    private NeoForgeCombatEvents() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(NeoForgeCombatEvents::onIncomingDamage);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) ->
                EquipmentCombatHandler.armorReduction(target, container.getSource(), container.getNewDamage(), reduction));
    }
}
