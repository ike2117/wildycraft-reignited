package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.player.WildyPlayerState;

/** Implemented on every player by {@code PlayerMixin}, which keeps the state in a field of the entity. */
public interface PlayerStateHolder {
    WildyPlayerState wildycraft$playerState();
}
