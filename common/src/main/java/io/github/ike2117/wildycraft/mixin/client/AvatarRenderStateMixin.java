package io.github.ike2117.wildycraft.mixin.client;

import io.github.ike2117.wildycraft.client.prayer.OverheadRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Carries the overhead prayer icon from extraction to submission (render states are plain data holders). */
@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateMixin implements OverheadRenderState {
    @Unique
    private int wildycraft$overhead;

    @Override
    public int wildycraft$overhead() {
        return wildycraft$overhead;
    }

    @Override
    public void wildycraft$setOverhead(int overhead) {
        wildycraft$overhead = overhead;
    }
}
