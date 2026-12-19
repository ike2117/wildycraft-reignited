package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.entity.mob.InadequacyBlastEntity;
import io.github.ike2117.wildycraft.WildycraftMod;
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


//? if >=1.21.2 {
public class InadequacyBlastRenderer extends ArrowRenderer<InadequacyBlastEntity, ArrowRenderState> {
    //? if >=1.21.11 {
    private final Identifier texture;
    //?} else {
    /*private final ResourceLocation texture;
    *///?}

    public InadequacyBlastRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.texture = WildycraftMod.id("textures/entity/mob/inadequacy_blast.png");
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
/*public class InadequacyBlastRenderer extends ArrowRenderer<InadequacyBlastEntity> {
    private final ResourceLocation texture;

    public InadequacyBlastRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.texture = WildycraftMod.id("textures/entity/mob/inadequacy_blast.png");
    }

    @Override
    public ResourceLocation getTextureLocation(InadequacyBlastEntity entity) {
        return this.texture;
    }
}
*///?}
