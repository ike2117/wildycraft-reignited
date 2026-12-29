package io.github.ike2117.wildycraft.client.teleport;

import org.jetbrains.annotations.Nullable;

/** Where a player's home teleport pose is while they are drawn: on their render state from 26.1, before that on their model. */
public interface HomeTeleportRenderState {
    @Nullable
    HomePose wildycraft$homePose();

    void wildycraft$setHomePose(@Nullable HomePose pose);
}
