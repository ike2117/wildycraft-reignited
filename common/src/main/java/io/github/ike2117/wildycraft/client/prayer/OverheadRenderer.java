package io.github.ike2117.wildycraft.client.prayer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Avatar;
//?} else {
/*import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
*///?}
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;

/**
 * Draws the active overhead prayer as a full-bright, camera-facing icon above a player's head and name. From 26.1 the
 * player renderer submits it (see AvatarRendererMixin); before that each loader's after-entities world render event
 * calls {@link #renderWorld}, which never runs for the inventory paper doll.
 */
public final class OverheadRenderer {
    public static final int ICONS = 6;
    //? if >=26.1 {
    private static final Identifier TEXTURE = WildycraftMod.id("textures/entity/prayer_overheads.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityCutout(TEXTURE);
    //?} else {
    /*private static final ResourceLocation TEXTURE = WildycraftMod.id("textures/entity/prayer_overheads.png");
    private static final RenderType RENDER_TYPE = RenderType.entityCutout(TEXTURE);
    /^* Players further than this from the camera get no icon, like vanilla name tags. ^/
    private static final double MAX_DISTANCE_SQ = 64.0 * 64.0;
    /^* Upper bound on players checked per frame, set well above any real player count so nobody nearby is skipped. ^/
    private static final int MAX_PLAYERS = 4096;
    *///?}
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
    public static int overheadOf(Object entity) {
        if (!(entity instanceof Player player)) {
            return 0;
        }
        return PrayerPlatform.getPrayerData(player).overhead();
    }

    //? if >=26.1 {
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
    //?} else {
    /*/^*
     * Draws every visible player's overhead icon. {@code poseStack} is the level's camera-relative stack as the loader
     * passes it after entities; the icons are flushed before returning.
     ^/
    public static void renderWorld(PoseStack poseStack, MultiBufferSource.BufferSource buffers, Camera camera,
            float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.options.hideGui) {
            return;
        }
        List<AbstractClientPlayer> players = level.players();
        boolean drew = false;
        for (int i = 0; i < players.size() && i < MAX_PLAYERS; i++) {
            drew |= renderPlayer(mc, players.get(i), poseStack, buffers, camera, partialTick);
        }
        if (drew) {
            buffers.endBatch(RENDER_TYPE);
        }
    }

    private static boolean renderPlayer(Minecraft mc, AbstractClientPlayer player, PoseStack poseStack,
            MultiBufferSource buffers, Camera camera, float partialTick) {
        int overhead = overheadOf(player);
        boolean firstPersonSelf = player == camera.getEntity() && !camera.isDetached();
        if (overhead < 1 || overhead > ICONS || firstPersonSelf || player.isInvisibleTo(mc.player)) {
            return false;
        }
        Vec3 cameraPos = camera.getPosition();
        double x = Mth.lerp(partialTick, player.xo, player.getX()) - cameraPos.x;
        double y = Mth.lerp(partialTick, player.yo, player.getY()) - cameraPos.y;
        double z = Mth.lerp(partialTick, player.zo, player.getZ()) - cameraPos.z;
        if (x * x + y * y + z * z > MAX_DISTANCE_SQ) {
            return false;
        }
        // Other players show a name tag, which the icon sits above.
        float lift = player != camera.getEntity() && Minecraft.renderNames() ? 0.85F : 0.55F;
        poseStack.pushPose();
        poseStack.translate(x, y + player.getBbHeight() + lift, z);
        poseStack.mulPose(camera.rotation());
        //? if >=1.21 {
        poseStack.scale(SIZE, SIZE, SIZE);
        //?} else {
        /^// Before 1.20.5 the camera rotation faces the other way, so flip x as vanilla name tags do.
        poseStack.scale(-SIZE, SIZE, SIZE);
        ^///?}
        QUADS[overhead - 1].render(poseStack.last(), buffers.getBuffer(RENDER_TYPE));
        poseStack.popPose();
        return true;
    }
    *///?}

    //? if >=26.1 {
    /** One icon's quad; immutable, so a single instance per icon serves every frame without allocating. */
    private static final class IconQuad implements SubmitNodeCollector.CustomGeometryRenderer {
    //?} else {
    /*/^* One icon's quad; immutable, so a single instance per icon serves every frame without allocating. ^/
    private static final class IconQuad {
    *///?}
        private final float u0;
        private final float u1;

        IconQuad(float u0, float u1) {
            this.u0 = u0;
            this.u1 = u1;
        }

        //? if >=26.1 {
        @Override
        //?}
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            vertex(buffer, pose, -0.5F, -0.5F, u0, 1.0F);
            vertex(buffer, pose, 0.5F, -0.5F, u1, 1.0F);
            vertex(buffer, pose, 0.5F, 0.5F, u1, 0.0F);
            vertex(buffer, pose, -0.5F, 0.5F, u0, 0.0F);
        }

        private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
            //? if >=26.1 {
            buffer.addVertex(pose, x, y, 0.0F)
                    .setColor(-1)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
            //?} elif >=1.21 {
            /*buffer.addVertex(pose, x, y, 0.0F)
                    .setColor(-1)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
            *///?} else {
            /*buffer.vertex(pose.pose(), x, y, 0.0F)
                    .color(255, 255, 255, 255)
                    .uv(u, v)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(LightTexture.FULL_BRIGHT)
                    .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                    .endVertex();
            *///?}
        }
    }
}
