package io.github.ike2117.wildycraft.neoforge.prototype;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Prototype only: turns the crystal and moves three rings of its pieces around it. They are the models of ordinary blocks. */
public final class LandmarkHeartRenderer implements BlockEntityRenderer<LandmarkBlocks.HeartEntity, LandmarkHeartRenderer.Sight> {
    private static final int VIEW = 192;
    private static final double REACH = 9;
    private static final int SHARDS = 10;
    private static final float CRYSTAL = 1.3F;
    private static final List<Ring> RINGS = List.of(
            new Ring(7.1F, 17, 0, 0.75F, 1.35F, new int[]{9, 0, 5, 3, 9, 2, 4, 1, 9, 3, 5, 0}),
            new Ring(6.3F, -24, 25, -1.1F, 0.95F, new int[]{5, 4, 2, 5, 0, 4, 5}),
            new Ring(2.3F, 9, 0, -2.6F, 0.7F, new int[]{2, 4, 5, 2, 4}));

    /** Pieces that share a way around the crystal. speed is in degrees for each tick. */
    private record Ring(float radius, float tilt, float turn, float speed, float size, int[] pieces) {
    }

    public static final class Sight extends BlockEntityRenderState {
        private final List<BlockModelRenderState> crystal = new ArrayList<>();
        private final List<BlockModelRenderState> shards = new ArrayList<>();
        private float time;
    }

    private final BlockModelResolver models;
    private final BlockDisplayContext context = BlockDisplayContext.create();

    public LandmarkHeartRenderer(BlockEntityRendererProvider.Context context) {
        models = context.blockModelResolver();
    }

    @Override
    public Sight createRenderState() {
        Sight sight = new Sight();
        for (int i = 0; i < SHARDS; i++) {
            sight.shards.add(new BlockModelRenderState());
        }
        for (int i = 0; i < 3; i++) {
            sight.crystal.add(new BlockModelRenderState());
        }
        return sight;
    }

    @Override
    public void extractRenderState(LandmarkBlocks.HeartEntity heart, Sight sight, float partial, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(heart, sight, partial, camera, breaking);
        sight.time = heart.getLevel() == null ? 0 : heart.getLevel().getGameTime() % 72_000 + partial;
        for (int i = 0; i < SHARDS; i++) {
            models.update(sight.shards.get(i), LandmarkBlocks.state("landmark_shard", i), context);
        }
        for (int i = 0; i < 3; i++) {
            models.update(sight.crystal.get(i), LandmarkBlocks.state("landmark_crystal", i), context);
        }
    }

    @Override
    public void submit(Sight sight, PoseStack stack, SubmitNodeCollector out, CameraRenderState camera) {
        stack.pushPose();
        stack.translate(0.5, 0.5 + 0.22 * Mth.sin(sight.time * 0.05F), 0.5);
        for (Ring ring : RINGS) {
            submit(ring, sight, stack, out);
        }
        stack.mulPose(Axis.YP.rotationDegrees(sight.time * 1.4F));
        stack.scale(CRYSTAL, CRYSTAL, CRYSTAL);
        for (int i = 0; i < 3; i++) {
            stack.pushPose();
            stack.translate(-0.5, i == 0 ? 1 : i == 1 ? 0 : -2, -0.5);
            sight.crystal.get(i).submit(stack, out, sight.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
        stack.popPose();
    }

    private static void submit(Ring ring, Sight sight, PoseStack stack, SubmitNodeCollector out) {
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(ring.turn));
        stack.mulPose(Axis.ZP.rotationDegrees(ring.tilt));
        stack.mulPose(Axis.YP.rotationDegrees(sight.time * ring.speed));
        for (int i = 0; i < ring.pieces.length; i++) {
            int piece = ring.pieces[i];
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(i * 360F / ring.pieces.length));
            stack.translate(0, 0.25F * Mth.sin(sight.time * 0.07F + i * 2.1F), ring.radius);
            if (piece != 9) {
                // Slabs with a sign show it outwards. The others tumble.
                stack.mulPose(Axis.XP.rotationDegrees(sight.time * 0.9F + i * 70));
            }
            stack.scale(ring.size, ring.size, ring.size);
            stack.translate(-0.5, -0.5, -0.5);
            sight.shards.get(piece).submit(stack, out, sight.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
        stack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW;
    }

    @Override
    public AABB getRenderBoundingBox(LandmarkBlocks.HeartEntity heart) {
        return new AABB(heart.getBlockPos()).inflate(REACH);
    }
}
