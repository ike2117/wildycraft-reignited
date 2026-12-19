package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class DelrithEntity extends WildyBoss implements WildyDemon {
    public DelrithEntity(EntityType<? extends DelrithEntity> type, Level level) {
        super(type, level, 150, false);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(150, 0.3, 17.0);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int rolls = 1 + random.nextInt(1 + WildyLoot.looting(level, source));
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 70) {
                dropItem(level, ModItems.SILVERLIGHT.get(), 1);
            }
        }
    }
}
