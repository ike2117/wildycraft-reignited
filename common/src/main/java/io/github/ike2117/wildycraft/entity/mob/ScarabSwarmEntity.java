package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class ScarabSwarmEntity extends WildyMonster {
    public ScarabSwarmEntity(EntityType<? extends ScarabSwarmEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(50, 0.3, 4);
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        if (!super.onWildyAttack(level, target)) return false;
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 10, true, true));
        }
        return true;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 960) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 950) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 930) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (charmRoll > 900) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
    }
}
