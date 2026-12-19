package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class RockCrabEntity extends WildyMonster {
    public RockCrabEntity(EntityType<? extends RockCrabEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(50, 0.8, 2);
    }

    @Override
    public boolean onClimbable() {
        return horizontalCollision || super.onClimbable();
    }

    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        return !effect.getEffect().equals(net.minecraft.world.effect.MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.4F));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1, false));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel) setVariant(getTarget() != null || !onGround() ? 1 : 0);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        dropItem(level, Items.STRING, random.nextInt(3) + random.nextInt(1 + looting));
        double k = random.nextInt(1000);
        if (k > 997) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 987) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (k > 982) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 882) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        int rolls = 1 + random.nextInt(looting + 1);
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextDouble() * 100;
            if (i > 99) {
                dropItem(level, ModItems.RUNE_PICKAXE.get(), 1);
            } else if (i > 95) {
                dropItem(level, ModItems.ADAMANTITE_ORE.get(), 1);
            } else if (i > 75) {
                for (int j = 0; j < 2; j++) {
                    dropItem(level, Items.REDSTONE, 1);
                }
            } else if (i > 60) {
                dropItem(level, Items.GOLD_ORE, 1);
            } else if (i > 30) {
                dropItem(level, Items.COD, 2);
            } else {
                dropItem(level, ModItems.FIRE_RUNE.get(), 7);
            }
        }
    }
}
