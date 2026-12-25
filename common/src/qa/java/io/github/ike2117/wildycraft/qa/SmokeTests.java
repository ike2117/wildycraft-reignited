package io.github.ike2117.wildycraft.qa;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;

/** Checks that the mod loads and that the harness can drive the game. */
final class SmokeTests {
    /** Far longer than a frame or a garbage collection, and far shorter than the clock's patience. */
    private static final long STALL_MILLIS = 700;
    /** The client may be two ticks ahead of the server, by where their ticks fall. More than that needs the server. */
    private static final int TICKS_AFTER = 4;
    private static final int SLOWEST_SECONDS = 15;

    private SmokeTests() {
    }

    static void world(QaContext q) {
        QaContext.check(Platform.isModLoaded(WildycraftMod.MOD_ID), "wildycraft is not loaded");
        q.input.hold("minecraft:stone");
        q.input.aim(0, QaSuite.FLOOR, 2, Direction.UP);
        q.input.use();
        QaContext.equal(q.block(0, QaSuite.FLOOR + 1, 2), "minecraft:stone", "placed block");
        q.screenshot("smoke-world.png");
        q.note("mod loaded, placed a block");
    }

    /** However long a thread hangs, the other two wait for it, and no tick runs that the test cannot react to. */
    static void lockstep(QaContext q) throws Exception {
        if (q.spec.realtime()) {
            q.note("not in lockstep");
            return;
        }
        q.ticks(1);
        stall(q, "client", () -> q.client(() -> Thread.sleep(STALL_MILLIS)), () -> true);
        serverStall(q);
        stall(q, "test", () -> Thread.sleep(STALL_MILLIS), () -> true);
        serverWaitsForTime(q);
        q.note("no tick passed unseen while the client, the server or the test hung");
    }

    /** The game's server has loops that only end once time passes. A test that wants something from it must not stop time. */
    private static void serverWaitsForTime(QaContext q) {
        server(q).execute(() -> {
            long until = QaClock.gameMillis() + STALL_MILLIS;
            long deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(1);
            while (QaClock.gameMillis() < until && System.nanoTime() < deadline) {
                Thread.onSpinWait();
            }
        });
        long start = System.nanoTime();
        serverTicks(q);
        long seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - start);
        QaContext.check(seconds < SLOWEST_SECONDS, "a server that waited for " + STALL_MILLIS + " ms to pass took " + seconds + " s");
    }

    /** The test must not wait for this hang itself, or the clock only ever waits for the test. */
    private static void serverStall(QaContext q) throws Exception {
        MinecraftServer server = server(q);
        CountDownLatch started = new CountDownLatch(1);
        AtomicBoolean over = new AtomicBoolean();
        stall(q, "server", () -> {
            server.execute(() -> {
                started.countDown();
                // Not parkNanos: the clock unparks the server thread at every frame.
                try {
                    Thread.sleep(STALL_MILLIS);
                    over.set(true);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            QaContext.check(started.await(10, TimeUnit.SECONDS), "the server never began to hang");
        }, over::get);
    }

    /** {@code over} is read right after the ticks, before anything here waits for the server itself. */
    private static void stall(QaContext q, String thread, QaContext.Action hang, BooleanSupplier over) throws Exception {
        int stalls = q.runtime.clock.stalls();
        int serverTicks = serverTicks(q);
        long ticks = q.runtime.ticks();
        hang.run();
        // A task for the client runs at the end of its next tick.
        long during = q.runtime.ticks() - ticks;
        q.ticks(TICKS_AFTER);
        QaContext.check(over.getAsBoolean(), "the client ticked on while the " + thread + " hung");
        long passed = q.runtime.ticks() - ticks;
        QaContext.equal(passed, during + TICKS_AFTER, "client ticks after the " + thread + " hung");
        QaContext.check(during <= 1, during + " client ticks passed while the " + thread + " hung");
        QaContext.equal(q.runtime.clock.stalls(), stalls, "times the clock went on while the " + thread + " hung");
        int server = serverTicks(q) - serverTicks;
        QaContext.check(Math.abs(server - passed) <= 2, server + " server ticks in " + passed + " client ticks when the "
                + thread + " hung");
    }

    private static int serverTicks(QaContext q) {
        MinecraftServer server = server(q);
        return q.server(server::getTickCount);
    }

    private static MinecraftServer server(QaContext q) {
        return Objects.requireNonNull(q.mc.getSingleplayerServer(), "integrated server");
    }
}
