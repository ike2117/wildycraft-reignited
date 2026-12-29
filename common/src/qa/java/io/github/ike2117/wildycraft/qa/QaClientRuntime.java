package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Climate;

/**
 * Entry point of the test-only gameplay harness, called by the QA agent's bridge before and after every client tick,
 * before every frame and after every tick of the integrated server. Tests run on their own thread and hand each game action to the client thread (at the end of a tick) or
 * the integrated server thread, so test code reads top to bottom while all game state is touched on its owner thread.
 */
public final class QaClientRuntime implements QaServerHost {
    /** So many quarters of a second a task of the server may take to begin. */
    private static final int STUCK_POLLS = 4;
    private static QaClientRuntime instance;

    final Minecraft mc;
    final QaSpec spec;
    final QaReporter reporter;
    final QaClock clock;
    final QaTimes times = new QaTimes();
    /** Maps of the worlds opened so far, by their noise. Only for the test thread; see {@link GielinorMap#known}. */
    final Map<Climate.Sampler, GielinorMap> maps = new IdentityHashMap<>();
    private final ConcurrentLinkedQueue<FutureTask<?>> tickTasks = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<FrameTask> frameTasks = new ConcurrentLinkedQueue<>();
    private final Object tickLock = new Object();
    private volatile long ticks;
    private volatile long frames;
    /** Whether the client thread is running a task of the test thread; only that thread uses this. */
    private boolean inTask;
    /** The tick the test thread waits for. It and changes to {@link #ticks} are guarded by {@link #tickLock}. */
    private long wantedTick = Long.MAX_VALUE;
    /** Nano time after which waits of the running test fail; Long.MAX_VALUE outside tests. */
    volatile long deadline = Long.MAX_VALUE;
    /** Currently executing test id, for per-test picture checks. */
    volatile String activeTestId;

    private QaClientRuntime(Minecraft mc, QaSpec spec, QaReporter reporter) {
        this.mc = mc;
        this.spec = spec;
        this.reporter = reporter;
        this.clock = new QaClock();
    }

    public static void beforeTick(Object minecraft) {
        QaClientRuntime runtime = get(minecraft);
        runtime.clock.beforeTick(runtime.inTask);
    }

    public static void tick(Object minecraft) {
        get(minecraft).onTick();
    }

    public static void frame(Object minecraft) {
        get(minecraft).onFrame();
    }

    /** Called on the server thread. A server that has yet to tick also comes here, while it loads its world. */
    public static void afterServerTick(Object server) {
        if (((MinecraftServer) server).getTickCount() > 0) {
            instance.clock.serverTicked();
        }
    }

    private static QaClientRuntime get(Object minecraft) {
        if (instance == null) {
            QaSpec spec;
            QaReporter reporter;
            try {
                spec = QaSpec.read();
                reporter = new QaReporter(spec);
            } catch (Exception e) {
                // Without a readable spec there is nowhere to report; the launcher sees no results and fails.
                System.err.println("[wildycraft-qa] FATAL: cannot start: " + e);
                e.printStackTrace();
                Runtime.getRuntime().halt(72);
                throw new IllegalStateException(e);
            }
            instance = new QaClientRuntime((Minecraft) minecraft, spec, reporter);
            if (!spec.realtime()) {
                instance.clock.start();
            }
            Thread thread = new Thread(instance::runSuite, "Wildycraft QA");
            thread.setDaemon(true);
            thread.start();
        }
        return instance;
    }

    private void onTick() {
        synchronized (tickLock) {
            if (ticks + 1 >= wantedTick) {
                wantedTick = Long.MAX_VALUE;
                clock.testBusy();
            }
            ticks++;
        }
        runTickTasks();
        synchronized (tickLock) {
            tickLock.notifyAll();
        }
    }

    private void onFrame() {
        times.frameEnds();
        frames++;
        for (Iterator<FrameTask> it = frameTasks.iterator(); it.hasNext(); ) {
            FrameTask task = it.next();
            if (frames >= task.frame) {
                it.remove();
                clock.testBusy();
                task.task.run();
            }
        }
        boolean skip = clock.frame(inTask);
        times.frameBegins(skip);
        QaCompat.skipFrame(mc, skip);
    }

    private void runTickTasks() {
        // Snapshot the tasks queued before this tick began so work submitted by a waking test thread runs next tick.
        List<FutureTask<?>> batch = new ArrayList<>();
        FutureTask<?> task;
        while ((task = tickTasks.poll()) != null) {
            batch.add(task);
        }
        for (FutureTask<?> pending : batch) {
            clock.testBusy();
            inTask = true;
            pending.run();
            inTask = false;
        }
    }

    private void runSuite() {
        int exit = 2;
        try {
            exit = new QaSuite(this).run() ? 0 : 1;
        } catch (Throwable t) {
            reporter.fatal(t);
        }
        exit(exit);
    }

    private void exit(int code) {
        // The server may need time to pass to stop, and this thread no longer asks for any.
        clock.stop();
        reporter.close();
        System.out.println("[wildycraft-qa] exiting with " + code);
        Thread halt = new Thread(() -> {
            try {
                Thread.sleep(20_000);
            } catch (InterruptedException ignored) {
            }
            Runtime.getRuntime().halt(code);
        }, "Wildycraft QA exit watchdog");
        halt.setDaemon(true);
        halt.start();
        System.exit(code);
    }

    @Override
    public MinecraftServer server() {
        return mc.getSingleplayerServer();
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
    public void unseen(Runnable steps) {
        clock.unseen(true);
        try {
            steps.run();
        } finally {
            clock.unseen(false);
        }
    }

    @Override
    public void unseen(boolean unseen) {
        clock.unseen(unseen);
    }

    @Override
    public void rare(boolean rare) {
        clock.rare(rare);
    }

    @Override
    public boolean pictures() {
        String id = activeTestId;
        return id != null ? spec.picturesFor(id) : spec.pictures();
    }

    /** Runs {@code action} on the client thread at the end of the next client tick and returns its result. */
    <T> T onClient(Callable<T> action) {
        FutureTask<T> task = new FutureTask<>(action);
        clock.testWaits(() -> tickTasks.add(task));
        return await(task, "client task");
    }

    /** Runs {@code action} on the client thread before a frame at least {@code frames} frames from now. */
    <T> T afterFrames(int frameCount, Callable<T> action) {
        FutureTask<T> task = new FutureTask<>(action);
        clock.testWaits(() -> frameTasks.add(new FrameTask(frames + frameCount, task)));
        return await(task, "frame task");
    }

    @Override
    public <T> T await(Future<T> future, String what) {
        return await(future, what, () -> true);
    }

    /** Waits for a task of the server. Should the server not even begin it for a second, game time moves on. */
    @Override
    public <T> T awaitServer(Future<T> future, BooleanSupplier begun) {
        try {
            return await(future, "server task", begun);
        } finally {
            clock.taskAwaited(false);
        }
    }

    private <T> T await(Future<T> future, String what, BooleanSupplier begun) {
        int polls = 0;
        while (true) {
            checkDeadline(what);
            try {
                return future.get(250, TimeUnit.MILLISECONDS);
            } catch (TimeoutException ignored) {
                // Keep checking the deadline.
                clock.taskAwaited(!begun.getAsBoolean());
                if (++polls >= STUCK_POLLS && !begun.getAsBoolean()) {
                    clock.testStuck();
                }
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

    /** Blocks the test thread until {@code count} more client ticks have passed. */
    @Override
    public void waitTicks(int count) {
        if (count <= 0) {
            return;
        }
        synchronized (tickLock) {
            // In one step with the count: a tick in between would make the client run past the target.
            long target = ticks + count;
            clock.testWaits(count, () -> wantedTick = target);
            try {
                awaitTick(target, count);
            } finally {
                // A wait that gave up must not leave its target for the next test to run into.
                wantedTick = Long.MAX_VALUE;
            }
        }
    }

    /** Call with {@code tickLock} held. */
    private void awaitTick(long target, int count) {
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

    @Override
    public void checkDeadline(String what) {
        if (System.nanoTime() > deadline) {
            throw new QaServerContext.QaFailure("Test time limit reached while waiting for " + what);
        }
    }

    private record FrameTask(long frame, FutureTask<?> task) {
    }
}
