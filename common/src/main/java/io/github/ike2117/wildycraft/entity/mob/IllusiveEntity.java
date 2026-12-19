package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class IllusiveEntity extends WildyBoss implements DreamMonster {
    public IllusiveEntity(EntityType<? extends IllusiveEntity> type, Level level) {
        super(type, level, 1400, true);
        addRangedGoal(0.51, 15, 30);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1400, 0.5, 40.0);
    }

    @Override
    protected void encounterTick(ServerLevel server) {
        if (tickCount % 80 == 0) randomTeleport(getX() + (random.nextDouble() - 0.5) * 12,
                getY() + random.nextInt(4), getZ() + (random.nextDouble() - 0.5) * 12, true);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        for (LivingEntity victim : nearby(12, 6)) arrow(victim, 37, 1);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int rolls = 1 + random.nextInt(1 + WildyLoot.looting(level, source));
        dropItem(level, ModItems.TROPHY.get(), 1);
        dropItem(level, ModItems.ASTRAL_SHARDS.get(), 2 + random.nextInt(1));
        dropItem(level, ModItems.LUNAR_LEATHER.get(), 4 + random.nextInt(2));
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 96) {
                dropItem(level, ModItems.LUNAR_RING.get(), 1);
            } else if (j > 80) {
                dropItem(level, ModItems.ASTRAL_RUNE.get(), 10);
            } else if (j > 75) {
                dropItem(level, ModItems.LUNAR_STAFF.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.BRAZIER.get(), 1);
            } else if (j > 40) {
                dropItem(level, ModItems.COOKED_SWORDFISH.get(), 3);
            } else if (j > 20) {
                dropItem(level, Blocks.DIAMOND_BLOCK, 1);
            } else if (j > 10){
                dropItem(level, Items.GOLDEN_APPLE, 1);
            } else {
                dropItem(level, Items.EMERALD, random.nextInt(2) + 1);
            }
        }
    }
}
