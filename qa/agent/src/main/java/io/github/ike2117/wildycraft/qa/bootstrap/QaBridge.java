package io.github.ike2117.wildycraft.qa.bootstrap;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;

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

    private QaBridge() {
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
