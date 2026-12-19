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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class DarkArcherEntity extends WildyRangedMonster {
    public DarkArcherEntity(EntityType<? extends DarkArcherEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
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
        return stats(400, 0.25, 2);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        arrow(target, 42, 12);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = random.nextInt(3 + looting);
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 92) {
                dropItem(level, ModItems.DRAGON_MED_HELM.get(), 1);
            } else if (j > 78) {
                dropItem(level, ModItems.MAGIC_SHORT_BOW.get(), 1);
            } else {
                int a = random.nextInt(10);
                if (a < 6) {
                    for (int i = 0; i < 25; i++) {
                        dropItem(level, Items.ARROW, 1);
                    }
                } else {
                    for (int i = 0; i < 10; i++) {
                        dropItem(level, ModItems.RUNE_ARROW.get(), 1);
                    }
                }
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.MAGIC_SHORT_BOW.get(), 1);
        }
    }
}
