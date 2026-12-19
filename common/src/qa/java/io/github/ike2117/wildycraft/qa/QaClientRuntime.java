package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.minecraft.client.Minecraft;

/**
 * Entry point of the test-only gameplay harness, called by the QA agent's bridge after every client tick and before
 * every frame. Tests run on their own thread and hand each game action to the client thread (at the end of a tick) or
 * the integrated server thread, so test code reads top to bottom while all game state is touched on its owner thread.
 */
public final class QaClientRuntime {
    private static QaClientRuntime instance;

    final Minecraft mc;
    final QaSpec spec;
    final QaReporter reporter;
    private final ConcurrentLinkedQueue<FutureTask<?>> tickTasks = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<FrameTask> frameTasks = new ConcurrentLinkedQueue<>();
    private final Object clock = new Object();
    private volatile long ticks;
    private volatile long frames;
    /** Nano time after which waits of the running test fail; Long.MAX_VALUE outside tests. */
    volatile long deadline = Long.MAX_VALUE;

    private QaClientRuntime(Minecraft mc, QaSpec spec, QaReporter reporter) {
        this.mc = mc;
        this.spec = spec;
        this.reporter = reporter;
    }

    public static void tick(Object minecraft) {
        get(minecraft).onTick();
    }

    public static void frame(Object minecraft) {
        get(minecraft).onFrame();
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
            Thread thread = new Thread(instance::runSuite, "Wildycraft QA");
            thread.setDaemon(true);
            thread.start();
        }
        return instance;
    }

    private void onTick() {
        ticks++;
        runAll(tickTasks);
        synchronized (clock) {
            clock.notifyAll();
        }
    }

    private void onFrame() {
        frames++;
        for (Iterator<FrameTask> it = frameTasks.iterator(); it.hasNext(); ) {
            FrameTask task = it.next();
            if (frames >= task.frame) {
                it.remove();
                task.task.run();
            }
        }
    }

    private static void runAll(ConcurrentLinkedQueue<FutureTask<?>> queue) {
        // Snapshot the tasks queued before this tick began so work submitted by a waking test thread runs next tick.
        List<FutureTask<?>> batch = new ArrayList<>();
        FutureTask<?> task;
        while ((task = queue.poll()) != null) {
            batch.add(task);
        }
        for (FutureTask<?> pending : batch) {
            pending.run();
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

    long ticks() {
        return ticks;
    }

    /** Runs {@code action} on the client thread at the end of the next client tick and returns its result. */
    <T> T onClient(Callable<T> action) {
        FutureTask<T> task = new FutureTask<>(action);
        tickTasks.add(task);
        return await(task, "client task");
    }

    /** Runs {@code action} on the client thread before a frame at least {@code frames} frames from now. */
    <T> T afterFrames(int frameCount, Callable<T> action) {
        FutureTask<T> task = new FutureTask<>(action);
        frameTasks.add(new FrameTask(frames + frameCount, task));
        return await(task, "frame task");
    }

    <T> T await(Future<T> future, String what) {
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

    /** Blocks the test thread until {@code count} more client ticks have passed. */
    void waitTicks(int count) {
        long target = ticks + count;
        synchronized (clock) {
            while (ticks < target) {
                checkDeadline(count + " ticks");
                try {
                    clock.wait(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    void checkDeadline(String what) {
        if (System.nanoTime() > deadline) {
            throw new QaContext.QaFailure("Test time limit reached while waiting for " + what);
        }
    }

    private record FrameTask(long frame, FutureTask<?> task) {
    }
}
