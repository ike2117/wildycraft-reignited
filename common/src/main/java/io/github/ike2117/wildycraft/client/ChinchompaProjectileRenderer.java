package io.github.ike2117.wildycraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.entity.ChinchompaProjectileEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
*///?}

/** 1.7.10 {@code RenderChinchompaProjectile}: draws the thrown chinchompa with the chinchompa model, nose first. */
//? if >=26.1 {
public class ChinchompaProjectileRenderer extends EntityRenderer<ChinchompaProjectileEntity, ArrowRenderState> {
    private static final Identifier TEXTURE = WildycraftMod.id("textures/entity/chinchompa.png");
//?} else {
/*public class ChinchompaProjectileRenderer extends EntityRenderer<ChinchompaProjectileEntity> {
    private static final ResourceLocation TEXTURE = WildycraftMod.id("textures/entity/chinchompa.png");
*///?}
    private final ModelPart model = ChinchompaModel.bake();

    public ChinchompaProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static void pose(PoseStack poseStack, float yRot, float xRot) {
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(xRot));
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.translate(0.0F, -21.5F / 16.0F, 0.0F);
    }

    //? if >=26.1 {
    @Override
    public ArrowRenderState createRenderState() {
        return new ArrowRenderState();
    }

    @Override
    public void extractRenderState(ChinchompaProjectileEntity entity, ArrowRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.xRot = entity.getXRot(partialTick);
        state.yRot = entity.getYRot(partialTick);
    }

    @Override
    public void submit(ArrowRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        pose(poseStack, state.yRot, state.xRot);
        collector.submitModelPart(this.model, poseStack, RenderTypes.entityCutout(TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
    //?} else {
    /*@Override
    public void render(ChinchompaProjectileEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        pose(poseStack, Mth.lerp(partialTick, entity.yRotO, entity.getYRot()),
                Mth.lerp(partialTick, entity.xRotO, entity.getXRot()));
        this.model.render(poseStack, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ChinchompaProjectileEntity entity) {
        return TEXTURE;
    }
    *///?}
}
