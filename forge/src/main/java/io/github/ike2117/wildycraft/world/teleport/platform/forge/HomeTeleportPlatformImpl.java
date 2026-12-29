package io.github.ike2117.wildycraft.world.teleport.platform.forge;

import io.github.ike2117.wildycraft.forge.ForgeHomeTeleport;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import net.minecraft.world.entity.player.Player;

/** Forge side of {@code HomeTeleportPlatform}: a player capability. */
public final class HomeTeleportPlatformImpl {
    private HomeTeleportPlatformImpl() {
    }

    public static HomeTeleportData getData(Player player) {
        return ForgeHomeTeleport.get(player);
    }
}
