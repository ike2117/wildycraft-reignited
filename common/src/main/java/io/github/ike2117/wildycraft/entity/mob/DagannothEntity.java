package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.combat.CreatureWeaponBonuses;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class DagannothEntity extends WildyMonster implements WildyDagannoth {
    public DagannothEntity(EntityType<? extends DagannothEntity> type, Level level) {
        super(type, level);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 0, true, false,
                //? if >=1.21.2 {
                (target, server) -> !(target instanceof DagannothEntity || target instanceof RockCrabEntity || target instanceof BlueDragonEntity)));
                //?} else {
                /*target -> !(target instanceof DagannothEntity || target instanceof RockCrabEntity || target instanceof BlueDragonEntity)));
                *///?}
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
        return stats(350, 0.5, 40);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || source.is(net.minecraft.world.damagesource.DamageTypes.CACTUS)) return false;
        if (CreatureWeaponBonuses.isBalmungHit(source)) amount = CreatureWeaponBonuses.balmungDamage(amount, random);
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = random.nextInt(2 + looting);
        double k = random.nextInt(100);
        if (k > 99) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 80) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (k > 75) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 62) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 90) {
                dropItem(level, ModItems.DRAGON_HATCHET.get(), 1);
            } else if (i > 60) {
                dropItem(level, Items.DIAMOND_AXE, 1);
            } else if (i > 40) {
                dropItem(level, ModItems.FREMENNIK_BLADE.get(), 1);
            } else {
                dropItem(level, Items.CHEST, 1);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
