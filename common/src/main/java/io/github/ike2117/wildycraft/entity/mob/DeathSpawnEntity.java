package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.level.Level;

public final class DeathSpawnEntity extends WildyMonster implements WildyDemon, MorytaniaMob {
    public DeathSpawnEntity(EntityType<? extends DeathSpawnEntity> type, Level level) {
        super(type, level);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 0, false, false,
                //? if >=1.21.2 {
                (target, server) -> !(target instanceof DeathSpawnEntity || target instanceof NechryaelEntity)));
                //?} else {
                /*target -> !(target instanceof DeathSpawnEntity || target instanceof NechryaelEntity)));
                *///?}
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(50, 0.3, 10);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > 400) discard();
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
    }
}
