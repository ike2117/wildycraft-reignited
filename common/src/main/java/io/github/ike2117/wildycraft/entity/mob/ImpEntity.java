package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class ImpEntity extends WildyMonster {
    public ImpEntity(EntityType<? extends ImpEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        playSound(SoundEvents.SPIDER_STEP, 0.15F, 1);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(8, 0.32, 2);
    }

    @Override
    public void makeStuckInBlock(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.phys.Vec3 multiplier) {
        if (!state.is(net.minecraft.world.level.block.Blocks.COBWEB)) super.makeStuckInBlock(state, multiplier);
    }

    @Override
    public boolean onClimbable() {
        return horizontalCollision || super.onClimbable();
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.getEffect().equals(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.4F));
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        dropItem(level, ModItems.ASH.get(), random.nextInt(3) + random.nextInt(1 + looting));
        int rolls = random.nextInt(2 + looting);
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 999) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 990) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (charmRoll > 970) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 950) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextDouble() * 100;
            if (i > 99) {
                dropItem(level, ModItems.FIRE_STAFF.get(), 1);
            } else if (i > 90) {
                continue; // The legacy oreblock has no ported equivalent.
            } else if (i > 75) {
                dropItem(level, Items.TORCH, 1);
            } else if (i > 50) {
                dropItem(level, Items.WOODEN_SWORD, 1);
            } else if (i > 30) {
                dropItem(level, Items.POISONOUS_POTATO, 1);
            } else {
                dropItem(level, Items.ROTTEN_FLESH, 1);
            }
        }
    }
}
