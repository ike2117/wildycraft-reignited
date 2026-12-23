package io.github.ike2117.wildycraft.client.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.net.ScytheSwingPayload;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
//? if >=26.1 {
import net.minecraft.client.Minecraft;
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

/** Camera-relative, full-bright crescents anchored to the attacker's position at impact. */
public final class ScytheSlashRenderer {
    public static final ScytheSlashRenderer INSTANCE = new ScytheSlashRenderer();
    private static final String PATH = "textures/entity/scythe_slash.png";
    //? if >=26.1 {
    private static final RenderType TYPE = RenderTypes.entityTranslucentEmissive(WildycraftMod.id(PATH), false);
    //?} else {
    /*private static final RenderType TYPE = RenderType.entityTranslucentEmissive(WildycraftMod.id(PATH), false);
    *///?}
    /** Lets the scene show through even the freshest part of the trail. */
    private static final int PEAK_ALPHA = 205;
    /**
     * The animation tick at which the blade enters the crescent. At the impact it is halfway through, so that is where
     * the crescent starts, and one that a slow connection delays still sweeps from there.
     */
    private static final int SWEEP_START = 6;
    private final ActiveArc[] arcs = new ActiveArc[32];
    private int cursor;

    private ScytheSlashRenderer() {
        for (int i = 0; i < arcs.length; i++) {
            arcs[i] = new ActiveArc();
        }
    }

    void clear() {
        for (ActiveArc arc : arcs) {
            arc.hits = 0;
        }
    }

    void start(Player player, ScytheSwingPayload payload, float time) {
        ActiveArc arc = arcs[cursor];
        cursor = (cursor + 1) % arcs.length;
        arc.x = player.getX();
        arc.y = player.getY() + 1.13;
        arc.z = player.getZ();
        arc.yaw = payload.yaw() * Mth.DEG_TO_RAD;
        arc.slope = Mth.clamp(payload.pitch(), -45, 45) * Mth.DEG_TO_RAD;
        arc.side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        arc.hits = payload.hitCount();
        arc.pace = ScytheCombat.pace(payload.impactTicks());
        arc.age = Mth.clamp(time - SWEEP_START, 0, ScytheCombat.IMPACT_TICKS - SWEEP_START);
    }

    void tick() {
        for (ActiveArc arc : arcs) {
            if (arc.hits > 0) {
                arc.age += arc.pace;
                arc.hits = arc.age >= 18 ? 0 : arc.hits;
            }
        }
    }

    //? if >=26.1 {
    public void submit(PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!camera.initialized) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        ScytheDrops.INSTANCE.submit(stack, collector, camera, partial);
        for (ActiveArc arc : arcs) {
            if (arc.prepare(stack, camera.pos, partial)) {
                collector.submitCustomGeometry(stack, TYPE, arc);
                stack.popPose();
            }
        }
    }

    private static final class ActiveArc implements SubmitNodeCollector.CustomGeometryRenderer {
    //?} else {
    /*public void renderWorld(PoseStack stack, MultiBufferSource.BufferSource buffers, Camera camera, float partial) {
        ScytheDrops.INSTANCE.renderWorld(stack, buffers, camera, partial);
        boolean drew = false;
        for (ActiveArc arc : arcs) {
            if (arc.prepare(stack, camera.getPosition(), partial)) {
                arc.render(stack.last(), buffers.getBuffer(TYPE));
                stack.popPose();
                drew = true;
            }
        }
        if (drew) {
            buffers.endBatch(TYPE);
        }
    }

    private static final class ActiveArc {
    *///?}
        private double x;
        private double y;
        private double z;
        private float yaw;
        private float slope;
        private int side;
        private int hits;
        /** In ticks of a swing at normal speed; a faster swing takes several per tick. */
        private float age;
        private float pace = 1;
        private float time;
        private int alpha;

        private boolean prepare(PoseStack stack, Vec3 camera, float partial) {
            if (hits == 0 || age < 0) {
                return false;
            }
            time = age + partial * pace;
            alpha = (int) (PEAK_ALPHA * Mth.clamp((18 - time) / 9, 0, 1));
            stack.pushPose();
            stack.translate(x - camera.x, y - camera.y, z - camera.z);
            return true;
        }

        //? if >=26.1 {
        @Override
        //?}
        public void render(PoseStack.Pose pose, VertexConsumer buffer) {
            float tail = Mth.clamp((time - 9) / 9, 0, 1);
            float head = Math.min(1, (time + .15F) / 4);
            for (int i = 0; i < 12; i++) {
                float a = Mth.lerp(i / 12F, tail, head);
                float b = Mth.lerp((i + 1) / 12F, tail, head);
                point(buffer, pose, a, 0);
                point(buffer, pose, b, 0);
                point(buffer, pose, b, 1);
                point(buffer, pose, a, 1);
            }
        }

        private void point(VertexConsumer buffer, PoseStack.Pose pose, float u, float v) {
            float a = side * (1.23F - 2.48F * u);
            float r = 2.48F - v * u * 1.21F;
            float px = -Mth.sin(yaw + a) * r;
            float py = .12F - .26F * u - .54F * slope * r * Mth.cos(a);
            float pz = Mth.cos(yaw + a) * r;
            //? if >=26.1 {
            buffer.addVertex(pose, px, py, pz)
                    .setColor(255, 255, 255, alpha)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
            //?} elif >=1.21 {
            /*buffer.addVertex(pose, px, py, pz)
                    .setColor(255, 255, 255, alpha)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
            *///?} else {
            /*buffer.vertex(pose.pose(), px, py, pz)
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
