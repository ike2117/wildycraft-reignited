package io.github.ike2117.wildycraft.equipment.platform.neoforge;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/** NeoForge's {@link PartEntity}, which modded mobs with several hitboxes are built on. */
public final class EquipmentPlatformImpl {
    private EquipmentPlatformImpl() {
    }

    @Nullable
    public static Entity partParent(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : null;
    }

    public static double entityReach(Player player) {
        return player.entityInteractionRange();
    }

    @Nullable
    public static Entity[] parts(LivingEntity entity) {
        return entity.isMultipartEntity() ? entity.getParts() : null;
    }
}
