package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.RangedAttackMob;
import io.github.ike2117.wildycraft.registry.ModEntities;

public final class GreenDragonEntity extends WildyMonster implements RangedAttackMob {
    public GreenDragonEntity(EntityType<? extends GreenDragonEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_AMBIENT;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(150, 0.25, 25);
    }

    private boolean ranged = random.nextInt(10) > 5;

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        ranged = random.nextInt(10) > 5;
        return super.onWildyAttack(level, target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        DragonfireEntity fire = new DragonfireEntity(ModEntities.DRAGONFIRE.get(), level());
        fire.setOwner(this);
        fire.setBaseDamage(12.0);
        fire.setPos(getX(), getEyeY(), getZ());
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        fire.shoot(dx, target.getY(0.5) - fire.getY() + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 2);
        playSound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, 1, 1 / (random.nextFloat() * 0.4F + 0.8F));
        level().addFreshEntity(fire);
        ranged = random.nextInt(10) > 5;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        //? if >=26.1 {
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.cow.Cow.class,
                0, true, false, null));
        //?} else {
        /*targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.Cow.class,
                0, true, false, null));
        *///?}
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1, 40, 10) {
            @Override
            public boolean canUse() {
                return ranged && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return ranged && super.canContinueToUse();
            }
        });
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(looting + 1);
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            dropItem(level, ModItems.GREEN_DRAGONHIDE.get(), random.nextInt(4) + 2);
            if (j > 80) {
                dropItem(level, Items.BONE, 10);
            } else if (j > 65) {
                dropItem(level, ModItems.MITHRIL_BAR.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.WATER_RUNE.get(), 20);
            } else if (j > 40) {
                dropItem(level, ModItems.FIRE_RUNE.get(), 17);
            } else if (j > 30) {
                dropItem(level, ModItems.ANTI_DRAGON_SHIELD.get(), 1);
            } else if (j > 29) {
                dropItem(level, ModItems.RUNE_BAR.get(), 3);
            } else if (j > 10) {
                dropItem(level, Items.GOLD_INGOT, 5);
            } else if (j > 5) {
                dropItem(level, Items.IRON_AXE, 1);
            } else {
                dropItem(level, Items.BEEF, 5);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
