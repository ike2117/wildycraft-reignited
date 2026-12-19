package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class GhoulEntity extends WildyMonster implements MorytaniaMob {
    public GhoulEntity(EntityType<? extends GhoulEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(50, 0.3, 7);
    }

    private boolean retreating;

    @Override
    public void tick() {
        super.tick();
        if (getHealth() < 10) retreating = true;
        if (getHealth() > 30) retreating = false;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 8, 0.9, 0.9) {
            @Override
            public boolean canUse() {
                return retreating && super.canUse();
            }
        });
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 998) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 991) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 791) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (charmRoll > 781) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 17) {
                dropItem(level, Items.ROTTEN_FLESH, random.nextInt(6) + 2);
            } else if (i > 7) {
                dropItem(level, ModItems.WOLFBANE_DAGGER.get(), 1);
            } else {
                dropItem(level, ModItems.SAPPHIRE.get(), 1);
            }
        }
    }
}
