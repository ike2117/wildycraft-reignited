package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
*///?}

/**
 * Where the parts of one render call go: all of one render type, some with the glint of an enchanted item. Reused by its
 * owner, but holds buffers only from {@link #begin} to {@link #end}, which has to follow in any case. Nothing else may be drawn in between.
 *
 * <p>The glint is not the one of armor: that is pulled towards the camera like the flat armor layer, and only shows where
 * the depths match.
 */
final class PlateTarget {
    private int light;
    //? if >=26.1 {
    private SubmitNodeCollector out;
    private RenderType type;

    /** Says whether any part will have a glint, and whether any will not. */
    void begin(SubmitNodeCollector collector, RenderType renderType, int packedLight, boolean anyFoil, boolean anyPlain) {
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

    /^* Says whether any part will have a glint, and whether any will not. ^/
    void begin(MultiBufferSource buffers, RenderType type, int packedLight, boolean anyFoil, boolean anyPlain) {
        // A new object, so one for all parts. It has to come first: asking for the glint's buffer ends the batch of the type,
        // and with it any buffer handed out before. Asking for the type again right after it continues the same batch.
        shiny = anyFoil ? ItemRenderer.getFoilBufferDirect(buffers, type, false, true) : null;
        plain = anyPlain ? buffers.getBuffer(type) : null;
        light = packedLight;
    }

    void draw(ModelPart part, PoseStack stack, boolean foil) {
        VertexConsumer buffer = Objects.requireNonNull(foil ? shiny : plain, "begin was not told of such a part");
        part.render(stack, buffer, light, OverlayTexture.NO_OVERLAY);
    }

    void end() {
        plain = null;
        shiny = null;
    }
    *///?}
}
