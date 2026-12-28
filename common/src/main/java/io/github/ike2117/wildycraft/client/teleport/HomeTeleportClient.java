package io.github.ike2117.wildycraft.client.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportPhase;
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
//? if >=26.1 {
import io.github.ike2117.wildycraft.client.world.ShaderPacks;
import io.github.ike2117.wildycraft.mixin.client.ClientInputAccessor;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
//?} else {
/*import net.minecraft.client.Camera;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.MultiBufferSource;
*///?}

/**
 * The home teleports of all players in sight. The server says when each stage begins, and this shows how it goes on. It
 * never moves anybody. Only for the client thread.
 */
public final class HomeTeleportClient {
    public static final HomeTeleportClient INSTANCE = new HomeTeleportClient();
    /** How far the camera is from the reader. It is a little further than usual, so that the circle is in view. */
    public static final float CAMERA_DISTANCE = 4.5F;
    private static final int MOST = 32;
    private static final int VEIL = 0xDDFBF7;
    /** Each is made when it is first needed. */
    private final HomeCircle[] circles = new HomeCircle[MOST];
    private final HomeArrivals arrivals = new HomeArrivals();
    private final HomeReader reader = new HomeReader();
    private final Vector3d right = new Vector3d();
    private final Vector3d up = new Vector3d();
    private int active;

    private HomeTeleportClient() {
    }

    public static void init() {
        HomeTeleportClientNetwork.register();
        ClientTickEvent.CLIENT_POST.register(INSTANCE::tick);
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> INSTANCE.quit(Minecraft.getInstance()));
        //? if >=1.21 {
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> INSTANCE.veil(graphics, delta.getGameTimeDeltaPartialTick(false)));
        //?} else {
        /*ClientGuiEvent.RENDER_HUD.register(INSTANCE::veil);
        *///?}
        //? if >=1.21 && <26.1 {
        /*ClientGuiEvent.RENDER_POST.register((screen, graphics, mouseX, mouseY, delta) -> {
            if (HomeReader.isLoading(screen)) {
                INSTANCE.veil(graphics, delta.getGameTimeDeltaPartialTick(false));
            }
        });
        *///?} else {
        ClientGuiEvent.RENDER_POST.register((screen, graphics, mouseX, mouseY, delta) -> {
            if (HomeReader.isLoading(screen)) {
                INSTANCE.veil(graphics, delta);
            }
        });
        //?}
    }

    // ---- News from the server ----

    void receive(HomeTeleportSyncPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            return;
        }
        HomeTeleportPhase phase = HomeTeleportPhase.of(payload.phase());
        boolean own = payload.entityId() == player.getId();
        HomeCircle circle = find(payload.entityId(), level);
        if (phase == HomeTeleportPhase.IDLE) {
            if (circle != null) {
                circle.clear();
            }
            if (own) {
                reader.end(mc.options);
            }
            return;
        }
        if (circle != null && circle.phase() == phase && circle.castId() == payload.castId()) {
            circle.update(payload);
            if (own) {
                reader.follow(circle.age());
            }
            return;
        }
        if (own && phase == HomeTeleportPhase.ARRIVING && reader.isActive() && !reader.arrive()) {
            // The others see the arrival now, and this game as soon as it can show the place.
            return;
        }
        int seen = own || phase != HomeTeleportPhase.ARRIVING ? HomeArrivals.NONE : arrivals.find(payload.entityId(), payload.castId());
        int age = seen == HomeArrivals.NONE ? 0 : HomeCircle.resumed(level, arrivals.began(seen), arrivals.age(seen));
        if (age > HomeTeleportPhase.ARRIVAL_TICKS) {
            // It is over here, though not yet by the server's count.
            return;
        }
        HomeCircle next = circle == null ? unused() : circle;
        next.start(level, payload, phase);
        if (seen != HomeArrivals.NONE) {
            next.resume(arrivals.began(seen), age);
        }
        if (own && phase != HomeTeleportPhase.ARRIVING) {
            reader.begin(mc.options, level, phase, next.age());
        }
    }

    @Nullable
    private HomeCircle find(int entityId, @Nullable ClientLevel level) {
        for (HomeCircle circle : circles) {
            if (circle != null && circle.isOf(entityId) && circle.level() == level) {
                return circle;
            }
        }
        return null;
    }

    /** One that is over or was never used, or else the one that has gone on for longest. */
    private HomeCircle unused() {
        int oldest = 0;
        for (int i = 0; i < MOST; i++) {
            HomeCircle circle = circles[i];
            if (circle == null) {
                circle = new HomeCircle();
                circles[i] = circle;
            }
            if (!circle.isActive()) {
                return circle;
            }
            oldest = circle.age() > circles[oldest].age() ? i : oldest;
        }
        return circles[oldest];
    }

    // ---- Each tick ----

    private void tick(Minecraft mc) {
        if (mc.isPaused()) {
            return;
        }
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        int id = player == null ? -1 : player.getId();
        if (reader.tick(mc, this)) {
            HomeCircle own = find(id, level);
            if (own != null) {
                own.arrive();
            }
        }
        active = 0;
        for (HomeCircle circle : circles) {
            if (circle == null || !circle.isActive()) {
                continue;
            }
            if (circle.level() != level) {
                circle.clear();
                continue;
            }
            advance(circle, circle.isOf(id));
            active++;
        }
    }

    private void advance(HomeCircle circle, boolean mine) {
        boolean arriving = !mine && circle.phase() == HomeTeleportPhase.ARRIVING;
        circle.advance(mine, reader.isActive());
        if (arriving) {
            arrivals.keep(circle.entityId(), circle.castId(), circle.began(), circle.age());
        }
    }

    /** Ends this player's own teleport on this side only. */
    void stop(Minecraft mc) {
        LocalPlayer player = mc.player;
        HomeCircle own = player == null ? null : find(player.getId(), mc.level);
        if (own != null) {
            own.clear();
        }
        reader.end(mc.options);
    }

    /** They leave the server, from which nothing more will come. */
    private void quit(Minecraft mc) {
        for (HomeCircle circle : circles) {
            if (circle != null) {
                circle.clear();
            }
        }
        arrivals.clear();
        reader.end(mc.options);
    }

    /** The player wants to stop. This game does at once, and the server a moment later. */
    void breakOff(Minecraft mc) {
        HomeTeleportClientNetwork.send(false);
        stop(mc);
    }

    float ownYaw(float otherwise) {
        LocalPlayer player = Minecraft.getInstance().player;
        HomeCircle own = player == null ? null : find(player.getId(), Minecraft.getInstance().level);
        return own == null ? otherwise : own.yaw();
    }

    // ---- Keys and camera, which the loader modules and mixins ask about ----

    /** Whether the camera has to stay behind the player. */
    public boolean holdsCamera() {
        return reader.holds();
    }

    /** Takes the keys to walk, jump and sneak away from a player who reads. While they still can, walking and jumping break it off. */
    //? if >=26.1 {
    public void onMovement(ClientInput input) {
        if (!reader.holds()) {
            return;
        }
        Input keys = input.keyPresses;
        boolean pressed = keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump();
        input.keyPresses = Input.EMPTY;
        ((ClientInputAccessor) input).wildycraft$setMoveVector(Vec2.ZERO);
    //?} else {
    /*public void onMovement(Input input) {
        if (!reader.holds()) {
            return;
        }
        boolean pressed = input.up || input.down || input.left || input.right || input.jumping;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
        input.leftImpulse = 0;
        input.forwardImpulse = 0;
    *///?}
        if (reader.moves(pressed)) {
            breakOff(Minecraft.getInstance());
        }
    }

    /** A click to attack, use or pick; true if it must do nothing else. An attack breaks off the cast. */
    public boolean onClick(boolean attack) {
        if (!reader.holds()) {
            return false;
        }
        if (attack && reader.isCasting()) {
            breakOff(Minecraft.getInstance());
        }
        return true;
    }

    // ---- Drawing ----

    @Nullable
    private HomeCircle circleOf(Entity entity) {
        if (active == 0 && !reader.isActive()) {
            return null;
        }
        for (HomeCircle circle : circles) {
            if (circle != null && circle.isOf(entity.getId()) && circle.poses() && circle.level() == entity.level()) {
                return circle;
            }
        }
        return null;
    }

    /** Whether a player is in the middle of a home teleport, so that both of their hands are taken. */
    public boolean isBusy(Entity entity) {
        return circleOf(entity) != null;
    }

    /** How a player sits, stands or bends now, or null if this is not for the home teleport to say. */
    @Nullable
    public HomePose pose(Entity entity, float partial) {
        HomeCircle circle = circleOf(entity);
        return circle != null && entity instanceof AbstractClientPlayer player ? circle.sample(player, partial) : null;
    }

    private void veil(GuiGraphicsExtractor graphics, float partial) {
        int alpha = (int) (255 * reader.veil(partial));
        if (alpha > 0) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24 | VEIL);
        }
    }

    //? if >=26.1 {
    public void submit(PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (active == 0 || !camera.initialized) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean shaderPack = ShaderPacks.INSTANCE.areInUse();
        var view = camera.viewRotationMatrix;
        right.set(view.m00(), view.m10(), view.m20());
        up.set(view.m01(), view.m11(), view.m21());
        for (HomeCircle circle : circles) {
            if (circle != null) {
                circle.submit(stack, collector, camera.pos, right, up, partial, shaderPack);
            }
        }
    }
    //?} else {
    /*public void renderWorld(PoseStack stack, MultiBufferSource.BufferSource buffers, Camera camera, float partial) {
        if (active == 0) {
            return;
        }
        right.set(camera.getLeftVector()).negate();
        up.set(camera.getUpVector());
        for (HomeCircle circle : circles) {
            if (circle != null) {
                circle.render(stack, buffers, camera.getPosition(), right, up, partial);
            }
        }
    }
    *///?}
}
