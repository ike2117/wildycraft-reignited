package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

final class WildyLoot {
    private WildyLoot() {}

    static net.minecraft.world.item.ItemStack awkwardPotion() {
        //? if >=1.20.5 {
        return net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.AWKWARD);
        //?} else {
        /*return net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION),
                net.minecraft.world.item.alchemy.Potions.AWKWARD);
        *///?}
    }

    static int looting(ServerLevel level, DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity attacker)) return 0;
        //? if >=26.1 {
        var enchantment = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.LOOTING);
        //?} else if >=1.21 {
        /*var enchantment = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.LOOTING);
        *///?} else {
        /*var enchantment = Enchantments.MOB_LOOTING;
        *///?}
        return EnchantmentHelper.getItemEnchantmentLevel(enchantment, attacker.getMainHandItem());
    }
}
