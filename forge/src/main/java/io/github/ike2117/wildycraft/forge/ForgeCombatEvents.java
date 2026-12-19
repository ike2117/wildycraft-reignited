package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.combat.ProtectionHandler;
import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import io.github.ike2117.wildycraft.combat.FishingBaitDrops;
import io.github.ike2117.wildycraft.combat.RareDropTable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * The attacker's side of the equipment effects on {@link LivingHurtEvent}, the event 1.7.10 used. Forge fires it once
 * per hit that gets past invulnerability, before armor, for players and other entities. Armor and vulnerability need
 * the damage calculation itself, which {@code LivingEntityMixin} handles.
 *
 * <p>Also the undead Fishing Bait and Ring of Wealth drops on {@link LivingDropsEvent} (1.7.10 {@code RSDropEvent}), and milk ending the
 * Bandos Godsword vulnerability: Forge milk cures effects without {@code removeAllEffects}.
 */
final class ForgeCombatEvents {
    private ForgeCombatEvents() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingAttackEvent event) -> {
            if (ProtectionHandler.onIncomingAttack(event.getEntity())) event.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener(ForgeCombatEvents::onLivingHurt);
        MinecraftForge.EVENT_BUS.addListener(ForgeCombatEvents::onLivingDrops);
        MinecraftForge.EVENT_BUS.addListener(ForgeCombatEvents::onItemUseFinish);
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

    private static void onLivingHurt(LivingHurtEvent event) {
        event.setAmount(EquipmentCombatHandler.modifyOutgoingDamage(event.getEntity(), event.getSource(), event.getAmount()));
    }
}
