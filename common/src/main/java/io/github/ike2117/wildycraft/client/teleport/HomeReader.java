package io.github.ike2117.wildycraft.client.teleport;

import io.github.ike2117.wildycraft.world.teleport.HomeTeleportPhase;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
//? if <26.1 {
/*import net.minecraft.client.gui.screens.ReceivingLevelScreen;
*///?}

/**
 * The home teleport of the player of this game: the camera behind them, the keys that do nothing or break it off, and the
 * light that covers the screen while one place goes and the other one loads.
 */
final class HomeReader {
    /** The veil closes as they vanish and opens as they come to, in ticks. */
    private static final int CLOSES = HomeTeleportPhase.CAST_TICKS - HomeMotion.GONE_REAL;
    private static final int OPENS = 14;
    /** With no word from the server for so long after the end of a cast, nothing comes any more. */
    private static final int MOST_WAIT = 200;
    /** The new place shows once all of it is built, or enough of it. */
    private static final int LOOKS_READY = 4;
    private static final int READY_ANYWAY = 30;
    /** Word of the arrival comes right behind the new level. If the level changes without it, they left some other way. */
    private static final int MOST_ASTRAY = 20;

    private HomeTeleportPhase phase = HomeTeleportPhase.IDLE;
    private int age;
    /** Where this stage began, and for how many ticks they have been somewhere else. */
    @Nullable
    private ClientLevel level;
    private int astray;
    /** Ticks for which the new place has been there without a loading screen. */
    private int shown;
    private boolean told;
    private boolean arrived;
    /** Keys that were down as they began do not count until they were all up once. */
    private boolean free;
    @Nullable
    private CameraType before;

    boolean isActive() {
        return phase != HomeTeleportPhase.IDLE;
    }

    /** Whether the camera is this one's, and the player's legs too. */
    boolean holds() {
        return isActive() && (phase != HomeTeleportPhase.ARRIVING || age < HomeTeleportPhase.CONTROL_TICKS);
    }

    /** {@code elapsed} is how much of the stage is over, by the same clock that the circle goes by. */
    void begin(Options options, ClientLevel in, HomeTeleportPhase to, int elapsed) {
        if (before == null) {
            before = options.getCameraType();
            options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        phase = to;
        age = elapsed;
        level = in;
        astray = 0;
        shown = 0;
        told = false;
        arrived = false;
        free = false;
    }

    /** The server said how far the cast is. The light over the screen must not close later than the circle does. */
    void follow(int elapsed) {
        if (phase == HomeTeleportPhase.CASTING) {
            age = elapsed;
        }
    }

    void end(Options options) {
        phase = HomeTeleportPhase.IDLE;
        level = null;
        giveBack(options);
    }

    private void giveBack(Options options) {
        CameraType old = before;
        before = null;
        if (old != null) {
            options.setCameraType(old);
        }
    }

    /** The server lets them arrive. Returns whether this game is ready to show it; if not, {@link #tick} says so later. */
    boolean arrive() {
        arrived = true;
        if (!told) {
            return false;
        }
        phase = HomeTeleportPhase.ARRIVING;
        age = 0;
        return true;
    }

    /** Returns true at the moment when an arrival that had to wait for this game can begin. */
    boolean tick(Minecraft mc, HomeTeleportClient client) {
        if (!isActive()) {
            return false;
        }
        // However long the new place takes to load, they are still on their way.
        age += phase == HomeTeleportPhase.HOLDING && isLoading(mc.screen) ? 0 : 1;
        ClientLevel now = mc.level;
        LocalPlayer player = mc.player;
        boolean lost = phase == HomeTeleportPhase.CASTING ? age > HomeTeleportPhase.CAST_TICKS + MOST_WAIT : age > MOST_WAIT;
        if (now == null || player == null || !player.isAlive() || lost) {
            client.stop(mc);
            return false;
        }
        if (now != level) {
            strayed(mc, client);
            return false;
        }
        if (phase == HomeTeleportPhase.ARRIVING && age >= HomeTeleportPhase.CONTROL_TICKS) {
            // The model turns with the camera again. It should begin the way it sat.
            player.setYBodyRot(client.ownYaw(player.yBodyRot));
            end(mc.options);
            return false;
        }
        if (phase != HomeTeleportPhase.HOLDING && mc.screen instanceof AbstractContainerScreen<?>) {
            client.breakOff(mc);
            return false;
        }
        return phase == HomeTeleportPhase.HOLDING && wait(mc, now, player);
    }

    /** The level was replaced. The end of a cast does that, but then the next stage begins at once. */
    private void strayed(Minecraft mc, HomeTeleportClient client) {
        astray++;
        if (phase != HomeTeleportPhase.CASTING || astray > MOST_ASTRAY) {
            client.breakOff(mc);
        }
    }

    private boolean wait(Minecraft mc, ClientLevel in, LocalPlayer player) {
        boolean there = !isLoading(mc.screen) && in.getChunkSource().hasChunk(player.getBlockX() >> 4, player.getBlockZ() >> 4);
        shown = there ? shown + 1 : 0;
        //? if >=1.21 {
        boolean whole = mc.levelRenderer.hasRenderedAllSections();
        //?} else {
        /*boolean whole = mc.levelRenderer.hasRenderedAllChunks();
        *///?}
        if (!told && (whole && shown >= LOOKS_READY || shown >= READY_ANYWAY)) {
            told = true;
            HomeTeleportClientNetwork.send(true);
        }
        return told && arrived && arrive();
    }

    static boolean isLoading(@Nullable Screen screen) {
        //? if <26.1 {
        /*if (screen instanceof ReceivingLevelScreen) {
            return true;
        }
        *///?}
        return screen instanceof LevelLoadingScreen;
    }

    /** What to do about the keys to walk and jump. Returns whether they break off the cast. */
    boolean moves(boolean pressed) {
        if (phase != HomeTeleportPhase.CASTING) {
            return false;
        }
        free |= !pressed;
        return free && pressed;
    }

    boolean isCasting() {
        return phase == HomeTeleportPhase.CASTING;
    }

    /** How much of the screen is covered in light, from 0 to 1. */
    float veil(float partial) {
        return switch (phase) {
            case IDLE -> 0;
            case CASTING -> Math.min(1, Math.max(0, (age + partial - HomeMotion.GONE_REAL) / CLOSES));
            case HOLDING -> 1;
            case ARRIVING -> Math.max(0, 1 - (age + partial) / OPENS);
        };
    }
}
