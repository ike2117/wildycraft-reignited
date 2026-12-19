package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public final class ADoubtEntity extends WildyBoss implements DreamMonster {
    public ADoubtEntity(EntityType<? extends ADoubtEntity> type, Level level) {
        super(type, level, 500, false);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(500, 0.5, 80.0);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
    }
}
