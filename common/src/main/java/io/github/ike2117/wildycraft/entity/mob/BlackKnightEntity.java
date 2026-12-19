package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class BlackKnightEntity extends WildyMonster {
    public BlackKnightEntity(EntityType<? extends BlackKnightEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.BLACK_LONGSWORD.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.BLACK_MED_HELM.get()));
        setDropChance(EquipmentSlot.HEAD, 0);
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.BLACK_PLATEBODY.get()));
        setDropChance(EquipmentSlot.CHEST, 0);
        setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.BLACK_PLATELEGS.get()));
        setDropChance(EquipmentSlot.LEGS, 0);
        setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.BLACK_BOOTS.get()));
        setDropChance(EquipmentSlot.FEET, 0);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, WhiteKnightEntity.class, true));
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
        return stats(100, 0.5, 5);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || source.is(net.minecraft.world.damagesource.DamageTypes.CACTUS)) return false;
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        double k = random.nextInt(1000);
        if (k > 997) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 957) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (k > 942) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 902) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextDouble() * 100;
            if (i > 70) {
                double j = random.nextInt(100);
                if (j > 75) {
                    dropItem(level, ModItems.BLACK_PLATEBODY.get(), 1);
                } else if (j > 50) {
                    dropItem(level, ModItems.BLACK_PLATELEGS.get(), 1);
                } else if (j > 25) {
                    dropItem(level, ModItems.BLACK_MED_HELM.get(), 1);
                } else {
                    dropItem(level, ModItems.BLACK_BOOTS.get(), 1);
                }
            } else if (i > 60) {
                dropItem(level, Items.IRON_HELMET, 1);
            } else if (i > 58) {
                dropItem(level, Items.MELON_SEEDS, 2);
            } else if (i > 50) {
                dropItem(level, Items.IRON_INGOT, 2);
            } else if (i > 40) {
                double j = random.nextInt(100);
                if (j > 70) {
                    dropItem(level, ModItems.EARTH_RUNE.get(), 10);
                } else if (j > 40) {
                    dropItem(level, ModItems.BODY_RUNE.get(), 9);
                } else if (j > 25) {
                    dropItem(level, ModItems.DEATH_RUNE.get(), 2);
                } else {
                    dropItem(level, ModItems.COSMIC_RUNE.get(), 1);
                }
            } else if (i > 20) {
                dropItem(level, ModItems.BLACK_LONGSWORD.get(), 1);
            } else if (i > 10) {
                dropItem(level, Items.BREAD, 1);
            } else if (i > 5) {
                dropItem(level, Items.GOLD_INGOT, 1);
            } else {
                dropItem(level, Items.IRON_SWORD, 1);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
