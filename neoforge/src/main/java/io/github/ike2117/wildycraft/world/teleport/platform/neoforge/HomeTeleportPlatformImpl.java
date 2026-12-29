package io.github.ike2117.wildycraft.world.teleport.platform.neoforge;

import io.github.ike2117.wildycraft.neoforge.NeoForgeHomeTeleport;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import net.minecraft.world.entity.player.Player;

/** NeoForge side of {@code HomeTeleportPlatform}: a player attachment. */
public final class HomeTeleportPlatformImpl {
    private HomeTeleportPlatformImpl() {
    }

    public static HomeTeleportData getData(Player player) {
        return player.getData(NeoForgeHomeTeleport.DATA);
    }
}
