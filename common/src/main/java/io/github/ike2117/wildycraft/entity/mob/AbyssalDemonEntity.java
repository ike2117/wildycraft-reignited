package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public final class AbyssalDemonEntity extends WildyMonster implements WildyDemon, MorytaniaMob {
    public AbyssalDemonEntity(EntityType<? extends AbyssalDemonEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENDERMAN_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(800, 0.2, 60).add(Attributes.FOLLOW_RANGE, 64);
    }

    private int stareTicks;
    private int teleportDelay;

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(60 + random.nextInt(240));
        LivingEntity target = getTarget();
        if (target == null) {
            teleportDelay = 0;
            var player = level().getNearestPlayer(this, 64);
            if (player == null || player.isCreative() || player.isSpectator() || !player.hasLineOfSight(this)) {
                stareTicks = 0;
                return;
            }
            var offset = getBoundingBox().getCenter().subtract(player.getEyePosition());
            if (player.getLookAngle().dot(offset.normalize()) <= 1 - 0.025 / offset.length()) {
                stareTicks = 0;
                return;
            }
            if (stareTicks++ == 0) playSound(net.minecraft.sounds.SoundEvents.ENDERMAN_STARE, 1, 1);
            if (stareTicks >= 6) {
                setTarget(player);
                stareTicks = 0;
            }
        } else if (distanceToSqr(target) < 4) {
            randomTeleport(getX() + random.nextDouble() * 64 - 32, getY() + random.nextInt(64) - 32,
                    getZ() + random.nextDouble() * 64 - 32, true);
        } else if (distanceToSqr(target) > 144 && teleportDelay++ >= 30) {
            var towards = target.position().subtract(position()).normalize().scale(16);
            if (randomTeleport(getX() + towards.x + random.nextInt(9) - 4, getY() + towards.y + random.nextInt(16) - 8,
                    getZ() + towards.z + random.nextInt(9) - 4, true)) teleportDelay = 0;
        }
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        boolean indirect = source.getDirectEntity() != source.getEntity();
        if (indirect || source.getEntity() instanceof LivingEntity) {
            for (int i = 0; i < (indirect ? 64 : 1); i++) {
                if (randomTeleport(getX() + random.nextDouble() * 64 - 32, getY() + random.nextInt(64) - 32,
                        getZ() + random.nextDouble() * 64 - 32, true)) {
                    teleportDelay = 0;
                    if (indirect) {
                        if (source.getEntity() instanceof LivingEntity attacker) setTarget(attacker);
                        return true;
                    }
                }
            }
        }
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        double k = random.nextInt(1000);
        if (k > 750) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 5);
        } else if (k > 500) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 5);
        } else if (k > 250) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 5);
        } else {
            dropItem(level, ModItems.GOLD_CHARM.get(), 5);
        }
        int rolls = random.nextInt(2 + looting);
        dropItem(level, ModItems.ASH.get(), 1);
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 99) {
                dropItem(level, ModItems.DRAGON_SHOVEL.get(), 1);
            } else if (i > 95) {
                dropItem(level, ModItems.SWORD_OF_THE_ABYSS.get(), 1);
            } else if (i > 90) {
                dropItem(level, ModItems.ABYSSAL_WHIP.get(), 1);
            } else if (i > 70) {
                dropItem(level, ModItems.DEATH_RUNE.get(), 50);
            } else if (i > 50) {
                dropItem(level, ModItems.BLOOD_RUNE.get(), 50);
            } else {
                dropItem(level, ModItems.AIR_RUNE.get(), 100);
            }
        }
    }
}
