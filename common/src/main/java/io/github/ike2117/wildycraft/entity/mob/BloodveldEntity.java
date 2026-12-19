package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class BloodveldEntity extends WildyMonster implements MorytaniaMob {
    public BloodveldEntity(EntityType<? extends BloodveldEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(270, 0.3, 22);
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        if (!super.onWildyAttack(level, target)) return false;
        heal(22);
        return true;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        double k = random.nextInt(1000);
        if (k > 998) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 991) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (k > 791) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 781) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 70) {
                dropItem(level, Items.GOLD_ORE, random.nextInt(3) + 1);
            } else if (i > 40) {
                dropItem(level, ModItems.BLOOD_RUNE.get(), random.nextInt(6) +5);
            } else if (i > 20) {
                dropItem(level, ModItems.FIRE_RUNE.get(), random.nextInt(6) +1);
            } else if (i > 8) {
                dropItem(level, Items.BONE, random.nextInt(6) + 1);
            } else {
                dropItem(level, ModItems.DARK_MYSTIC_BOOTS.get(), 1);
            }
        }
    }
}
