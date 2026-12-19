package io.github.ike2117.wildycraft.client.mob;

// From 26.1 renderers draw from a render state; before it, they read the entity directly and this file is empty.
//? if >=26.1 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** The render state of a {@link WildyMobRenderer}: the gathered animation values, texture, and scale. */
public class WildyMobRenderState extends LivingEntityRenderState {
    public final MobAnimState anim = new MobAnimState();
    public Identifier texture;
    public float scale = 1.0F;
    public boolean translucent;
}
//?}
