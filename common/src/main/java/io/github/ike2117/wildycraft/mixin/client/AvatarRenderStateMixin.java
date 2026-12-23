package io.github.ike2117.wildycraft.mixin.client;

//? if >=26.1 {
import io.github.ike2117.wildycraft.client.prayer.AltarPose;
import io.github.ike2117.wildycraft.client.equipment.ScytheRenderState;
import io.github.ike2117.wildycraft.client.equipment.ScytheSwingPose;
import io.github.ike2117.wildycraft.client.prayer.AltarRenderState;
import io.github.ike2117.wildycraft.client.prayer.OverheadRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Carries the altar pose and overhead prayer icon from extraction to submission (render states are plain data holders). */
@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateMixin implements OverheadRenderState, AltarRenderState, ScytheRenderState {
    @Unique
    private final ScytheSwingPose wildycraft$scythe = new ScytheSwingPose();

    @Override
    public ScytheSwingPose wildycraft$scythePose() {
        return wildycraft$scythe;
    }

    @Unique
    private final AltarPose wildycraft$pose = new AltarPose();

    @Override
    public AltarPose wildycraft$altarPose() {
        return wildycraft$pose;
    }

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
//?}
