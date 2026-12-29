package io.github.ike2117.wildycraft.world.teleport.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import net.minecraft.world.entity.player.Player;

/** The per-player data of the home teleport: a Forge capability or a NeoForge attachment. */
public final class HomeTeleportPlatform {
    private HomeTeleportPlatform() {
    }

    /** The player's data, created with defaults on first access. Never null. */
    @ExpectPlatform
    public static HomeTeleportData getData(Player player) {
        throw new AssertionError("Replaced by the platform implementation");
    }
}
