package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class DarkWizardEntity extends WildyRangedMonster {
    public DarkWizardEntity(EntityType<? extends DarkWizardEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.FIRE_STAFF.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        addRangedGoal(1.0F, 40, 10.0F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(40, 0.25, 2);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        spell(target, randomElement(), 2, 2);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(looting + 1);
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 97.5) {
                double r = random.nextDouble() * 2;
                if (r > 1) {
                    dropItem(level, ModItems.EARTH_STAFF.get(), 1);
                } else {
                    dropItem(level, ModItems.AIR_STAFF.get(), 1);
                }
            } else if (j > 75) {
                dropItem(level, ModItems.FIRE_RUNE.get(), 10);
            } else if (j > 50) {
                dropItem(level, ModItems.WATER_RUNE.get(), 10);
            } else if (j > 25) {
                dropItem(level, ModItems.EARTH_RUNE.get(), 10);
            } else {
                dropItem(level, ModItems.AIR_RUNE.get(), 10);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
