package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class RSGhastEntity extends WildyMonster {
    public RSGhastEntity(EntityType<? extends RSGhastEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDERMAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(100, 0.1, 2).add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 100);
    }

    @Override
    public int getMaxSpawnClusterSize() { return 1; }

    private int charge;
    private int courseDelay;
    private net.minecraft.world.phys.Vec3 waypoint;

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        setNoGravity(true);
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        if (waypoint == null || waypoint.distanceToSqr(position()) < 1 || waypoint.distanceToSqr(position()) > 3600) {
            waypoint = new net.minecraft.world.phys.Vec3(getX() + random.nextDouble() * 32 - 16,
                    Math.min(90, getY() + random.nextDouble() * 32 - 16), getZ() + random.nextDouble() * 32 - 16);
        }
        if (courseDelay-- <= 0) {
            courseDelay += random.nextInt(5) + 2;
            var step = waypoint.subtract(position()).normalize();
            double distance = waypoint.distanceTo(position());
            for (int i = 1; i < distance; i++) {
                if (!level().noCollision(this, getBoundingBox().move(step.scale(i)))) {
                    waypoint = null;
                    break;
                }
            }
            if (waypoint != null) setDeltaMovement(getDeltaMovement().add(step.scale(0.1)));
        }
        LivingEntity target = getTarget();
        if (target == null || distanceToSqr(target) >= 4096 || !hasLineOfSight(target)) {
            if (charge > 0) charge--;
            return;
        }
        getLookControl().setLookAt(target, 180, 180);
        if (++charge == 20) {
            level().levelEvent(null, 1016, blockPosition(), 0);
            RSFireballEntity fire = new RSFireballEntity(ModEntities.RS_FIREBALL.get(), level());
            fire.setOwner(this);
            var direction = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter()).normalize();
            fire.setPos(getX() + direction.x * 4, getY(0.5) + 0.5, getZ() + direction.z * 4);
            fire.setDeltaMovement(direction.scale(0.1));
            //? if <1.21 {
            /*fire.xPower = direction.x * 0.1;
            fire.yPower = direction.y * 0.1;
            fire.zPower = direction.z * 0.1;
            *///?}
            level().addFreshEntity(fire);
            charge = -40;
        }
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        return !source.is(DamageTypeTags.IS_EXPLOSION) && super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        double k = random.nextInt(1000);
        if (k > 750) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 4);
        } else if (k > 500) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 4);
        } else if (k > 250) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 4);
        } else {
            dropItem(level, ModItems.GOLD_CHARM.get(), 4);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextDouble() * 100;
            dropItem(level, ModItems.RED_DRAGONHIDE.get(), random.nextInt(4) + 2);
            if (i > 90) {
                dropItem(level, ModItems.DRAGON_PLATELEGS.get(), 1);
            } else if (i > 89) {
                dropItem(level, Items.GHAST_TEAR, 1);
            } else if (i > 80) {
                dropItem(level, Items.BONE, 10);
            } else if (i > 65) {
                dropItem(level, ModItems.MITHRIL_BAR.get(), 1);
            } else if (i > 50) {
                dropItem(level, ModItems.WATER_RUNE.get(), 20);
            } else if (i > 40) {
                dropItem(level, ModItems.FIRE_RUNE.get(), 17);
            } else if (i > 30) {
                dropItem(level, ModItems.ANTI_DRAGON_SHIELD.get(), 1);
            } else if (i > 29) {
                dropItem(level, ModItems.RUNE_BAR.get(), 3);
            } else if (i > 10) {
                dropItem(level, Items.GOLD_INGOT, 5);
            } else if (i > 5) {
                dropItem(level, Items.IRON_AXE, 1);
            } else {
                dropItem(level, Items.BEEF, 5);
            }
        }
    }
}
