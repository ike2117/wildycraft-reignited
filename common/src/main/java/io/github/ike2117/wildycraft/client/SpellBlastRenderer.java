package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
//?}
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** Renderer for the eight Wildycraft spell blast projectiles, reusing vanilla's arrow geometry. */
//? if >=1.21.2 {
public class SpellBlastRenderer extends ArrowRenderer<SpellBlastEntity, ArrowRenderState> {
    //? if >=1.21.11 {
    private final Identifier texture;
    //?} else {
    /*private final ResourceLocation texture;
    *///?}

    public SpellBlastRenderer(EntityRendererProvider.Context context, SpellElement element) {
        super(context);
        this.texture = element.texture();
    }

    @Override
    public ArrowRenderState createRenderState() {
        return new ArrowRenderState();
    }

    @Override
    //? if >=1.21.11 {
    protected Identifier getTextureLocation(ArrowRenderState state) {
    //?} else {
    /*protected ResourceLocation getTextureLocation(ArrowRenderState state) {
    *///?}
        return this.texture;
    }
}
//?} else {
/*public class SpellBlastRenderer extends ArrowRenderer<SpellBlastEntity> {
    private final ResourceLocation texture;

    public SpellBlastRenderer(EntityRendererProvider.Context context, SpellElement element) {
        super(context);
        this.texture = element.texture();
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBlastEntity entity) {
        return this.texture;
    }
}
*///?}
