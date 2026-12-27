package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import jdk.jfr.Recording;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

/**
 * The dedicated server of qa/chunkgen.py. It carries out the steps in {@code chunkgen-plan.json}, one per tick and each on
 * ground that nobody has generated before, writes one line for each to {@code chunkgen-results.jsonl} and stops.
 */
public final class ChunkGenServer {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Between two steps the chunks of the last one are unloaded. Those that the server keeps loaded itself stay. */
    private static final int MAX_UNLOAD_TICKS = 1200;
    private static final int UNLOAD_TICKS = 5;
    private static ChunkGenServer instance;

    private final MinecraftServer server;
    private final Deque<JsonObject> steps = new ArrayDeque<>();
    private final Writer results;
    private Recording recording;
    private JsonObject unloading;
    private ServerLevel unloadingFrom;
    private int loadedBefore;
    private int ticks;

    private ChunkGenServer(MinecraftServer server) throws IOException {
        this.server = server;
        JsonArray plan = JsonParser.parseString(Files.readString(Path.of("chunkgen-plan.json"))).getAsJsonArray();
        for (JsonElement step : plan) {
            steps.add(step.getAsJsonObject());
        }
        this.results = Files.newBufferedWriter(Path.of("chunkgen-results.jsonl"), StandardCharsets.UTF_8);
    }

    public static void tick(Object server) throws Exception {
        if (instance == null) {
            instance = new ChunkGenServer((MinecraftServer) server);
        }
        instance.next();
    }

    /** The bridge looks up these three for every runtime. A server has no use for them. */
    public static void beforeTick(Object game) {
    }

    public static void afterServerTick(Object server) {
    }

    public static void frame(Object server) {
        throw new IllegalStateException("A server has no frames");
    }

    private void next() throws Exception {
        if (unloading != null) {
            if (!unloaded()) {
                return;
            }
            write(unloading);
            unloading = null;
        }
        JsonObject step = steps.poll();
        if (step == null) {
            results.close();
            server.halt(false);
            return;
        }
        String op = step.get("op").getAsString();
        switch (op) {
            case "spots" -> write(ChunkSpots.find(sampler(), step));
            case "profile" -> profile(step);
            case "generate" -> generate(step);
            default -> throw new IllegalArgumentException("unknown step " + op);
        }
    }

    private void generate(JsonObject step) throws Exception {
        boolean overworld = step.get("dimension").getAsString().equals("overworld");
        ServerLevel level = Objects.requireNonNull(server.getLevel(overworld ? Level.OVERWORLD : GielinorWorld.GIELINOR));
        loadedBefore = level.getChunkSource().chunkMap.size();
        ChunkArea area = new ChunkArea(level, step);
        unloading = area.generate();
        unloadingFrom = level;
        ticks = 0;
        LOGGER.info("[chunkgen] {} in {} ms, {} steps left", step.get("label"), unloading.get("wallMs"), steps.size());
    }

    /** Whether the server has saved and forgotten the chunks of the last step. Adds to the result how long that took. */
    private boolean unloaded() {
        ticks++;
        int loaded = unloadingFrom.getChunkSource().chunkMap.size();
        if (ticks < UNLOAD_TICKS || loaded > loadedBefore && ticks < MAX_UNLOAD_TICKS) {
            return false;
        }
        unloading.addProperty("unloadTicks", ticks);
        unloading.addProperty("leftLoaded", loaded - loadedBefore);
        unloading.add("unloadStages", ChunkArea.timings(server.registryAccess()));
        return true;
    }

    private net.minecraft.world.level.biome.Climate.Sampler sampler() {
        ServerLevel level = Objects.requireNonNull(server.getLevel(GielinorWorld.GIELINOR));
        return level.getChunkSource().randomState().sampler();
    }

    /** Java's own recorder. From Java 25 on it samples each thread by the CPU time it used, before that by the clock. */
    private void profile(JsonObject step) throws IOException {
        if (recording != null) {
            recording.stop();
            recording.dump(Path.of("chunkgen.jfr"));
            recording.close();
            recording = null;
            return;
        }
        recording = new Recording();
        recording.setToDisk(true);
        String period = step.get("period").getAsString();
        if (Runtime.version().feature() >= 25) {
            recording.enable("jdk.CPUTimeSample").with("throttle", period).withStackTrace();
        } else {
            recording.enable("jdk.ExecutionSample").with("period", period).withStackTrace();
        }
        recording.start();
    }

    private void write(JsonObject result) throws IOException {
        results.write(result + "\n");
        results.flush();
    }
}
