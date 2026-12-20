package io.github.ike2117.wildycraft.client.prayer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;

/** Draws the active overhead prayer as a full-bright, camera-facing icon above a player's head and name. */
public final class OverheadRenderer {
    public static final int ICONS = 6;
    private static final Identifier TEXTURE = WildycraftMod.id("textures/entity/prayer_overheads.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityCutout(TEXTURE);
    private static final float SIZE = 0.55F;
    private static final IconQuad[] QUADS = new IconQuad[ICONS];

    static {
        for (int i = 0; i < ICONS; i++) {
            QUADS[i] = new IconQuad(i / (float) ICONS, (i + 1) / (float) ICONS);
        }
    }

    private OverheadRenderer() {
    }

    /** The synced overhead icon of a player entity on the client. */
    public static int overheadOf(Avatar entity) {
        if (!(entity instanceof Player player)) {
            return 0;
        }
        return PrayerPlatform.getPrayerData(player).overhead();
    }

    public static void submitOverhead(AvatarRenderState state, int overhead, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        // A camera that was never initialized means an off-world render (the inventory paper doll): no overhead there.
        if (overhead < 1 || overhead > ICONS || state.isInvisible || !camera.initialized) {
            return;
        }
        float lift = state.nameTag != null ? 0.85F : 0.55F;
        poseStack.pushPose();
        poseStack.translate(0.0F, state.boundingBoxHeight + lift, 0.0F);
        poseStack.mulPose(camera.orientation);
        poseStack.scale(SIZE, SIZE, SIZE);
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, QUADS[overhead - 1]);
        poseStack.popPose();
    }

    /** One icon's quad; immutable, so a single instance per icon serves every frame without allocating. */
    private static final class IconQuad implements SubmitNodeCollector.CustomGeometryRenderer {
        private final float u0;
        private final float u1;

        IconQuad(float u0, float u1) {
            this.u0 = u0;
            this.u1 = u1;
        }

        @Override
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            vertex(buffer, pose, -0.5F, -0.5F, u0, 1.0F);
            vertex(buffer, pose, 0.5F, -0.5F, u1, 1.0F);
            vertex(buffer, pose, 0.5F, 0.5F, u1, 0.0F);
            vertex(buffer, pose, -0.5F, 0.5F, u0, 0.0F);
        }

        private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
            buffer.addVertex(pose, x, y, 0.0F)
                    .setColor(-1)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }
}
