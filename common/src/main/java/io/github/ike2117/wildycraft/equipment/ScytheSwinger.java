package io.github.ike2117.wildycraft.equipment;

import org.jetbrains.annotations.Nullable;

/**
 * Implemented by every player through {@code PlayerMixin}: the one scythe swing the server has in progress for this
 * player, and when it last showed one. Both go away with the player object, on death, respawn and logout.
 */
public interface ScytheSwinger {
    @Nullable
    ScytheSwing wildycraft$getSwing();

    void wildycraft$setSwing(@Nullable ScytheSwing swing);

    long wildycraft$getLastSwing();

    void wildycraft$setLastSwing(long gameTime);
}
