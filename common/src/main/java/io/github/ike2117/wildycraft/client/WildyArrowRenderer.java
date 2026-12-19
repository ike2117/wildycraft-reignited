package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.entity.WildyArrowEntity;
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

/** Renderer for the Rune Arrow and the Magic Arrow, reusing vanilla's arrow geometry with their 1.7.10 textures. */
//? if >=1.21.2 {
public class WildyArrowRenderer<E extends WildyArrowEntity> extends ArrowRenderer<E, ArrowRenderState> {
    //? if >=1.21.11 {
    private final Identifier texture;
    //?} else {
    /*private final ResourceLocation texture;
    *///?}

    public WildyArrowRenderer(EntityRendererProvider.Context context, String texturePath) {
        super(context);
        this.texture = WildycraftMod.id(texturePath);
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
/*public class WildyArrowRenderer<E extends WildyArrowEntity> extends ArrowRenderer<E> {
    private final ResourceLocation texture;

    public WildyArrowRenderer(EntityRendererProvider.Context context, String texturePath) {
        super(context);
        this.texture = WildycraftMod.id(texturePath);
    }

    @Override
    public ResourceLocation getTextureLocation(E entity) {
        return this.texture;
    }
}
*///?}
