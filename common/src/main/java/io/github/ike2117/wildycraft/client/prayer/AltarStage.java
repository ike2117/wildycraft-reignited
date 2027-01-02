package io.github.ike2117.wildycraft.client.prayer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import io.github.ike2117.wildycraft.client.teleport.HomeRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;
//? if >=26.1 {
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}

/** Draws the light and the offering of one gesture for one frame. From 26.1 the game gets to the shapes later, so no two gestures share one. */
final class AltarStage {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float ITEM_SIZE = 1.05F;
    /** An item lying on the ground is drawn this much above its place. */
    private static final float ITEM_LIFT = 0.2F;

    private final HomeCanvas canvas = new HomeCanvas();
    private final AltarScene scene = new AltarScene();
    private final AltarRibbon ribbon = new AltarRibbon();
    private final AltarStar star = new AltarStar();
    private final Vector3d eye = new Vector3d();
    private final Quaternionf turn = new Quaternionf();
    //? if >=26.1 {
    private final ItemStackRenderState item = new ItemStackRenderState();
    private final LayerPainter[] painters = new LayerPainter[Layer.values().length];

    AltarStage() {
        for (Layer layer : Layer.values()) {
            painters[layer.ordinal()] = new LayerPainter(layer);
        }
    }
    //?}

    AltarScene scene() {
        return scene;
    }

    /** Works out all shapes and moves the stack to the altar. */
    private void prepare(boolean offering, PoseStack stack, Vec3 camera, Vector3d right, Vector3d up, Vector3d altar) {
        canvas.begin(eye.set(camera.x - altar.x, camera.y - altar.y, camera.z - altar.z), right, up);
        if (offering) {
            ribbon.draw(canvas, scene);
        } else {
            star.draw(canvas, scene);
        }
        stack.pushPose();
        stack.translate(altar.x - camera.x, altar.y - camera.y, altar.z - camera.z);
    }

    private void placeItem(PoseStack stack, Vector3d at, float size) {
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(turn.rotationY((float) scene.itemTurn()));
        stack.mulPose(turn.rotationX((float) scene.itemTilt()));
        stack.scale(size * ITEM_SIZE, size * ITEM_SIZE, size * ITEM_SIZE);
        stack.translate(0, -ITEM_LIFT, 0);
    }

    //? if >=26.1 {
    void submit(boolean offering, ItemStack offered, ClientLevel level, PoseStack stack, SubmitNodeCollector collector, Vec3 camera,
            Vector3d right, Vector3d up, Vector3d altar, boolean shaderPack) {
        float size = (float) scene.itemSize();
        prepare(offering, stack, camera, right, up, altar);
        for (LayerPainter painter : painters) {
            if (!canvas.isEmpty(painter.layer)) {
                collector.order(painter.layer.ordinal()).submitCustomGeometry(stack, HomeRenderTypes.of(painter.layer, shaderPack), painter);
            }
        }
        if (size > 0 && !offered.isEmpty()) {
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(item, offered, ItemDisplayContext.GROUND, level, null, 0);
            placeItem(stack, scene.item, size);
            item.submit(stack, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        }
        stack.popPose();
    }

    /** Draws one layer when the game gets to it. */
    private final class LayerPainter implements SubmitNodeCollector.CustomGeometryRenderer {
        private final Layer layer;

        private LayerPainter(Layer layer) {
            this.layer = layer;
        }

        @Override
        public void render(PoseStack.Pose at, VertexConsumer out) {
            canvas.draw(layer, at, out, FULL_BRIGHT);
        }
    }
    //?} else {
    /*void render(boolean offering, ItemStack offered, ClientLevel level, PoseStack stack, MultiBufferSource.BufferSource buffers,
            Vec3 camera, Vector3d right, Vector3d up, Vector3d altar) {
        float size = (float) scene.itemSize();
        prepare(offering, stack, camera, right, up, altar);
        if (size > 0 && !offered.isEmpty()) {
            stack.pushPose();
            placeItem(stack, scene.item, size);
            Minecraft.getInstance().getItemRenderer().renderStatic(offered, ItemDisplayContext.GROUND, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    stack, buffers, level, 0);
            stack.popPose();
            buffers.endBatch();
        }
        for (Layer layer : HomeCanvas.LAYERS) {
            if (!canvas.isEmpty(layer)) {
                RenderType type = HomeRenderTypes.of(layer, false);
                canvas.draw(layer, stack.last(), buffers.getBuffer(type), FULL_BRIGHT);
                buffers.endBatch(type);
            }
        }
        stack.popPose();
    }
    *///?}
}
