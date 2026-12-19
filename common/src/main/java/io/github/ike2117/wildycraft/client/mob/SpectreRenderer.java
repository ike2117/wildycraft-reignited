package io.github.ike2117.wildycraft.client.mob;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.entity.mob.AberrantSpectreEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.client.model.EntityModel;
import net.minecraft.resources.ResourceLocation;
*///?}

/** The second pass of RenderAberrantSpectre scrolls both UV axes by 0.01 per tick. */
public final class SpectreRenderer extends WildyMobRenderer<AberrantSpectreEntity> {
    public SpectreRenderer(EntityRendererProvider.Context context) {
        super(context, new SpectreMobModel(), fixed("textures/entity/mob/aberrant_spectre.png"), 0.5F);
        addLayer(new EnergySwirlLayer<>(this) {
            private final SpectreMobModel glow = new SpectreMobModel(true);

            @Override
            protected float xOffset(float age) { return age * 0.01F; }

            //? if >=26.1 {
            @Override
            protected boolean isPowered(WildyMobRenderState state) { return !state.isInvisible; }

            @Override
            protected WildyMobModel model() { return glow; }

            @Override
            protected Identifier getTextureLocation() {
            //?} else {
            /*@Override
            @SuppressWarnings("unchecked")
            protected EntityModel<AberrantSpectreEntity> model() {
                return (EntityModel<AberrantSpectreEntity>) (Object) glow;
            }

            @Override
            protected ResourceLocation getTextureLocation() {
            *///?}
                return WildycraftMod.id("textures/entity/mob/aberrant_spectre_glow.png");
            }
        });
    }
}
