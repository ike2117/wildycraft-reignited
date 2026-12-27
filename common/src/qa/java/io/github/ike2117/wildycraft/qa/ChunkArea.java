package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.sun.management.OperatingSystemMXBean;
import com.sun.management.ThreadMXBean;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
//? if >=1.21 {
import net.minecraft.server.level.ChunkResult;
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import com.mojang.datafixers.util.Either;
import net.minecraft.world.level.chunk.ChunkStatus;
*///?}

/** A square of chunks that is generated and measured, or generated in a fixed order and hashed. */
final class ChunkArea {
    private static final double NANOS = 1e6;
    /** Hashed chunks have all their neighbours' features. So this many more chunks around them get theirs. */
    private static final int EDGE = 1;

    private final ServerLevel level;
    private final JsonObject step;
    private final int x;
    private final int z;
    private final int size;

    /** Position and size of the square are in chunks. */
    private record At(int x, int z) {
    }

    ChunkArea(ServerLevel level, JsonObject step) {
        this.level = level;
        this.step = step;
        this.x = step.get("x").getAsInt();
        this.z = step.get("z").getAsInt();
        this.size = step.get("size").getAsInt();
    }

    JsonObject generate() throws Exception {
        String order = step.get("order").getAsString();
        timings(level.registryAccess());
        Meter meter = new Meter();
        List<CompletableFuture<?>> asked = List.of();
        if (order.equals("together")) {
            asked = together(grid(0));
        } else {
            oneByOne(order);
        }
        JsonObject result = meter.read(step);
        result.add("stages", timings(level.registryAccess()));
        result.addProperty("finished", finished(asked));
        if (step.has("hash")) {
            result.add("chunks", hash(Path.of(step.get("hash").getAsString())));
        }
        return result;
    }

    private List<At> grid(int edge) {
        List<At> chunks = new ArrayList<>();
        for (int cz = z - edge; cz < z + size + edge; cz++) {
            for (int cx = x - edge; cx < x + size + edge; cx++) {
                chunks.add(new At(cx, cz));
            }
        }
        return chunks;
    }

    private List<At> ordered(int edge, String order) {
        List<At> chunks = grid(edge);
        switch (order) {
            case "rows" -> { }
            case "reversed" -> Collections.reverse(chunks);
            case "shuffled" -> Collections.shuffle(chunks, new Random(2117));
            default -> throw new IllegalArgumentException("unknown order " + order);
        }
        return chunks;
    }

    /** As for a player who comes near: all are asked for at once, and the game's threads work on them. */
    private List<CompletableFuture<?>> together(List<At> chunks) throws ReflectiveOperationException {
        ServerChunkCache source = level.getChunkSource();
        Method request = ServerChunkCache.class.getDeclaredMethod("getChunkFutureMainThread", int.class, int.class,
                ChunkStatus.class, boolean.class);
        request.setAccessible(true);
        List<CompletableFuture<?>> asked = new ArrayList<>();
        for (At at : chunks) {
            asked.add((CompletableFuture<?>) request.invoke(source, at.x, at.z, ChunkStatus.FULL, true));
        }
        CompletableFuture<Void> all = CompletableFuture.allOf(asked.toArray(new CompletableFuture<?>[0]));
        ((BlockableEventLoop<?>) QaReflect.get(source, "mainThreadProcessor")).managedBlock(all::isDone);
        all.join();
        return asked;
    }

    /**
     * How many chunks of the area are finished, which has to be all of them. The game does not throw when it gives up on a chunk
     * that was asked for: its future is done too, and only what is in it tells.
     */
    private int finished(List<CompletableFuture<?>> asked) {
        List<At> chunks = grid(0);
        for (int i = 0; i < asked.size(); i++) {
            check(chunks.get(i), given(asked.get(i).join()));
        }
        for (At at : chunks) {
            check(at, level.getChunkSource().getChunkNow(at.x, at.z));
        }
        return chunks.size();
    }

    /** The chunk in the result of a request, or else what the game says about its failure. */
    private static Object given(Object result) {
        //? if >=1.21 {
        ChunkResult<?> chunk = (ChunkResult<?>) result;
        return chunk.isSuccess() ? chunk.orElse(null) : chunk.getError();
        //?} else {
        /*return ((Either<?, ?>) result).map(chunk -> chunk, failure -> failure);
        *///?}
    }

    private static void check(At at, Object found) {
        if (!(found instanceof LevelChunk chunk) || !chunk.getPos().equals(new ChunkPos(at.x, at.z)) || status(chunk) != ChunkStatus.FULL) {
            throw new IllegalStateException("asked for the finished chunk " + at + " and got " + found);
        }
    }

    private static ChunkStatus status(ChunkAccess chunk) {
        //? if >=1.21 {
        return chunk.getPersistedStatus();
        //?} else {
        /*return chunk.getStatus();
        *///?}
    }

    /**
     * No feature begins before that of the chunk before it has ended, so the result cannot depend on how fast any thread is. A
     * chunk that waits for its features has neighbours without any.
     */
    private void oneByOne(String order) {
        for (At at : ordered(EDGE, order)) {
            level.getChunk(at.x, at.z, ChunkStatus.FEATURES);
        }
        for (At at : ordered(0, order)) {
            level.getChunk(at.x, at.z, ChunkStatus.FULL);
        }
    }

    private JsonObject hash(Path dump) throws IOException {
        JsonObject hashes = new JsonObject();
        try (ChunkPrint print = new ChunkPrint(level, dump)) {
            for (At at : grid(0)) {
                LevelChunk chunk = level.getChunk(at.x, at.z);
                hashes.addProperty(at.x + "," + at.z, String.join(" ", print.of(chunk)));
            }
        }
        return hashes;
    }

    /** Calls and milliseconds of each stage and each feature since the last call. */
    @SuppressWarnings("unchecked")
    static JsonObject timings(RegistryAccess registries) {
        Map<Object, long[]> taken;
        try {
            Class<?> bridge = Class.forName("io.github.ike2117.wildycraft.qa.bootstrap.QaBridge", true, null);
            taken = (Map<Object, long[]>) bridge.getMethod("takeTimings").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        Map<String, double[]> sorted = new TreeMap<>();
        taken.forEach((key, total) -> {
            double[] sum = sorted.computeIfAbsent(name(key, registries), any -> new double[2]);
            sum[0] += total[0];
            sum[1] += total[1] / NANOS;
        });
        JsonObject timings = new JsonObject();
        sorted.forEach((name, sum) -> {
            JsonArray pair = new JsonArray();
            pair.add(new JsonPrimitive((long) sum[0]));
            pair.add(new JsonPrimitive(Math.round(sum[1] * 1000) / 1000.0));
            timings.add(name, pair);
        });
        return timings;
    }

    private static String name(Object key, RegistryAccess registries) {
        if (!(key instanceof PlacedFeature feature)) {
            return key.toString();
        }
        //? if >=26.1 {
        return "feature " + registries.lookupOrThrow(Registries.PLACED_FEATURE).getKey(feature);
        //?} else {
        /*return "feature " + registries.registryOrThrow(Registries.PLACED_FEATURE).getKey(feature);
        *///?}
    }

    /** What the machine did between two moments. */
    private static final class Meter {
        private static final OperatingSystemMXBean SYSTEM = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

        private final long clock = System.nanoTime();
        private final long cpu = SYSTEM.getProcessCpuTime();
        private final long collected = collected();
        private final long compiled = ManagementFactory.getCompilationMXBean().getTotalCompilationTime();
        private final long allocated = allocated();

        JsonObject read(JsonObject step) {
            JsonObject result = step.deepCopy();
            result.addProperty("wallMs", Math.round((System.nanoTime() - clock) / NANOS));
            result.addProperty("cpuMs", Math.round((SYSTEM.getProcessCpuTime() - cpu) / NANOS));
            result.addProperty("gcMs", collected() - collected);
            result.addProperty("jitMs", ManagementFactory.getCompilationMXBean().getTotalCompilationTime() - compiled);
            result.addProperty("allocatedMb", (allocated() - allocated) >> 20);
            return result;
        }

        private static long collected() {
            return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(GarbageCollectorMXBean::getCollectionTime).sum();
        }

        private static long allocated() {
            long sum = 0;
            for (long bytes : THREADS.getThreadAllocatedBytes(THREADS.getAllThreadIds())) {
                sum += Math.max(0, bytes);
            }
            return sum;
        }
    }
}
