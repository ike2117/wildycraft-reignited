package io.github.ike2117.wildycraft.client.prayer;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.prayer.net.PrayerAltarAnimationPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
//? if >=26.1 {
import io.github.ike2117.wildycraft.client.world.ShaderPacks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.jspecify.annotations.Nullable;
//?} else {
/*import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import org.jetbrains.annotations.Nullable;
*///?}

/** Client-thread gestures keyed by player identity, scoped to the current level, and the light and offerings that go with them. */
public final class AltarAnimations {
    public static final AltarAnimations INSTANCE = new AltarAnimations();
    private static final double SEEN_FROM = 64;
    private final AltarGesture[] slots = new AltarGesture[128];
    /** For as many gestures as are drawn at once. Each is made when it is first needed. */
    private final AltarStage[] stages = new AltarStage[16];
    private final Vector3d right = new Vector3d();
    private final Vector3d up = new Vector3d();
    private @Nullable ClientLevel level;
    private long sequence;
    private int active;

    private AltarAnimations() {
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new AltarGesture();
        }
    }

    private void changeLevel(@Nullable ClientLevel current) {
        if (level != current) {
            for (AltarGesture slot : slots) {
                slot.clear();
            }
            level = current;
            sequence = 0;
            active = 0;
        }
    }

    void start(PrayerAltarAnimationPayload payload) {
        ClientLevel current = Minecraft.getInstance().level;
        changeLevel(current);
        if (current == null || !(current.getEntity(payload.entityId()) instanceof Player player)) {
            return;
        }
        AltarGesture candidate = slots[0];
        for (AltarGesture slot : slots) {
            if (slot.player() == player) {
                candidate = slot;
                break;
            }
            if (candidate.isActive() && (!slot.isActive() || slot.order() < candidate.order())) {
                candidate = slot;
            }
        }
        if (!candidate.isActive()) {
            active++;
        }
        candidate.start(player, payload, ++sequence);
    }

    public void tick(Minecraft mc) {
        ClientLevel current = mc.level;
        changeLevel(current);
        if (current == null || active == 0 || mc.isPaused()) {
            return;
        }
        for (AltarGesture slot : slots) {
            Player player = slot.player();
            if (player != null && (player.isRemoved() || !slot.advance(player))) {
                active--;
                slot.clear();
            }
        }
    }

    public void sample(Entity actor, float partial, AltarPose pose) {
        pose.clear();
        if (active == 0) {
            return;
        }
        for (AltarGesture slot : slots) {
            if (slot.player() == actor) {
                slot.sample(actor, partial, pose);
                return;
            }
        }
    }

    // ---- Drawing ----

    private AltarStage stage(int i) {
        AltarStage stage = stages[i];
        if (stage == null) {
            stage = new AltarStage();
            stages[i] = stage;
        }
        return stage;
    }

    private static boolean isSeen(AltarGesture slot, Vec3 camera) {
        Player player = slot.player();
        Vector3d altar = slot.altar();
        return player != null && !player.isInvisible() && camera.distanceToSqr(altar.x, altar.y, altar.z) < SEEN_FROM * SEEN_FROM;
    }

    //? if >=26.1 {
    public void submit(PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        ClientLevel in = level;
        if (active == 0 || in == null || !camera.initialized) {
            return;
        }
        DeltaTracker timer = Minecraft.getInstance().getDeltaTracker();
        float partial = timer.getGameTimeDeltaPartialTick(false);
        boolean shaderPack = ShaderPacks.INSTANCE.areInUse();
        var view = camera.viewRotationMatrix;
        right.set(view.m00(), view.m10(), view.m20());
        up.set(view.m01(), view.m11(), view.m21());
        int drawn = 0;
        for (AltarGesture slot : slots) {
            if (drawn < stages.length && isSeen(slot, camera.pos)) {
                AltarStage stage = stage(drawn++);
                slot.stage(partial, stage.scene());
                stage.submit(slot.style(), slot.offering(), slot.offered(), in, stack, collector, camera.pos, right, up, slot.altar(), shaderPack);
            }
        }
    }
    //?} else {
    /*public void renderWorld(PoseStack stack, MultiBufferSource.BufferSource buffers, Camera camera, float partial) {
        ClientLevel in = level;
        if (active == 0 || in == null) {
            return;
        }
        right.set(camera.getLeftVector()).negate();
        up.set(camera.getUpVector());
        int drawn = 0;
        for (AltarGesture slot : slots) {
            if (drawn < stages.length && isSeen(slot, camera.getPosition())) {
                AltarStage stage = stage(drawn++);
                slot.stage(partial, stage.scene());
                stage.render(slot.style(), slot.offering(), slot.offered(), in, stack, buffers, camera.getPosition(), right, up, slot.altar());
            }
        }
    }
    *///?}
}
