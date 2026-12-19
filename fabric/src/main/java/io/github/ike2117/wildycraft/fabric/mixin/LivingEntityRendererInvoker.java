package io.github.ike2117.wildycraft.fabric.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes {@code LivingEntityRenderer.addLayer} for adding the worn accessory layer to players. */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererInvoker {
    @Invoker("addLayer")
    @SuppressWarnings("rawtypes")
    boolean wildycraft$addLayer(RenderLayer layer);
}
