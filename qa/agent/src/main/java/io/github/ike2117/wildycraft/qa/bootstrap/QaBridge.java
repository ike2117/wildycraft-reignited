package io.github.ike2117.wildycraft.qa.bootstrap;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Called by the code the test-only agent adds to {@code Minecraft}. Lives on the bootstrap class path, so it may only
 * use {@code java.*}. On the first call it loads the version-specific QA runtime jar in a child of the game's class
 * loader, then forwards to {@code beforeTick(Object)}, {@code tick(Object)}, {@code frame(Object)} and
 * {@code afterServerTick(Object)} of the runtime class that {@code -Dwildycraft.qa.runtime} names,
 * {@code QaClientRuntime} by default.
 */
public final class QaBridge {
    /**
     * Whether the current frame is not to be drawn, set by the runtime before each. Only the client thread uses it.
     */
    public static boolean skipFrame;
    private static Method beforeTick;
    private static Method tick;
    private static Method frame;
    private static Method afterServerTick;
    private static boolean failed;

    /** What {@code StageTimers} measured, for each thread that ran any of it. */
    private static final Queue<Timers> TIMERS = new ConcurrentLinkedQueue<>();
    private static final ThreadLocal<Timers> OWN_TIMERS = ThreadLocal.withInitial(() -> {
        Timers timers = new Timers();
        TIMERS.add(timers);
        return timers;
    });

    private QaBridge() {
    }

    /** One thread's timers. Only that thread writes them. */
    private static final class Timers {
        private static final int MAX_DEPTH = 64;
        private final Map<Object, long[]> totals = new IdentityHashMap<>();
        private final Object[] keys = new Object[MAX_DEPTH];
        private final long[] starts = new long[MAX_DEPTH];
        private int depth;
    }

    /** At the start of a timed method. The key is the name of a stage, as a constant, or a feature. */
    public static void enter(Object key) {
        Timers timers = OWN_TIMERS.get();
        timers.keys[timers.depth] = key;
        timers.starts[timers.depth++] = System.nanoTime();
    }

    /** At its end. */
    public static void exit() {
        long now = System.nanoTime();
        Timers timers = OWN_TIMERS.get();
        int at = --timers.depth;
        synchronized (timers) {
            long[] total = timers.totals.computeIfAbsent(timers.keys[at], key -> new long[2]);
            total[0]++;
            total[1] += now - timers.starts[at];
        }
    }

    /** The calls and nanoseconds of every key since the last call of this. The keys are compared by identity. */
    public static Map<Object, long[]> takeTimings() {
        Map<Object, long[]> sums = new IdentityHashMap<>();
        for (Timers timers : TIMERS) {
            synchronized (timers) {
                timers.totals.forEach((key, total) -> {
                    long[] sum = sums.computeIfAbsent(key, any -> new long[2]);
                    sum[0] += total[0];
                    sum[1] += total[1];
                });
                timers.totals.clear();
            }
        }
        return sums;
    }

    public static void beforeTick(Object minecraft) {
        if (load(minecraft)) {
            call(beforeTick, minecraft);
        }
    }

    public static void onTick(Object minecraft) {
        if (load(minecraft)) {
            call(tick, minecraft);
        }
    }

    public static void onFrame(Object minecraft) {
        if (load(minecraft)) {
            call(frame, minecraft);
        }
    }

    /** On the thread of an integrated server, which only starts long after the first frame has loaded the runtime. */
    public static void afterServerTick(Object server) {
        if (!failed) {
            call(afterServerTick, server);
        }
    }

    /** Loads the runtime if that has not happened yet; false if it has failed. */
    private static boolean load(Object minecraft) {
        if (failed || tick != null) {
            return !failed;
        }
        try {
            String jar = System.getProperty("wildycraft.qa.jar");
            if (jar == null) {
                throw new IllegalStateException("wildycraft.qa.jar is not set");
            }
            URL[] urls = {new File(jar).toURI().toURL()};
            ClassLoader loader = new URLClassLoader("wildycraft-qa", urls, minecraft.getClass().getClassLoader());
            Class<?> runtime = Class.forName("io.github.ike2117.wildycraft.qa."
                    + System.getProperty("wildycraft.qa.runtime", "QaClientRuntime"), true, loader);
            beforeTick = runtime.getMethod("beforeTick", Object.class);
            frame = runtime.getMethod("frame", Object.class);
            afterServerTick = runtime.getMethod("afterServerTick", Object.class);
            tick = runtime.getMethod("tick", Object.class);
            return true;
        } catch (Throwable t) {
            fail(t);
            return false;
        }
    }

    private static void call(Method method, Object minecraft) {
        try {
            method.invoke(null, minecraft);
        } catch (Throwable t) {
            fail(t);
        }
    }

    /** The runtime reports its own failures; this is only for a runtime that cannot load or lets one escape. */
    private static void fail(Throwable cause) {
        failed = true;
        System.err.println("[wildycraft-qa] FATAL: QA runtime failed: " + cause);
        cause.printStackTrace();
        Runtime.getRuntime().halt(71);
    }
}
