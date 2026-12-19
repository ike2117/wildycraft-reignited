package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class DesertWolfEntity extends WildyHound {
    public DesertWolfEntity(EntityType<? extends DesertWolfEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(68, 0.4, 12);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() != null && !(source.getEntity() instanceof Player)
                && !source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) amount = (amount + 1) / 2;
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, CamelEntity.class, 200, true, false, null));
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = random.nextInt(2) + 1 + random.nextInt(1 + looting);
        for (int roll = 0; roll < rolls; ++roll) {
            dropItem(level, ModItems.RAW_UGTHANKI_MEAT.get(), 1);
            double i = random.nextInt(100);
            if (i > 70) {
                dropItem(level, Items.SUGAR_CANE, 1);
            } else {
                dropItem(level, Items.BONE, 1);
            }
        }
    }
}
