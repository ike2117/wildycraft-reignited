package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.net.ScytheDropsPayload;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
//?} else {
/*import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}

/** Short-lived hit confirmations visible only to the attacker. Each slot owns its submitted geometry. */
public final class ScytheDrops {
    public static final ScytheDrops INSTANCE = new ScytheDrops();
    private static final String PATH = "textures/entity/scythe_drop.png";
    //? if >=26.1 {
    private static final RenderType TYPE = RenderTypes.entityTranslucent(WildycraftMod.id(PATH), false);
    //?} else {
    /*private static final RenderType TYPE = RenderType.entityTranslucent(WildycraftMod.id(PATH), false);
    *///?}
    private static final int LIFE = 20;
    /** One drop per hit, each this many ticks after the last, so that they can be counted as they come. */
    private static final float STAGGER = 1.5F;
    /**
     * Limits on the target size used for drawing, which only the Ender Dragon and giants exceed. Without them the drops
     * would leave the screen. The pull toward the eye keeps the real width: it does not move the drops on the screen,
     * and less of it would leave them inside the dragon.
     */
    private static final float MAX_SPREAD_WIDTH = 4;
    private static final float MAX_HEIGHT = 6;
    private final Burst[] bursts = new Burst[32];
    private @Nullable ClientLevel level;

    private ScytheDrops() {
        for (int i = 0; i < bursts.length; i++) {
            bursts[i] = new Burst();
        }
    }

    private void changeLevel(@Nullable ClientLevel next) {
        if (level != next) {
            for (Burst burst : bursts) {
                burst.count = 0;
            }
            level = next;
        }
    }

    void show(ScytheDropsPayload hit) {
        ClientLevel current = Minecraft.getInstance().level;
        if (current == null || hit.hitCount() < 1 || hit.hitCount() > ScytheCombat.MAX_HITS
                || !Double.isFinite(hit.x()) || !Double.isFinite(hit.y()) || !Double.isFinite(hit.z())
                || !(hit.width() > 0 && hit.width() <= 128 && hit.height() > 0 && hit.height() <= 128)) {
            return;
        }
        changeLevel(current);
        Burst slot = bursts[0];
        for (Burst burst : bursts) {
            if (burst.count > 0 && burst.id == hit.entityId()) {
                slot = burst;
                break;
            }
            if (burst.count == 0 || slot.count > 0 && burst.age > slot.age) {
                slot = burst;
            }
        }
        slot.id = hit.entityId();
        slot.count = hit.hitCount();
        slot.age = 0;
        slot.x = hit.x();
        slot.y = hit.y();
        slot.z = hit.z();
        slot.width = hit.width();
        slot.height = hit.height();
        slot.scatter();
    }

    public int countFor(int id) {
        for (Burst burst : bursts) {
            if (burst.count > 0 && burst.id == id) {
                return burst.count;
            }
        }
        return 0;
    }

    void tick(Minecraft mc) {
        changeLevel(mc.level);
        if (mc.isPaused()) {
            return;
        }
        for (Burst burst : bursts) {
            if (burst.count > 0 && ++burst.age >= LIFE) {
                burst.count = 0;
            }
        }
    }

    //? if >=26.1 {
    void submit(PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != level || mc.options.hideGui) {
            return;
        }
        for (Burst burst : bursts) {
            if (burst.prepare(mc.level, stack, camera.pos, partial)) {
                stack.mulPose(camera.orientation);
                collector.submitCustomGeometry(stack, TYPE, burst);
                stack.popPose();
            }
        }
    }

    private static final class Burst implements SubmitNodeCollector.CustomGeometryRenderer {
    //?} else {
    /*void renderWorld(PoseStack stack, MultiBufferSource.BufferSource buffers, Camera camera, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != level || mc.options.hideGui) {
            return;
        }
        boolean drew = false;
        for (Burst burst : bursts) {
            if (burst.prepare(mc.level, stack, camera.getPosition(), partial)) {
                stack.mulPose(camera.rotation());
                burst.render(stack.last(), buffers.getBuffer(TYPE));
                stack.popPose();
                drew = true;
            }
        }
        if (drew) {
            buffers.endBatch(TYPE);
        }
    }

    private static final class Burst {
    *///?}
        private int id, count, age, alpha;
        private double x, y, z;
        private float width, height, size, spreadX, spreadY, time;
        private final float[] dx = new float[ScytheCombat.MAX_HITS];
        private final float[] dy = new float[ScytheCombat.MAX_HITS];

        // Sample once per impact. Reject overlapping pairs and nearly collinear triples. If a burst
        // exhausts the attempt budget, scatter within three separated regions instead.
        private void scatter() {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int attempt = 0; attempt < 24; attempt++) {
                for (int i = 0; i < ScytheCombat.MAX_HITS; i++) {
                    dx[i] = random.nextFloat() * 2 - 1;
                    dy[i] = random.nextFloat() * 2 - 1;
                }
                if (separated()) {
                    return;
                }
            }
            float sign = random.nextBoolean() ? 1 : -1;
            dx[0] = -.65F - random.nextFloat() * .35F;
            dx[1] = .65F + random.nextFloat() * .35F;
            dx[2] = random.nextFloat() - .5F;
            dy[0] = sign * (.45F + random.nextFloat() * .55F);
            dy[1] = sign * random.nextFloat() * .6F;
            dy[2] = -sign * (.8F + random.nextFloat() * .2F);
        }

        private boolean separated() {
            if (count == 1) {
                return true;
            }
            float ax = dx[1] - dx[0];
            float ay = dy[1] - dy[0];
            if (ax * ax + ay * ay < .72F || Math.abs(ay) < .25F) {
                return false;
            }
            if (count == 2) {
                return true;
            }
            float bx = dx[2] - dx[0];
            float by = dy[2] - dy[0];
            float cx = dx[2] - dx[1];
            float cy = dy[2] - dy[1];
            return bx * bx + by * by >= .72F && cx * cx + cy * cy >= .72F && Math.abs(ax * by - ay * bx) > .7F;
        }

        private boolean prepare(ClientLevel world, PoseStack stack, Vec3 camera, float partial) {
            if (count == 0) {
                return false;
            }
            Entity target = world.getEntity(id);
            if (target != null && target.isAlive()) {
                x = Mth.lerp(partial, target.xo, target.getX());
                y = Mth.lerp(partial, target.yo, target.getY());
                z = Mth.lerp(partial, target.zo, target.getZ());
            }
            float shownWidth = Math.min(width, MAX_SPREAD_WIDTH);
            float shownHeight = Math.min(height, MAX_HEIGHT);
            double chest = y + shownHeight * .73;
            double distance = Math.sqrt(camera.distanceToSqr(x, chest, z));
            if (distance < .1 || distance > 64) {
                return false;
            }
            // Move the billboard toward the eye along its sightline so depth testing keeps walls
            // opaque while the mob's own model doesn't swallow the drops. Preserve apparent size.
            float scale = (float) Math.max(.25, 1 - (width * .72 + .24) / distance);
            size = Mth.clamp((float) distance * .072F, .27F, 1.5F) * scale;
            spreadX = Math.max(shownWidth * .30F * scale, count == 1 ? 0 : size * 1.45F);
            spreadY = Math.max(shownHeight * .16F * scale, count == 1 ? 0 : size * 1.45F);
            time = age + partial;
            alpha = (int) (255 * Mth.clamp((LIFE - time) / 7, 0, 1));
            stack.pushPose();
            stack.translate((x - camera.x) * scale, (chest - camera.y) * scale, (z - camera.z) * scale);
            return true;
        }

        //? if >=26.1 {
        @Override
        //?}
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            for (int i = 0; i < count && i < ScytheCombat.MAX_HITS; i++) {
                float shown = time - i * STAGGER;
                if (shown <= 0) {
                    return;
                }
                // Out of the wound, a little too big at first, then a moment at rest before it runs down.
                float out = 1 - Mth.square(1 - Math.min(shown / 3, 1));
                float run = Math.max(0, (time - 9) / (LIFE - 9));
                float half = size * .5F * (shown < 1.5F ? shown / 1.5F * 1.3F : Math.max(1, 1.3F - (shown - 1.5F) * .15F));
                float center = dx[i] * spreadX * out;
                float heightOffset = dy[i] * spreadY * out - size * .9F * run * run;
                point(buffer, pose, center - half, heightOffset - half, 0, 1);
                point(buffer, pose, center + half, heightOffset - half, 1, 1);
                point(buffer, pose, center + half, heightOffset + half, 1, 0);
                point(buffer, pose, center - half, heightOffset + half, 0, 0);
            }
        }

        private void point(VertexConsumer buffer, PoseStack.Pose pose, float px, float py, float u, float v) {
            //? if >=26.1 {
            buffer.addVertex(pose, px, py, 0)
                    .setColor(255, 255, 255, alpha)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
            //?} elif >=1.21 {
            /*buffer.addVertex(pose, px, py, 0)
                    .setColor(255, 255, 255, alpha)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
            *///?} else {
            /*buffer.vertex(pose.pose(), px, py, 0)
                    .color(255, 255, 255, alpha)
                    .uv(u, v)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(LightTexture.FULL_BRIGHT)
                    .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                    .endVertex();
            *///?}
        }
    }
}
