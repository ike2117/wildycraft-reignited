package io.github.ike2117.wildycraft.client.prayer;

/** Added to {@code AvatarRenderState} by a mixin: the overhead prayer icon (0 none, 1-6) to draw above the player. */
public interface OverheadRenderState {
    int wildycraft$overhead();

    void wildycraft$setOverhead(int overhead);
}
