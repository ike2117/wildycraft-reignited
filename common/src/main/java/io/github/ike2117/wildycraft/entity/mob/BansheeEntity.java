package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class BansheeEntity extends WildyMonster {
    public BansheeEntity(EntityType<? extends BansheeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(90, 0.3, 10);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (tickCount % 11 == 1) heal(1);
            SlayerAura.apply(server, this, ModItems.EARMUFFS.get());
        }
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
        } else if (k > 791) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (k > 781) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 70) {
                dropItem(level, Items.STONE, random.nextInt(24) + 4);
            } else if (i > 60) {
                dropItem(level, ModItems.AIR_RUNE.get(), 3);
            } else if (i > 45) {
                dropItem(level, Items.IRON_ORE, 1);
            } else if (i > 37) {
                dropItem(level, ModItems.COSMIC_RUNE.get(), 1);
            } else if (i > 29) {
                dropItem(level, ModItems.FIRE_RUNE.get(), 2);
            } else if (i > 8) {
                dropItem(level, Items.EXPERIENCE_BOTTLE, 3);
            } else {
                dropItem(level, ModItems.DARK_MYSTIC_GLOVES.get(), 1);
            }
        }
    }
}
