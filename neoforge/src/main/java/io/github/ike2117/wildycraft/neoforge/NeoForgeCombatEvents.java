package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.combat.ProtectionHandler;
import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import io.github.ike2117.wildycraft.combat.FishingBaitDrops;
import io.github.ike2117.wildycraft.combat.RareDropTable;
import io.github.ike2117.wildycraft.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Runs the equipment effects as part of NeoForge's armor reduction. The incoming damage event fires before
 * invulnerability frames, so it only attaches the modifier; NeoForge calls it once per hit that gets past them, with
 * the damage before armor, for players and other entities alike.
 *
 * <p>Also clears effects that Antipoison and Bravery block before effects tick, adds the undead Fishing Bait and Ring
 * of Wealth drops (1.7.10 {@code RSDropEvent}), and ends the Bandos Godsword vulnerability when milk is drunk.
 */
final class NeoForgeCombatEvents {
    private NeoForgeCombatEvents() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(NeoForgeCombatEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(NeoForgeCombatEvents::onEntityTick);
        NeoForge.EVENT_BUS.addListener(NeoForgeCombatEvents::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(NeoForgeCombatEvents::onItemUseFinish);
    }

    private static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof LivingEntity living) {
            EquipmentCombatHandler.tickLiving(living);
            ModEffects.cleanseIncompatibleEffects(living);
        }
    }

    private static void onLivingDrops(LivingDropsEvent event) {
        ItemEntity bait = FishingBaitDrops.roll(event.getEntity());
        if (bait != null) {
            event.getDrops().add(bait);
        }
        event.getDrops().addAll(RareDropTable.roll(event.getEntity(), event.getSource()));
    }

    private static void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!event.getEntity().level().isClientSide() && event.getItem().is(Items.MILK_BUCKET)) {
            EquipmentCombatHandler.clearVulnerability(event.getEntity());
        }
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (ProtectionHandler.onIncomingAttack(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        LivingEntity target = event.getEntity();
        event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) ->
                EquipmentCombatHandler.armorReduction(target, container.getSource(), container.getNewDamage(), reduction));
    }
}
