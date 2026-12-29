package io.github.ike2117.wildycraft.qa;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Climate;
//? if >=26.1 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}

/**
 * Entry point of the headless dedicated-server QA harness, invoked by the QA agent's bridge via
 * {@code -Dwildycraft.qa.side=server -Dwildycraft.qa.runtime=QaServerRuntime}. Must never import or reference client
 * classes so Forge 1.20.1 and NeoForge 1.21.1 DistCleaner accept every reachable class on {@code DEDICATED_SERVER}.
 */
public final class QaServerRuntime implements QaServerHost {
    /** 50 ms per game tick, plus 5 ms margin so millisecond truncation on 1.20.1 always clears delayedTasksMaxNextTickTime. */
    private static final long FAST_CAP_NANOS = 55_000_000L;
    /** 100x fast-forward: ~0.55 ms wall time per virtual tick so ticks fly by without starving chunk workers. */
    private static final long FAST_SCALE = 100L;
    /** After this much wall time without a tick, resume 1x wall time so waitUntilNextTick can never deadlock. */
    private static final long FALLBACK_AFTER_NANOS = 250_000_000L;
    private static final int EXIT_WATCHDOG_MS = 20_000;
    private static final int SHUTDOWN_TIMEOUT_EXIT = 73;

    private static QaServerRuntime instance;

    final MinecraftServer server;
    final QaSpec spec;
    final QaReporter reporter;
    final ServerClock clock = new ServerClock();
    final Map<Climate.Sampler, GielinorMap> maps = new IdentityHashMap<>();
    private final Object tickLock = new Object();
    private volatile long ticks;
    /** Nano time after which waits of the running test fail; Long.MAX_VALUE outside tests. */
    volatile long deadline = Long.MAX_VALUE;
    /** Currently executing test id, for per-test picture checks. */
    volatile String activeTestId;

    private QaServerRuntime(MinecraftServer server, QaSpec spec, QaReporter reporter) {
        this.server = server;
        this.spec = spec;
        this.reporter = reporter;
    }

    public static void tick(Object server) {
        get(server).onTick();
    }

    /** The bridge looks up these three for every runtime. A dedicated server only uses {@link #tick}. */
    public static void beforeTick(Object server) {
    }

    public static void afterServerTick(Object server) {
    }

    public static void frame(Object server) {
        throw new IllegalStateException("A server has no frames");
    }

    private static QaServerRuntime get(Object server) {
        if (instance == null) {
            QaSpec spec;
            QaReporter reporter;
            try {
                spec = QaSpec.read();
                reporter = new QaReporter(spec);
            } catch (Exception e) {
                System.err.println("[wildycraft-qa] FATAL: cannot start server runtime: " + e);
                e.printStackTrace();
                Runtime.getRuntime().halt(72);
                throw new IllegalStateException(e);
            }
            instance = new QaServerRuntime((MinecraftServer) server, spec, reporter);
            if (!spec.realtime()) {
                instance.clock.start();
            }
            Thread thread = new Thread(instance::runSuite, "Wildycraft QA Server");
            thread.setDaemon(true);
            thread.start();
        }
        return instance;
    }

    private void onTick() {
        clock.ticked();
        synchronized (tickLock) {
            ticks++;
            tickLock.notifyAll();
        }
    }

    private void runSuite() {
        int exit = 2;
        try {
            exit = new QaServerSuite(this).run() ? 0 : 1;
        } catch (Throwable t) {
            reporter.fatal(t);
        }
        exit(exit);
    }

    private void exit(int code) {
        clock.stop();
        reporter.close();
        System.out.println("[wildycraft-qa] exiting with " + code);
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(EXIT_WATCHDOG_MS);
            } catch (InterruptedException ignored) {
                return;
            }
            int failCode = code == 0 ? SHUTDOWN_TIMEOUT_EXIT : code;
            System.err.println("[wildycraft-qa] FATAL: server shutdown timed out after "
                    + EXIT_WATCHDOG_MS + " ms; forcing exit " + failCode);
            Runtime.getRuntime().halt(failCode);
        }, "Wildycraft QA Server exit watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        // Explicitly non-daemon (do not inherit daemon=true from the suite thread) so the JVM waits for server.halt(true)
        // to finish stopServer() and saving before exiting with the suite's exit code.
        Thread stopper = new Thread(() -> {
            server.halt(true);
            System.exit(code);
        }, "Wildycraft QA Server exit");
        stopper.setDaemon(false);
        stopper.start();
    }

    @Override
    public MinecraftServer server() {
        return server;
    }

    @Override
    public QaSpec spec() {
        return spec;
    }

    @Override
    public Map<Climate.Sampler, GielinorMap> maps() {
        return maps;
    }

    @Override
    public long ticks() {
        return ticks;
    }

    @Override
    public boolean pictures() {
        String id = activeTestId;
        return id != null ? spec.picturesFor(id) : spec.pictures();
    }

    @Override
    public <T> T await(Future<T> future, String what) {
        while (true) {
            checkDeadline(what);
            try {
                return future.get(250, TimeUnit.MILLISECONDS);
            } catch (TimeoutException ignored) {
                // Keep checking the deadline.
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException runtime) {
                    throw runtime;
                }
                if (cause instanceof Error error) {
                    throw error;
                }
                throw new IllegalStateException(cause);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
    }

    @Override
    public <T> T awaitServer(Future<T> future, BooleanSupplier begun) {
        return await(future, "server task");
    }

    @Override
    public void waitTicks(int count) {
        if (count <= 0) {
            return;
        }
        synchronized (tickLock) {
            long target = ticks + count;
            while (ticks < target) {
                checkDeadline(count + " ticks");
                try {
                    tickLock.wait(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    @Override
    public void checkDeadline(String what) {
        if (System.nanoTime() > deadline) {
            throw new QaServerContext.QaFailure("Test time limit reached while waiting for " + what);
        }
    }

    /**
     * Monotonic fast clock for headless server ticks. Advances one virtual tick (~55 ms) in ~0.55 ms of wall time after
     * each {@code tickServer}, so {@code waitUntilNextTick()} still pumps {@code runAllTasks()} and yields briefly to
     * background chunk workers without 50 ms sleeps, and falls back to 1x wall time if a tick stalls.
     */
    static final class ServerClock {
        private final Object lock = new Object();
        private boolean active;
        private long tickBase;
        private long wallBase;

        void start() {
            synchronized (lock) {
                tickBase = Util.getNanos();
                wallBase = System.nanoTime();
                active = true;
            }
            Util.timeSource = this::now;
        }

        void ticked() {
            synchronized (lock) {
                if (!active) {
                    return;
                }
                tickBase = nowLocked();
                wallBase = System.nanoTime();
            }
        }

        void stop() {
            synchronized (lock) {
                if (!active) {
                    return;
                }
                tickBase = nowLocked();
                wallBase = System.nanoTime();
                active = false;
            }
        }

        private long now() {
            synchronized (lock) {
                return nowLocked();
            }
        }

        private long nowLocked() {
            long elapsed = Math.max(0L, System.nanoTime() - wallBase);
            if (!active) {
                return tickBase + elapsed;
            }
            long fast = elapsed >= FAST_CAP_NANOS / FAST_SCALE ? FAST_CAP_NANOS : elapsed * FAST_SCALE;
            long fallback = elapsed > FALLBACK_AFTER_NANOS ? elapsed - FALLBACK_AFTER_NANOS : 0L;
            return tickBase + fast + fallback;
        }
    }
}
