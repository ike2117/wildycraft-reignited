package io.github.ike2117.wildycraft.prototype;

import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.common.InteractionEvent;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

/** THROWAWAY PROTOTYPE. Starts the scenes, moves the player and draws. */
public final class ProtoClient {
    /** A camera of its own, for recording; see CameraMixin. */
    public interface Rig {
        /** x, y, z, yaw, pitch, or null to leave the camera alone. */
        double[] at(float partial);
    }

    private enum Step { NONE, CLOSING, SENT, OPENING }

    private static final int SETTLED = 15;
    public static volatile Rig rig;
    /** While the land beyond loads behind the veil; a recording leaves that out. */
    public static volatile boolean waiting;
    /** How many arrivals there have been, for the recorder. */
    public static volatile int arrivals;
    static Scene scene;
    private static Step step = Step.NONE;
    private static int rgb;
    private static float closing;
    private static float opening;
    private static float veil;
    private static float veilBefore;
    private static boolean byBoat;
    private static Vec3 from;
    private static int settled;

    private ProtoClient() {
    }

    public static void register() {
        ClientTickEvent.CLIENT_POST.register(ProtoClient::tick);
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) -> {
            if (player.level().isClientSide() && scene == null && kind() == '2' && player.isShiftKeyDown()
                    && player.getItemInHand(hand).is(Items.STICK) && player.level().dimension() == Level.OVERWORLD) {
                scene = new HomewardPath(look(), Vec3.atBottomCenterOf(pos.above()), player.position());
                player.swing(hand);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
    }

    static char kind() {
        return PortalPrototypes.variant.charAt(0);
    }

    static char look() {
        return PortalPrototypes.variant.charAt(1);
    }

    public static boolean active() {
        return scene != null;
    }

    /** Where the footprints lead next, or null. */
    public static Vec3 goal() {
        return scene instanceof HomewardPath path && path.since < 0 ? path.goal() : null;
    }

    /** Whether the third circle on the water is complete, and which way the boat went then. */
    public static boolean closed() {
        return scene instanceof MistCrossing crossing && crossing.closed >= 0;
    }

    public static double heading() {
        return scene instanceof MistCrossing crossing ? crossing.exit : 0;
    }

    /** When the look of the home teleport that is on holds the rest up, and for how many ticks, for the recorder. */
    public static int[] homeWaits() {
        char look = PortalPrototypes.variant.charAt(2);
        return new int[]{HomeMotion.waitsAt(look), HomeMotion.waits(look)};
    }

    /** Whether the scene draws the player itself. */
    public static boolean posed() {
        return scene instanceof HomeTeleport;
    }

    public static boolean veiled() {
        return veil > 0.05F;
    }

    static void travel(int color, int closeTicks, int openTicks, boolean boat, Vec3 origin) {
        if (step == Step.NONE) {
            step = Step.CLOSING;
            rgb = color;
            closing = 1F / closeTicks;
            opening = 1F / openTicks;
            byBoat = boat;
            from = origin;
        }
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            return;
        }
        start(mc);
        veilBefore = veil;
        step(mc);
        if (scene != null && step != Step.SENT) {
            scene.age++;
            if (scene.since >= 0) {
                scene.since++;
            }
            scene.tick(mc);
            if (scene.over) {
                scene = null;
            }
        }
    }

    private static void start(Minecraft mc) {
        if (scene != null || mc.level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (kind() == '1' && mc.player.getVehicle() instanceof AbstractBoat) {
            scene = new MistCrossing(look());
        }
        if (kind() == '3' && mc.player.isUsingItem() && mc.player.getUseItem().is(PortalPrototypes.chalk) && mc.player.onGround()) {
            Vec3 at = mc.player.position();
            if (look() == 'B' && mc.hitResult instanceof BlockHitResult hit) {
                at = new Vec3(hit.getLocation().x, at.y, hit.getLocation().z);
            }
            scene = new RunicChalk(look(), at);
        }
        if (kind() == '4' && mc.player.isUsingItem() && mc.player.getUseItem().is(PortalPrototypes.chalk) && mc.player.onGround()) {
            scene = new HomeTeleport(PortalPrototypes.variant.length() > 2 ? PortalPrototypes.variant.charAt(2) : '0', mc.player.position(), mc.player.getYRot());
        }
    }

    private static void step(Minecraft mc) {
        switch (step) {
            case CLOSING -> {
                if (veil >= 1) {
                    step = Step.SENT;
                    waiting = true;
                    settled = 0;
                    var server = mc.getSingleplayerServer();
                    server.execute(() -> PortalPrototypes.send(server, byBoat, from));
                }
                veil = Math.min(1, veil + closing);
            }
            case SENT -> {
                boolean ready = mc.screen == null && mc.level.dimension() == GielinorWorld.GIELINOR && mc.player.tickCount > 20
                        && mc.levelRenderer.hasRenderedAllSections() && (!byBoat || mc.player.getVehicle() != null);
                settled = ready ? settled + 1 : 0;
                if (settled > SETTLED) {
                    step = Step.OPENING;
                    waiting = false;
                    arrivals++;
                    scene.since = 0;
                    scene.there = mc.player.getVehicle() == null ? mc.player.position() : mc.player.getVehicle().position();
                    scene.thereYaw = byBoat ? PortalPrototypes.riverYaw : PortalPrototypes.meadowYaw;
                    scene.arrived(mc);
                }
            }
            case OPENING -> {
                veil = Math.max(0, veil - opening);
                step = veil == 0 ? Step.NONE : step;
            }
            default -> {
            }
        }
    }

    /** Called after the level is drawn, with depth still there. */
    public static void render(Vec3 camera, Matrix4fc view, float partial) {
        if (scene == null && veil == 0) {
            return;
        }
        Fx fx = new Fx(camera, view);
        if (scene != null) {
            scene.draw(fx, scene.age + partial, partial);
        }
        float shown = Mth.lerp(partial, veilBefore, veil);
        if (shown > 0) {
            fx.veil(rgb, shown >= 1 ? 1 : shown * shown * (3 - 2 * shown));
        }
        fx.flush();
    }
}
