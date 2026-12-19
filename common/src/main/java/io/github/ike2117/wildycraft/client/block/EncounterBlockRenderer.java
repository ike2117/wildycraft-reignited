package io.github.ike2117.wildycraft.client.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if >=26.1 {
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}

/**
 * Draws a 1.7.10 tile entity model the way its TileEntitySpecialRenderer did: moved to {@code (0.5, yOffset, 0.5)}
 * of the block, turned {@code yRot} degrees, flipped upright with {@code glScalef(1, -1, -1)} and scaled by
 * {@code scale}, where 1 is the usual 1/16 block per model unit. Each frame the parts are posed from one value of the
 * block entity, such as the Box Trap's closing time.
 */
//? if >=26.1 {
public class EncounterBlockRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, EncounterBlockRenderer.State> {
//?} else {
/*public class EncounterBlockRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
*///?}
    /** The values of one block entity that its drawing depends on. */
    public interface Look<T> {
        /** The texture path under the {@code wildycraft} namespace. */
        String texture(T blockEntity);

        /** The value the parts are posed from. */
        default float anim(T blockEntity) {
            return 0F;
        }

        /** The turn around the vertical axis, in degrees. */
        default float yRot(T blockEntity) {
            return 0F;
        }
    }

    private final Look<T> look;
    private final float yOffset;
    private final float scale;
    //? if >=26.1 {
    private final PosedModel model;
    //?} else {
    /*private final ModelPart root;
    private final BiConsumer<ModelPart, Float> pose;
    *///?}

    public EncounterBlockRenderer(ModelPart root, BiConsumer<ModelPart, Float> pose, Look<T> look, float yOffset,
                                  float scale) {
        this.look = look;
        this.yOffset = yOffset;
        this.scale = scale;
        //? if >=26.1 {
        this.model = new PosedModel(root, pose);
        //?} else {
        /*this.root = root;
        this.pose = pose;
        *///?}
    }

    private void transform(PoseStack poseStack, float yRot) {
        poseStack.translate(0.5F, yOffset, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        poseStack.scale(scale, -scale, -scale);
    }

    //? if >=26.1 {
    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T blockEntity, State state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.texture = WildycraftMod.id(look.texture(blockEntity));
        state.anim = look.anim(blockEntity);
        state.yRot = look.yRot(blockEntity);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        transform(poseStack, state.yRot);
        collector.submitModel(model, state.anim, poseStack, RenderTypes.entityCutout(state.texture), state.lightCoords,
                OverlayTexture.NO_OVERLAY, -1, null, 0, state.breakProgress);
        poseStack.popPose();
    }

    /** What {@link #submit} needs of one block entity. */
    public static class State extends BlockEntityRenderState {
        Identifier texture;
        float anim;
        float yRot;
    }

    /** The model posed when the frame is drawn, since submitted models are drawn later. */
    private static final class PosedModel extends Model<Float> {
        private final BiConsumer<ModelPart, Float> pose;

        PosedModel(ModelPart root, BiConsumer<ModelPart, Float> pose) {
            super(root, (Function<Identifier, net.minecraft.client.renderer.rendertype.RenderType>) RenderTypes::entityCutout);
            this.pose = pose;
        }

        @Override
        public void setupAnim(Float anim) {
            super.setupAnim(anim);
            pose.accept(root(), anim);
        }
    }
    //?} else {
    /*@Override
    public void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light,
                       int overlay) {
        root.getAllParts().forEach(ModelPart::resetPose);
        pose.accept(root, look.anim(blockEntity));
        poseStack.pushPose();
        transform(poseStack, look.yRot(blockEntity));
        root.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(WildycraftMod.id(look.texture(blockEntity)))),
                light, overlay);
        poseStack.popPose();
    }
    *///?}
}
