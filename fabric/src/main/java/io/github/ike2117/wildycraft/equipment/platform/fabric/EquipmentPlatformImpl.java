package io.github.ike2117.wildycraft.equipment.platform.fabric;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Fabric has no multipart API; common code handles the Ender Dragon's vanilla parts. */
public final class EquipmentPlatformImpl {
    private EquipmentPlatformImpl() {
    }

    @Nullable
    public static Entity partParent(Entity entity) {
        return null;
    }

    public static double entityReach(Player player) {
        //? if >=1.21 {
        return player.entityInteractionRange();
        //?} else {
        /*return player.isCreative() ? 6.0 : 3.0;
        *///?}
    }

    @Nullable
    public static Entity[] parts(LivingEntity entity) {
        return null;
    }
}
