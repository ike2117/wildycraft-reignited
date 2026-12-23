package io.github.ike2117.wildycraft.qa.bootstrap;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;

/**
 * Called by the code the test-only agent adds to {@code Minecraft}. Lives on the bootstrap class path, so it may only
 * use {@code java.*}. On the first call it loads the version-specific QA runtime jar in a child of the game's class
 * loader, then forwards every tick and frame to {@code tick(Object)} and {@code frame(Object)} of the runtime class that
 * {@code -Dwildycraft.qa.runtime} names, {@code QaClientRuntime} by default.
 */
public final class QaBridge {
    /**
     * Whether the current frame is not to be drawn, set by the runtime before each. Only the client thread uses it.
     */
    public static boolean skipFrame;
    private static Method tick;
    private static Method frame;
    private static boolean failed;

    private QaBridge() {
    }

    public static void onTick(Object minecraft) {
        call(minecraft, true);
    }

    public static void onFrame(Object minecraft) {
        call(minecraft, false);
    }

    private static void call(Object minecraft, boolean isTick) {
        if (failed) {
            return;
        }
        try {
            if (tick == null) {
                String jar = System.getProperty("wildycraft.qa.jar");
                if (jar == null) {
                    throw new IllegalStateException("wildycraft.qa.jar is not set");
                }
                URL[] urls = {new File(jar).toURI().toURL()};
                ClassLoader loader = new URLClassLoader("wildycraft-qa", urls, minecraft.getClass().getClassLoader());
                Class<?> runtime = Class.forName("io.github.ike2117.wildycraft.qa."
                        + System.getProperty("wildycraft.qa.runtime", "QaClientRuntime"), true, loader);
                frame = runtime.getMethod("frame", Object.class);
                tick = runtime.getMethod("tick", Object.class);
            }
            (isTick ? tick : frame).invoke(null, minecraft);
        } catch (Throwable t) {
            // The runtime reports its own failures; this only catches a runtime that cannot load or lets one escape.
            failed = true;
            System.err.println("[wildycraft-qa] FATAL: QA runtime failed: " + t);
            t.printStackTrace();
            Runtime.getRuntime().halt(71);
        }
    }
}
