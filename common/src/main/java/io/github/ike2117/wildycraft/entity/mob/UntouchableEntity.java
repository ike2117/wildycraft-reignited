package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class UntouchableEntity extends WildyBoss implements DreamMonster {
    public UntouchableEntity(EntityType<? extends UntouchableEntity> type, Level level) {
        super(type, level, 3500, true);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(3500, 0.2, 250.0).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected float incoming(DamageSource source, float amount) {
        return source.is(DamageTypeTags.WITCH_RESISTANT_TO) ? amount * 2 : amount / 10;
    }

    @Override
    protected void encounterTick(ServerLevel server) {
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.MYCELIUM, getX(), getY() + 1.5, getZ(),
                150, 6, 0.75, 6, 0);
        for (Entity entity : server.getEntities(this, getBoundingBox().inflate(12, 3, 12))) {
            if (!(entity instanceof LivingEntity)) entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.85, 1, 0.85));
        }
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int rolls = 1 + random.nextInt(1 + WildyLoot.looting(level, source));
        dropItem(level, ModItems.ASTRAL_SHARDS.get(), 3 + random.nextInt(2));
        dropItem(level, ModItems.LUNAR_LEATHER.get(), 5 + random.nextInt(3));
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 95) {
                dropItem(level, ModItems.LUNAR_RING.get(), 1);
            } else if (j > 80) {
                dropItem(level, ModItems.ASTRAL_RUNE.get(), 20);
            } else if (j > 73) {
                dropItem(level, ModItems.LUNAR_STAFF.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.BRAZIER.get(), 1);
            } else if (j > 40) {
                dropItem(level, ModItems.COOKED_SWORDFISH.get(), 5);
            } else if (j > 20) {
                dropItem(level, Blocks.DIAMOND_BLOCK, 2);
            } else if (j > 10){
                dropItem(level, Items.GOLDEN_APPLE, 1);
            } else {
                dropItem(level, Items.EMERALD, random.nextInt(3) + 2);
            }
        }
    }
}
