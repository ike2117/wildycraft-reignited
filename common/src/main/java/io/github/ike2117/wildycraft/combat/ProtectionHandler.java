package io.github.ike2117.wildycraft.combat;

import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 1.7.10 {@code RSProtectionEvent}: every "Taint" attack on a survival player (Tainted Earth and Super Poison, which
 * shared the name) drains one charge from each Druid Pouch in their main inventory that is not yet empty. A pouch's
 * charge is its maximum damage minus its damage, so draining adds one point of damage; at full damage it is empty.
 *
 * <p>Like 1.7.10, the pouch only loses charge: the attack itself still lands. Called on the server, right before the
 * taint damage is dealt, where 1.7.10 fired {@code LivingAttackEvent}.
 */
public final class ProtectionHandler {
    private ProtectionHandler() {
    }

    public static boolean onIncomingAttack(LivingEntity target) {
        if (!(target instanceof Player player) || player.isCreative() || player.level().isClientSide()) return false;
        var state = io.github.ike2117.wildycraft.player.WildyPlayerState.of(player);
        if (!state.disruptionShield()) return state.disruptionTime() > 0;
        state.setDisruptionTime(10);
        state.setDisruptionShield(false);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Your Disruption Shield blocked a hit."));
        return true;
    }

    public static void onTaintAttack(LivingEntity target) {
        if (!(target instanceof Player player) || player.isCreative() || player.level().isClientSide()) {
            return;
        }
        for (ItemStack stack : mainInventory(player)) {
            if (stack.is(ModItems.DRUID_POUCH.get()) && stack.getDamageValue() < stack.getMaxDamage()) {
                stack.setDamageValue(stack.getDamageValue() + 1);
            }
        }
    }

    private static List<ItemStack> mainInventory(Player player) {
        //? if >=26.1 {
        return player.getInventory().getNonEquipmentItems();
        //?} else {
        /*return player.getInventory().items;
        *///?}
    }
}
