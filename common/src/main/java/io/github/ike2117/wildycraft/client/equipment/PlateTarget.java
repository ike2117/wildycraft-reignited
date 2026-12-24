package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
*///?}

/**
 * Where the parts of one render call go: all of one render type, some with the glint of an enchanted item. Reused by its
 * owner, but holds buffers only from {@link #begin} to {@link #end}. Nothing else may be drawn in between.
 *
 * <p>The glint is not the one of armor: that is pulled towards the camera like the flat armor layer, and only shows where
 * the depths match.
 */
final class PlateTarget {
    private int light;
    //? if >=26.1 {
    private SubmitNodeCollector out;
    private RenderType type;

    /** {@code glint} says whether any part will have one. */
    void begin(SubmitNodeCollector collector, RenderType renderType, int packedLight, boolean glint) {
        out = collector;
        type = renderType;
        light = packedLight;
    }

    void draw(ModelPart part, PoseStack stack, boolean foil) {
        out.submitModelPart(part, stack, type, light, OverlayTexture.NO_OVERLAY, null, false, foil);
    }

    void end() {
        out = null;
        type = null;
    }
    //?} else {
    /*private VertexConsumer plain;
    private VertexConsumer shiny;

    /^* {@code glint} says whether any part will have one. ^/
    void begin(MultiBufferSource buffers, RenderType type, int packedLight, boolean glint) {
        // A new object, so one for all parts. It comes first: asking for the glint's buffer ends the batch of the type,
        // and with it any buffer handed out before. Asking for the type again right after it continues the same batch.
        shiny = glint ? ItemRenderer.getFoilBufferDirect(buffers, type, false, true) : null;
        plain = buffers.getBuffer(type);
        light = packedLight;
    }

    void draw(ModelPart part, PoseStack stack, boolean foil) {
        part.render(stack, foil ? shiny : plain, light, OverlayTexture.NO_OVERLAY);
    }

    void end() {
        plain = null;
        shiny = null;
    }
    *///?}
}
