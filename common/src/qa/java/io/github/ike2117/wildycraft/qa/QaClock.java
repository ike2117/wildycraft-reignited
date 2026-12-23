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
 * <p>The clock never stops for good: when the client is busy for {@link #GRACE_NANOS} (loading, joining, leaving), it runs
 * at normal speed until the next frame, as the server needs it to go on. Everything outside {@code Util}, such as the
 * tests' time limits, stays on the wall clock.
 */
final class QaClock {
    /** 30 frames per second, the frame limit of a run in real time. */
    private static final long FRAME_NANOS = 1_000_000_000L / 30;
    private static final long TICK_NANOS = 50_000_000L;
    /** The last ticks of a longer wait have all their frames again, for whatever the test does next. */
    private static final int FINE_TICKS = 2;
    /** While a test only lets time pass, one frame in this many is drawn. */
    private static final int DRAWN_FRAME = 4;
    private static final long GRACE_NANOS = 250_000_000L;
    /** The longest wait of one frame for the server or the test thread. */
    private static final long MAX_WAIT_NANOS = 2_000_000_000L;
    private static final long POLL_MILLIS = 5;

    private final Object lock = new Object();
    private final BooleanSupplier paused;
    private boolean active;
    /** The clock at the last frame, in game nanoseconds, and the wall clock at that moment. */
    private long gameNanos;
    private long frameNanos;
    private boolean testBusy;
    private boolean held;
    /** Until then a frame may be a whole tick long. */
    private long coarseUntil;
    private int coarseFrames;
    private long serverTicks;
    private Thread server;
    /** Server ticks and game time when they were last known to agree. */
    private long syncTicks;
    private long syncNanos;
    /** The number of server ticks when one last failed to come; none has by the start. */
    private long silentSince;
    private int stalls;

    QaClock(BooleanSupplier paused) {
        this.paused = paused;
    }

    /** Takes over the game's clock, continuing from where it is. */
    void start() {
        synchronized (lock) {
            gameNanos = Util.getNanos();
            frameNanos = System.nanoTime();
            active = true;
            resync();
        }
        Util.timeSource = this::now;
    }

    /** From here on the clock runs at normal speed. It cannot go back to the game's own, which is behind by now. */
    void stop() {
        synchronized (lock) {
            gameNanos = now();
            frameNanos = System.nanoTime() - GRACE_NANOS;
            active = false;
            lock.notifyAll();
        }
    }

    private long now() {
        synchronized (lock) {
            return gameNanos + Math.max(0L, System.nanoTime() - frameNanos - GRACE_NANOS);
        }
    }

    /**
     * Called on the client thread before each frame, which will then run the ticks that have become due.
     *
     * @param inTask whether the client draws this frame inside a task of the test thread, such as loading a world; the
     *               test thread cannot finish before the frame then
     * @return whether nobody will look at the frame, so that it need not be drawn
     */
    boolean frame(boolean inTask) {
        synchronized (lock) {
            if (!active) {
                return false;
            }
            boolean inStep = inTask || waitUntil(() -> !testBusy, "the test thread");
            // A server that is starting, stopping or paused does not tick. After one wait for it, only a tick counts.
            boolean serverRuns = serverTicks != silentSince && !paused.getAsBoolean();
            if (serverRuns && !waitUntil(() -> serverTicks - syncTicks >= (gameNanos - syncNanos) / TICK_NANOS, "the server")) {
                silentSince = serverTicks;
                inStep = false;
            }
            long before = gameNanos;
            gameNanos = now();
            frameNanos = System.nanoTime();
            if (!active) {
                return false;
            }
            if (!inStep || !serverRuns || gameNanos != before) {
                resync();
            }
            boolean coarse = gameNanos + TICK_NANOS <= coarseUntil;
            if (!held) {
                gameNanos += coarse ? TICK_NANOS : FRAME_NANOS;
            }
            coarseFrames = coarse ? coarseFrames + 1 : 0;
            // It may be asleep until the next tick, by the wall clock.
            LockSupport.unpark(server);
            return coarseFrames % DRAWN_FRAME != 0;
        }
    }

    private void resync() {
        syncTicks = serverTicks;
        syncNanos = gameNanos;
    }

    private boolean waitUntil(BooleanSupplier condition, String what) {
        long deadline = System.nanoTime() + MAX_WAIT_NANOS;
        while (active && !condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                stalls++;
                System.out.println("[wildycraft-qa] the clock went on without " + what);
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

    /** Called on the server thread after every tick. */
    void serverTicked() {
        synchronized (lock) {
            serverTicks++;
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

    /** Frames go on but time stands still, while the test thread waits for a screenshot to be written. */
    void hold() {
        synchronized (lock) {
            held = true;
            testBusy = false;
            lock.notifyAll();
        }
    }

    void release() {
        synchronized (lock) {
            held = false;
            testBusy = true;
        }
    }

    /** How often the server or the test thread was too slow for the clock to wait. */
    int stalls() {
        synchronized (lock) {
            return stalls;
        }
    }
}
