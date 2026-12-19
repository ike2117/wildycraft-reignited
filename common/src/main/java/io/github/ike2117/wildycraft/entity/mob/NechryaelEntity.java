package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class NechryaelEntity extends WildyMonster implements WildyDemon, MorytaniaMob {
    public NechryaelEntity(EntityType<? extends NechryaelEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(650, 0.3, 70);
    }

    private int nextSummon;

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (tickCount >= nextSummon) {
            DeathSpawnEntity spawn = new DeathSpawnEntity(ModEntities.DEATH_SPAWN.get(), level);
            spawn.setPos(position());
            level.addFreshEntity(spawn);
            nextSummon = tickCount + 60;
        }
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        double k = random.nextInt(1000);
        if (k > 998) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 991) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 951) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (k > 921) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 85) {
                dropItem(level, Items.BONE, random.nextInt(2) + 4);
            } else if (i > 65) {
                dropItem(level, ModItems.RAW_SWORDFISH.get(), 3);
            } else if (i > 45) {
                dropItem(level, Items.GOLD_ORE, 5);
            } else if (i > 37) {
                dropItem(level, Items.DIAMOND, 1);
            } else if (i > 29) {
                dropItem(level, Items.GOLDEN_APPLE, 1);
            } else if (i > 8) {
                dropItem(level, Items.EXPERIENCE_BOTTLE, 7);
            } else {
                dropItem(level, ModItems.DARK_MYSTIC_ROBE_TOP.get(), 1);
            }
        }
    }
}
