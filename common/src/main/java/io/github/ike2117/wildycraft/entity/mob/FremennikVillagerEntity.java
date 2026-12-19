package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class FremennikVillagerEntity extends WildyMerchant {
    public FremennikVillagerEntity(EntityType<? extends FremennikVillagerEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.RUNE_LONGSWORD.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return getTradingPlayer() == null ? SoundEvents.VILLAGER_AMBIENT : SoundEvents.VILLAGER_TRADE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(400, 0.6, 10);
    }
}
