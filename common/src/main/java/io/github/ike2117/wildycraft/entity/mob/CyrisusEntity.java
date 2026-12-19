package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public final class CyrisusEntity extends WildyMerchant implements DreamMonster {
    public CyrisusEntity(EntityType<? extends CyrisusEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1390, 0.4, 120);
    }
}
