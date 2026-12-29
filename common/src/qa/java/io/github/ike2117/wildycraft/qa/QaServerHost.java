package io.github.ike2117.wildycraft.qa;

import java.util.Map;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Climate;

/**
 * The runtime behind a {@link QaServerContext}: either the client harness's integrated server or the headless dedicated
 * server harness. Must never reference client classes so dedicated-server runs stay DistCleaner-safe.
 */
interface QaServerHost {
    MinecraftServer server();

    QaSpec spec();

    Map<Climate.Sampler, GielinorMap> maps();

    <T> T await(Future<T> future, String what);

    <T> T awaitServer(Future<T> future, BooleanSupplier begun);

    long ticks();

    void waitTicks(int count);

    default void unseen(Runnable steps) {
        steps.run();
    }

    default void unseen(boolean unseen) {
    }

    default void rare(boolean rare) {
    }

    void checkDeadline(String what);

    /** Whether pictures are enabled for the currently running test. */
    boolean pictures();
}
