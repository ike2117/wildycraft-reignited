package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.world.WildyLoot;
import static io.github.ike2117.wildycraft.registry.ModItems.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CrystalKeyItem extends TrailUseItem {
    public CrystalKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    void activate(Player player, ItemStack stack) {
        if (player.level().isClientSide()) return;
        var chest = WildyLoot.placeChest(player);
        if (chest == null) return;
        if (!player.isCreative()) stack.shrink(1);
        int chance = player.getRandom().nextInt(10000);
        chest.setItem(0, new ItemStack(DRAGONSTONE.get()));
        if (chance < 3968) {
            chest.setItem(1, new ItemStack(SPINACH_ROLL.get()));
            chest.setItem(2, new ItemStack(Items.GOLD_NUGGET, 20));
        } else if (chance < 5640) {
            return;
        } else if (chance < 6697) {
            chest.setItem(1, new ItemStack(RAW_SWORDFISH.get(), 5));
            chest.setItem(2, new ItemStack(Items.GOLD_NUGGET, 10));
        } else if (chance < 7470) {
            chest.setItem(1, new ItemStack(AIR_RUNE.get(), 40));
            chest.setItem(2, new ItemStack(WATER_RUNE.get(), 40));
            chest.setItem(3, new ItemStack(EARTH_RUNE.get(), 40));
            chest.setItem(4, new ItemStack(FIRE_RUNE.get(), 40));
            chest.setItem(5, new ItemStack(BODY_RUNE.get(), 40));
            chest.setItem(6, new ItemStack(DEATH_RUNE.get(), 10));
            chest.setItem(7, new ItemStack(BLOOD_RUNE.get(), 10));
            chest.setItem(8, new ItemStack(SOUL_RUNE.get(), 10));
            chest.setItem(9, new ItemStack(COSMIC_RUNE.get(), 10));
        } else if (chance < 8125) {
            chest.setItem(1, new ItemStack(Items.COAL, 50));
        } else if (chance < 8548) {
            chest.setItem(1, new ItemStack(RUBY.get(), 3));
            chest.setItem(2, new ItemStack(Items.DIAMOND, 2));
        } else if (chance < 8915) {
            chest.setItem(1, new ItemStack(TOOTH_HALF.get()));
            chest.setItem(2, new ItemStack(Items.GOLD_NUGGET, 8));
        } else if (chance < 9267) {
            chest.setItem(2, new ItemStack(RUNE_BAR.get(), 3));
        } else if (chance < 9592) {
            chest.setItem(1, new ItemStack(LOOP_HALF.get()));
            chest.setItem(2, new ItemStack(Items.GOLD_NUGGET, 8));
        } else if (chance < 9867) {
            chest.setItem(1, new ItemStack(Items.IRON_INGOT, 30));
        } else if (chance < 9973) {
            chest.setItem(1, new ItemStack(ADAMANT_SHIELD.get(), 1));
        } else {
            chest.setItem(1, new ItemStack(RUNE_PLATELEGS.get(), 1));
        }
    }
}
