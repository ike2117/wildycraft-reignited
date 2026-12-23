package io.github.ike2117.wildycraft.equipment;

import org.jetbrains.annotations.Nullable;

/**
 * Implemented by every player through {@code PlayerMixin}: the one scythe swing the server has in progress for this
 * player, when they last swung, and when other players were last shown an attack. All of it goes away with the player
 * object, on death, respawn and logout.
 */
public interface ScytheSwinger {
    @Nullable
    ScytheSwing wildycraft$getSwing();

    void wildycraft$setSwing(@Nullable ScytheSwing swing);

    long wildycraft$getLastSwing();

    void wildycraft$setLastSwing(long gameTime);

    long wildycraft$getLastShownAttack();

    void wildycraft$setLastShownAttack(long gameTime);

    /** If this player has swapped to or from a scythe since their last tick, does now what the next tick would. */
    void wildycraft$settleSwap();
}
