package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.Monster;

public final class WhiteKnightEntity extends WildyMonster {
    public WhiteKnightEntity(EntityType<? extends WhiteKnightEntity> type, Level level) {
        super(type, level);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, BlackKnightEntity.class, true));
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.WHITE_LONGSWORD.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.WHITE_MED_HELM.get()));
        setDropChance(EquipmentSlot.HEAD, 0);
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.WHITE_PLATEBODY.get()));
        setDropChance(EquipmentSlot.CHEST, 0);
        setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.WHITE_PLATELEGS.get()));
        setDropChance(EquipmentSlot.LEGS, 0);
        setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.WHITE_BOOTS.get()));
        setDropChance(EquipmentSlot.FEET, 0);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(100, 0.3, 5);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true,
                //? if >=1.21.2 {
                (target, level) -> !(target instanceof WhiteKnightEntity)));
                //?} else {
                /*target -> !(target instanceof WhiteKnightEntity)));
                *///?}
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 997) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 957) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (charmRoll > 942) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 902) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextDouble() * 100;
            if (i > 70) {
                double j = random.nextInt(100);
                if (j > 75) {
                    dropItem(level, ModItems.WHITE_PLATEBODY.get(), 1);
                } else if (j > 50) {
                    dropItem(level, ModItems.WHITE_PLATELEGS.get(), 1);
                } else if (j > 25) {
                    dropItem(level, ModItems.WHITE_MED_HELM.get(), 1);
                } else {
                    dropItem(level, ModItems.WHITE_BOOTS.get(), 1);
                }
            } else if (i > 60) {
                dropItem(level, Items.IRON_HELMET, 1);
            } else if (i > 58) {
                dropItem(level, Items.PUMPKIN_SEEDS, 2);
            } else if (i > 50) {
                dropItem(level, Items.IRON_ORE, 2);
            } else if (i > 40) {
                double j = random.nextInt(100);
                if (j > 40) {
                    dropItem(level, ModItems.WATER_RUNE.get(), 25);
                } else {
                    dropItem(level, ModItems.BODY_RUNE.get(), 12);
                }
            } else if (i > 20) {
                dropItem(level, ModItems.WHITE_LONGSWORD.get(), 1);
            } else if (i > 15) {
                double j = random.nextInt(100);
                if (j > 40) {
                    dropItem(level, ModItems.SAPPHIRE.get(), 1);
                } else {
                    dropItem(level, ModItems.RUBY.get(), 1);
                }
            } else if (i > 10) {
                dropItem(level, Items.WHEAT, 1);
                dropItem(level, Items.APPLE, 1);
                dropItem(level, Items.SUGAR, 1);
            } else if (i > 7) {
                dropItem(level, Items.GOLD_INGOT, 1);
            } else {
                dropItem(level, ModItems.SILVERLIGHT.get(), 1);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
