package io.github.ike2117.wildycraft.client.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import io.github.ike2117.wildycraft.client.teleport.HomeFigure.Pose;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportPhase;
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportSyncPayload;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3d;
//? if >=26.1 {
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.player.PlayerModelType;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.client.resources.PlayerSkin;
*///?}

/** One circle that is drawn in the level, with the player in it if they are there. */
final class HomeCircle {
    /** The player may still slide a little as they begin; until then the circle is where they are. */
    private static final int SETTLED = 12;
    /** The last light of those who left. */
    private static final int OVER = HomeMotion.GONE_REAL + 12;
    /** A player who is not there for so long before they leave has gone some other way. */
    private static final int MISSING = 5;
    private static final int MOST_HOLD = 130;
    private static final int MOST_LATE = 3;
    private static final long NANOS_PER_TICK = 50_000_000;
    private static final int BLOCK_LIGHT = 0xFFFF;
    private static final int BRIGHTEST = 14;
    private static final double SEEN_FROM = 96;
    /** They read towards their own camera, which is behind them as they begin, or it would not see the book. */
    private static final float BACK_TO_FRONT = 180;

    private final HomePose pose = new HomePose();
    private final HomeCanvas canvas = new HomeCanvas();
    private final HomeEffects effects = new HomeEffects(canvas);
    private final HomeProps props = new HomeProps(pose.figure(), canvas);
    private final HomeSounds sounds = new HomeSounds();
    private final Vector3d eye = new Vector3d();
    private final Vector3d right = new Vector3d();
    private final Vector3d up = new Vector3d();
    private final Quaternionf turn = new Quaternionf();
    private final BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
    //? if >=26.1 {
    private final LayerPainter[] painters = new LayerPainter[Layer.values().length];
    //?}
    @Nullable
    private ClientLevel level;
    private int entityId;
    private int castId;
    private HomeTeleportPhase phase = HomeTeleportPhase.IDLE;
    private int age;
    /** When this stage was at its beginning, by the clock of this computer. */
    private long began;
    private int missing;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float scale = 1;
    private boolean slim;
    private boolean leftHanded;
    private int light;

    HomeCircle() {
        //? if >=26.1 {
        for (Layer layer : Layer.values()) {
            painters[layer.ordinal()] = new LayerPainter(layer);
        }
        //?}
    }

    // ---- Its course ----

    void start(ClientLevel in, HomeTeleportSyncPayload payload, HomeTeleportPhase to) {
        level = in;
        entityId = payload.entityId();
        castId = payload.castId();
        phase = to;
        age = Math.max(0, payload.elapsed());
        began = payload.received() - age * nanosPerTick(in);
        missing = 0;
        // Whoever had this one before may have looked different, and this player may not be there yet to look at.
        scale = 1;
        slim = false;
        leftHanded = false;
        anchor(payload);
    }

    /** Goes on with an arrival that began here at that time, from an age that {@link #resumed} gave. */
    void resume(long since, int at) {
        began = since;
        age = at;
    }

    /** How far an arrival is that began here at that time and was shown up to that age. Nothing before this must be seen or heard again. */
    static int resumed(ClientLevel in, long since, int shown) {
        return Math.max(shown, due(in, since));
    }

    /** News of what is going on already, such as that the player came to a halt a little further on. */
    void update(HomeTeleportSyncPayload payload) {
        anchor(payload);
        // An arrival goes by the clock here, as the server's count of it may run ahead. Its sounds must neither repeat nor be left out.
        if (phase != HomeTeleportPhase.ARRIVING && Math.abs(payload.elapsed() - age) > MOST_LATE) {
            age = Math.max(0, payload.elapsed());
        }
    }

    private void anchor(HomeTeleportSyncPayload payload) {
        x = payload.x();
        y = payload.y();
        z = payload.z();
        yaw = payload.yaw() + BACK_TO_FRONT;
    }

    void arrive() {
        phase = HomeTeleportPhase.ARRIVING;
        age = 0;
    }

    void clear() {
        phase = HomeTeleportPhase.IDLE;
        level = null;
    }

    /**
     * How far somebody else's arrival is after one more tick. Their own game shows it to them in real time. After this game or
     * the server was stuck for a moment, neither the ticks here nor those there are a measure of that, so the clock is.
     */
    private int inRealTime(ClientLevel in) {
        int due = due(in, began);
        if (due - age > MOST_LATE) {
            return due;
        }
        // The game makes up for some of the ticks that it missed, all at once.
        return age - due > MOST_LATE ? age : age + 1;
    }

    /** The age by the clock of an arrival that began then, up to the first at which it is over. */
    private static int due(ClientLevel in, long since) {
        return (int) Math.min((System.nanoTime() - since) / nanosPerTick(in), HomeTeleportPhase.ARRIVAL_TICKS + 1);
    }

    private static long nanosPerTick(ClientLevel in) {
        //? if >=1.21 {
        return Math.max(NANOS_PER_TICK, in.tickRateManager().nanosecondsPerTick());
        //?} else {
        /*return NANOS_PER_TICK;
        *///?}
    }

    /** One tick; {@code mine} for the player of this game, and while they still read, {@code reads}, somebody else decides when it ends. */
    void advance(boolean mine, boolean reads) {
        ClientLevel in = level;
        if (in == null) {
            return;
        }
        boolean own = mine && reads;
        int before = age;
        age = mine || phase != HomeTeleportPhase.ARRIVING ? age + 1 : inRealTime(in);
        Entity player = in.getEntity(entityId);
        missing = player == null ? missing + 1 : 0;
        sounds.at(x, y, z, own);
        for (int heard = before + 1; heard <= age; heard++) {
            sounds.tick(in, phase, heard);
        }
        boolean over = switch (phase) {
            case CASTING -> !own && (age > OVER || age < HomeMotion.GONE_REAL && missing > MISSING);
            case HOLDING -> !own && age > MOST_HOLD;
            default -> age > HomeTeleportPhase.ARRIVAL_TICKS;
        };
        if (over) {
            clear();
        }
    }

    boolean isActive() {
        return phase != HomeTeleportPhase.IDLE;
    }

    boolean isOf(int id) {
        return isActive() && entityId == id;
    }

    int entityId() {
        return entityId;
    }

    int castId() {
        return castId;
    }

    long began() {
        return began;
    }

    @Nullable
    ClientLevel level() {
        return level;
    }

    HomeTeleportPhase phase() {
        return phase;
    }

    int age() {
        return age;
    }

    /** Where the player looks as they begin and once it is over. */
    float yaw() {
        return yaw - BACK_TO_FRONT;
    }

    /** Whether the player of this circle is posed by it; once they can walk again they are not. */
    boolean poses() {
        return isActive() && (phase != HomeTeleportPhase.ARRIVING || age < HomeTeleportPhase.CONTROL_TICKS);
    }

    // ---- Drawing ----

    private boolean here() {
        return phase == HomeTeleportPhase.CASTING;
    }

    private double time(float partial) {
        return phase == HomeTeleportPhase.HOLDING ? 0 : age + partial;
    }

    private void look(AbstractClientPlayer player, float partial) {
        leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        //? if >=26.1 {
        slim = player.getSkin().model() == PlayerModelType.SLIM;
        scale = player.getScale();
        //?} elif >=1.21 {
        /*slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        scale = player.getScale();
        *///?} else {
        /*slim = "slim".equals(player.getModelName());
        *///?}
        if (here() && age < SETTLED) {
            x = Mth.lerp(partial, player.xo, player.getX());
            y = Mth.lerp(partial, player.yo, player.getY());
            z = Mth.lerp(partial, player.zo, player.getZ());
        }
    }

    /** The pose of its player right now. */
    HomePose sample(@Nullable AbstractClientPlayer player, float partial) {
        if (player != null) {
            look(player, partial);
        }
        double time = time(partial);
        double lit = HomeEffects.lit(here(), time);
        double flare = HomeEffects.flare(here(), time);
        pose.set(here(), time, yaw, slim, leftHanded, Math.max(lit, flare), flare);
        pose.anchor(x, y, z, scale);
        return pose;
    }

    /** Works out all shapes for this frame and moves the stack into the circle. False, with the stack as it was, if there is nothing to see. */
    private boolean prepare(PoseStack stack, Vec3 camera, Vector3d screenRight, Vector3d screenUp, float partial) {
        ClientLevel in = level;
        if (!isActive() || in == null) {
            return false;
        }
        AbstractClientPlayer player = in.getEntity(entityId) instanceof AbstractClientPlayer found ? found : null;
        sample(player, partial);
        if (camera.distanceToSqr(x, y, z) > SEEN_FROM * SEEN_FROM) {
            return false;
        }
        double turned = Math.toRadians(yaw);
        eye.set(camera.x - x, camera.y - y, camera.z - z).rotateY(turned).div(scale);
        canvas.begin(eye, right.set(screenRight).rotateY(turned), up.set(screenUp).rotateY(turned));
        effects.draw(pose.figure(), here(), time(partial), leftHanded);
        if (player != null && !player.isInvisible() && poses()) {
            props.draw();
        }
        light(in, HomeEffects.lit(here(), time(partial)));
        stack.pushPose();
        stack.translate(x - camera.x, y - camera.y, z - camera.z);
        stack.mulPose(turn.rotationY((float) -turned));
        stack.scale(scale, scale, scale);
        return true;
    }

    private void light(ClientLevel in, double lit) {
        block.set(x, y + 1, z);
        //? if >=26.1 {
        int packed = LevelRenderer.getLightCoords(in, block);
        //?} else {
        /*int packed = LevelRenderer.getLightColor(in, block);
        *///?}
        int glow = (int) Math.round(BRIGHTEST * Math.min(1, lit * pose.figure().get(Pose.BOOK_SIZE))) << 4;
        light = packed & ~BLOCK_LIGHT | Math.max(packed & BLOCK_LIGHT, glow);
    }

    //? if >=26.1 {
    void submit(PoseStack stack, SubmitNodeCollector collector, Vec3 camera, Vector3d screenRight, Vector3d screenUp, float partial, boolean shaderPack) {
        if (!prepare(stack, camera, screenRight, screenUp, partial)) {
            return;
        }
        for (LayerPainter painter : painters) {
            if (!canvas.isEmpty(painter.layer)) {
                collector.order(painter.layer.ordinal()).submitCustomGeometry(stack, HomeRenderTypes.of(painter.layer, shaderPack), painter);
            }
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
            canvas.draw(layer, at, out, light);
        }
    }
    //?} else {
    /*void render(PoseStack stack, MultiBufferSource.BufferSource buffers, Vec3 camera, Vector3d screenRight, Vector3d screenUp, float partial) {
        if (!prepare(stack, camera, screenRight, screenUp, partial)) {
            return;
        }
        for (Layer layer : HomeCanvas.LAYERS) {
            if (!canvas.isEmpty(layer)) {
                RenderType type = HomeRenderTypes.of(layer, false);
                canvas.draw(layer, stack.last(), buffers.getBuffer(type), light);
                buffers.endBatch(type);
            }
        }
        stack.popPose();
    }
    *///?}
}
