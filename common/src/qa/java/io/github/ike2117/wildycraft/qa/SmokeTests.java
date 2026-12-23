package io.github.ike2117.wildycraft.qa;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;

/** Checks that the mod loads and that the harness can drive the game. */
final class SmokeTests {
    /** Far longer than a frame or a garbage collection, and far shorter than the clock's patience. */
    private static final long STALL_MILLIS = 700;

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
        stall(q, "client", () -> q.client(() -> Thread.sleep(STALL_MILLIS)));
        stall(q, "server", () -> q.server(() -> Thread.sleep(STALL_MILLIS)));
        stall(q, "test", () -> Thread.sleep(STALL_MILLIS));
        q.note("no tick passed unseen while the client, the server or the test hung");
    }

    private static void stall(QaContext q, String thread, QaContext.Action hang) throws Exception {
        int stalls = q.runtime.clock.stalls();
        int serverTicks = serverTicks(q);
        long ticks = q.runtime.ticks();
        hang.run();
        // A task for the client runs at the end of its next tick.
        long during = q.runtime.ticks() - ticks;
        q.ticks(2);
        long passed = q.runtime.ticks() - ticks;
        QaContext.equal(passed, during + 2, "client ticks after the " + thread + " hung");
        QaContext.check(during <= 1, during + " client ticks passed while the " + thread + " hung");
        QaContext.equal(q.runtime.clock.stalls(), stalls, "times the clock went on while the " + thread + " hung");
        int server = serverTicks(q) - serverTicks;
        QaContext.check(Math.abs(server - passed) <= 2, server + " server ticks in " + passed + " client ticks when the "
                + thread + " hung");
    }

    private static int serverTicks(QaContext q) {
        MinecraftServer server = Objects.requireNonNull(q.mc.getSingleplayerServer(), "integrated server");
        return q.server(server::getTickCount);
    }
}
