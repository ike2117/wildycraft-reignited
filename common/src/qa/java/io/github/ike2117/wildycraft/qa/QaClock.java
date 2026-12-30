package io.github.ike2117.wildycraft.qa;

import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
//? if >=26.1 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}

/**
 * Game time for the tests. Minecraft takes every tick, client and server, from {@code Util.timeSource}. In lockstep
 * mode that clock does not follow the wall clock: the client moves it on by a thirtieth of a second per frame, however
 * fast it renders, and only once the integrated server has run the ticks that are due and the test thread has nothing
 * left to do. So the game sees its normal 20 ticks per second, no tick is shortened or skipped, and a test's reaction to
 * one tick always comes before the next. While a test only lets time pass, there is one frame per tick instead of one
 * and a half, as software rendering is what takes the time.
 *
 * <p>A hang costs no game time: however long the client's frame, the server's tick or the test's next step takes, the
 * others wait, and no client tick runs before the test has reacted to the one before. The clock never stops for good,
 * though. No wait of a frame is longer than {@link #PATIENCE_NANOS}, and if the next frame does not come for that long,
 * the clock runs at normal speed until it does. While no server ticks (loading a world, joining), it does so after
 * {@link #GRACE_NANOS}, as a server needs time to pass to start, and the client may wait for that inside a frame.
 * Everything outside {@code Util}, such as the tests' time limits, stays on the wall clock.
 */
final class QaClock {
    /** 30 frames per second, the frame limit of a run in real time. */
    private static final long FRAME_NANOS = 1_000_000_000L / 30;
    private static final long TICK_NANOS = 50_000_000L;
    /** The last ticks of a longer wait have all their frames again, for whatever the test does next. */
    private static final int FINE_TICKS = 2;
    /** While a test only lets time pass, one frame in this many is drawn. */
    private static final int DRAWN_FRAME = 4;
    /** While it waits for the game to load its resources, or checks a land that nobody is in, one in this many. */
    private static final int RARE_FRAME = 16;
    private static final long GRACE_NANOS = 250_000_000L;
    /** Far longer than a garbage collection, a slow frame or a server tick that generates a dimension. */
    private static final long PATIENCE_NANOS = 10_000_000_000L;
    private static final long POLL_MILLIS = 5;
    /** Brief yield on skipped frames while no server ticks (leaving or opening a world) so the client does not starve world I/O. */
    private static final long IDLE_PARK_NANOS = 2_000_000L;
    /** Nothing but a loop that waits for time to pass reads the clock so often in one server tick. */
    private static final int SPINNING = 100_000;

    private final Object lock = new Object();
    private boolean active;
    /** The clock as the last frame set it, in game nanoseconds. */
    private long gameNanos;
    /** From this moment of the wall clock on, the clock runs by itself, unless a frame is waiting. */
    private long freeFrom;
    private boolean waiting;
    /** Whether a server was ticking at the last frame, so that nothing needed the clock to run by itself after it. */
    private boolean lockstep;
    /** Whether a test closes the world, so that its server is no longer waited for. */
    private boolean detached;
    private boolean testBusy;
    /** How often {@link #hold} was called without a {@link #release} yet. */
    private int held;
    /** Until then a frame may be a whole tick long. */
    private long coarseUntil;
    private int coarseFrames;
    /** Whether nobody looks at any frame until further notice. */
    private boolean unseen;
    private boolean rare;
    private long serverTicks;
    private Thread server;
    /** Whether the client waits for the server to tick, or the test for the server to begin a task. */
    private boolean serverAwaited;
    private boolean taskAwaited;
    /** How often the server has read the clock since its last tick, while someone waited for it. */
    private int serverReads;
    /** Server ticks and game time when they were last known to agree. */
    private long syncTicks;
    private long syncNanos;
    /** The number of server ticks when one last failed to come; none has by the start. */
    private long silentSince;
    private int stalls;
    /** Client ticks since the last frame began. */
    private int frameTicks;

    /** The time the game goes by. */
    static long gameMillis() {
        return Util.getMillis();
    }

    /** Takes over the game's clock, continuing from where it is. */
    void start() {
        synchronized (lock) {
            gameNanos = Util.getNanos();
            freeFrom = System.nanoTime() + GRACE_NANOS;
            active = true;
            resync();
        }
        Util.timeSource = this::now;
    }

    /** From here on the clock runs at normal speed. It cannot go back to the game's own, which is behind by now. */
    void stop() {
        synchronized (lock) {
            gameNanos = now();
            freeFrom = System.nanoTime();
            waiting = false;
            active = false;
            lock.notifyAll();
        }
    }

    private long now() {
        synchronized (lock) {
            return (waiting ? gameNanos : gameNanos + Math.max(0L, System.nanoTime() - freeFrom)) + spent();
        }
    }

    /**
     * Some of the server's work goes on until the time for its tick is up, such as unloading chunks on 1.21.1, where one
     * that is not ready goes to the end of the queue again and again. That time never passes while the others wait for the
     * tick. So a server that does nothing but look at the clock finds that its tick has taken as long as it may.
     */
    private long spent() {
        if (!serverAwaited && !taskAwaited || Thread.currentThread() != server) {
            return 0;
        }
        serverReads = Math.min(serverReads + 1, SPINNING);
        return serverReads < SPINNING ? 0 : TICK_NANOS;
    }

    /**
     * Called on the client thread before each frame, which will then run the ticks that have become due.
     *
     * @param inTask whether the client draws this frame inside a task of the test thread, such as loading a world; the
     *               test thread cannot finish before the frame then
     * @return whether nobody will look at the frame, so that it need not be drawn
     */
    boolean frame(boolean inTask) {
        boolean skip;
        boolean idle;
        synchronized (lock) {
            if (!active) {
                return false;
            }
            // A frame drawn inside a task must not restart the count of the frame around it.
            if (!inTask) {
                frameTicks = 0;
            }
            catchUp();
            waiting = true;
            if (!inTask) {
                waitUntil(() -> !testBusy, "the test thread");
            }
            // A server that is starting or stopping does not tick. After one wait for it, only a tick counts.
            boolean serverRuns = !detached && serverTicks != silentSince;
            if (serverRuns && !serverCatchesUp()) {
                silentSince = serverTicks;
                serverRuns = false;
            }
            if (!active) {
                return false;
            }
            waiting = false;
            lockstep = !detached && serverTicks != silentSince;
            freeFrom = System.nanoTime() + patience();
            if (serverRuns) {
                dropSurplus();
            } else {
                resync();
            }
            boolean coarse = unseen || gameNanos + TICK_NANOS <= coarseUntil;
            if (held == 0) {
                gameNanos += coarse ? TICK_NANOS : FRAME_NANOS;
            }
            coarseFrames = coarse ? coarseFrames + 1 : 0;
            // It may be asleep until the next tick, by the wall clock.
            LockSupport.unpark(server);
            skip = coarseFrames % (rare ? RARE_FRAME : DRAWN_FRAME) != 0;
            idle = !lockstep && skip;
        }
        if (idle) {
            LockSupport.parkNanos(IDLE_PARK_NANOS);
        }
        return skip;
    }

    private boolean serverCatchesUp() {
        serverAwaited = true;
        boolean caughtUp = waitUntil(() -> serverTicks - syncTicks >= (gameNanos - syncNanos) / TICK_NANOS, "the server");
        serverAwaited = false;
        return caughtUp;
    }

    /** Takes over the time that has passed by itself since the last frame, if any. */
    private void catchUp() {
        long now = now();
        if (now == gameNanos) {
            return;
        }
        if (lockstep) {
            stalls++;
            System.out.println("[wildycraft-qa] the clock went on without the client");
        }
        gameNanos = now;
        resync();
    }

    /** How long the client may take before the clock runs by itself. */
    private long patience() {
        return lockstep ? PATIENCE_NANOS : GRACE_NANOS;
    }

    /**
     * The server counts more passes than game ticks, such as those while it prepares a world, and each one kept would
     * let the client run a tick further without it. One stays, as the server's ticks fall at other moments than the
     * client's: without it, the client could wait for a tick that is not due yet.
     */
    private void dropSurplus() {
        long due = (gameNanos - syncNanos) / TICK_NANOS;
        syncTicks = Math.max(syncTicks, serverTicks - due - 1);
    }

    private void resync() {
        syncTicks = serverTicks;
        syncNanos = gameNanos;
    }

    private boolean waitUntil(BooleanSupplier condition, String what) {
        long deadline = System.nanoTime() + PATIENCE_NANOS;
        while (active && !condition.getAsBoolean()) {
            if (System.nanoTime() - deadline > 0) {
                stalls++;
                System.out.println("[wildycraft-qa] the clock went on without " + what + ", while the server was at");
                for (StackTraceElement at : server == null ? new StackTraceElement[0] : server.getStackTrace()) {
                    System.out.println("[wildycraft-qa]     " + at);
                }
                return false;
            }
            try {
                lock.wait(POLL_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return true;
    }

    /**
     * Called on the client thread before each tick. A frame normally runs one at the most, and has already waited for the
     * test thread. But a change of dimension draws a frame in the middle of another one whose tick is still due, and a
     * frame that makes up for lost time has several. The test's reaction to one tick comes before the next then, too.
     */
    void beforeTick(boolean inTask) {
        synchronized (lock) {
            if (!active || inTask || ++frameTicks == 1) {
                return;
            }
            catchUp();
            waiting = true;
            waitUntil(() -> !testBusy, "the test thread");
            if (!active) {
                return;
            }
            waiting = false;
            freeFrom = System.nanoTime() + patience();
        }
    }

    /**
     * Called on the server thread after every tick, also those that a paused server skips. Changing the dimension can
     * pause and resume the game between two frames, so the client cannot tell which ticks were skipped.
     */
    void serverTicked() {
        synchronized (lock) {
            serverTicks++;
            serverReads = 0;
            server = Thread.currentThread();
            lock.notifyAll();
        }
    }

    /**
     * The client is about to do what the test thread waits for, and the test's next steps come before the next frame.
     * Called ahead of it, as the test thread may be waiting for the next thing already right after it.
     */
    void testBusy() {
        synchronized (lock) {
            testBusy = true;
        }
    }

    /** The test thread asks the client for something and has nothing else to do, so time may go on until it is done. */
    void testWaits(Runnable request) {
        synchronized (lock) {
            // In one step: testBusy() for this request cannot come before.
            request.run();
            testBusy = false;
            lock.notifyAll();
        }
    }

    /** Like {@link #testWaits(Runnable)}, for a test that lets this many client ticks pass. */
    void testWaits(int ticks, Runnable request) {
        synchronized (lock) {
            coarseUntil = gameNanos + (ticks - FINE_TICKS) * TICK_NANOS;
            testWaits(request);
        }
    }

    /** While a test waits for something that no frame shows, there is one frame per tick, however the test waits. */
    void unseen(boolean unseen) {
        synchronized (lock) {
            this.unseen = unseen;
        }
    }

    /** Whether fewer of the unseen frames are drawn than usual. Every tick and every upload to the graphics driver still takes place. */
    void rare(boolean rare) {
        synchronized (lock) {
            this.rare = rare;
        }
    }

    /** Whether the test thread is waiting for a task that the server has yet to begin. */
    void taskAwaited(boolean awaited) {
        synchronized (lock) {
            taskAwaited = awaited;
        }
    }

    /**
     * The test thread has been waiting for a task that the server does not begin. The server may be in the middle of a tick
     * that only ends once time passes, and the client's frames, which would let it pass, wait for the test. So one frame's
     * time passes here. The client makes up for it later.
     */
    void testStuck() {
        synchronized (lock) {
            if (active && testBusy) {
                catchUp();
                gameNanos += FRAME_NANOS;
                LockSupport.unpark(server);
            }
        }
    }

    /** The server is about to stop on purpose. The clock runs without it, at up to normal speed, until {@link #attach}. */
    void detach() {
        synchronized (lock) {
            detached = true;
            lockstep = false;
        }
    }

    /** A new server ticks. */
    void attach() {
        synchronized (lock) {
            detached = false;
            resync();
        }
    }

    /** Frames go on but time stands still, while the test thread waits for a screenshot to be written. */
    void hold() {
        synchronized (lock) {
            held++;
            testBusy = false;
            lock.notifyAll();
        }
    }

    void release() {
        synchronized (lock) {
            held--;
            testBusy = true;
        }
    }

    /** How often the client, the server or the test thread was too slow for the clock to wait. */
    int stalls() {
        synchronized (lock) {
            return stalls;
        }
    }
}
