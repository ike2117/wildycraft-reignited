import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordedMethod;
import jdk.jfr.consumer.RecordedStackTrace;
import jdk.jfr.consumer.RecordingFile;

/** Sums up a recording of chunk generation: {@code java ProfileReport.java chunkgen.jfr report.tsv}. See README.md. */
public final class ProfileReport {
    private static final String MOD = "io.github.ike2117.wildycraft.";
    private static final String GAME = "net.minecraft.";
    private static final Map<String, String> STAGES = new HashMap<>();

    static {
        String noise = GAME + "world.level.levelgen.NoiseBasedChunkGenerator.";
        String chunk = GAME + "world.level.chunk.ChunkGenerator.";
        STAGES.put(chunk + "createStructures", "structures");
        STAGES.put(chunk + "createReferences", "structures");
        STAGES.put(chunk + "applyBiomeDecoration", "features");
        STAGES.put(noise + "doCreateBiomes", "biomes");
        STAGES.put(noise + "doFill", "noise");
        STAGES.put(noise + "buildSurface", "surface");
        STAGES.put(noise + "applyCarvers", "carvers");
        STAGES.put(noise + "spawnOriginalMobs", "mobs");
        STAGES.put(GAME + "server.level.ThreadedLevelLightEngine.runUpdate", "light");
        STAGES.put(GAME + "server.level.ChunkMap.save", "saving");
        STAGES.put(GAME + "world.level.chunk.storage.SerializableChunkData.write", "saving");
        STAGES.put(GAME + "world.level.chunk.storage.RegionFileStorage.write", "saving");
    }

    /** table, then row, then samples */
    private final Map<String, Map<String, Integer>> tables = new TreeMap<>();
    private int samples;

    public static void main(String[] args) throws IOException {
        ProfileReport report = new ProfileReport();
        try (RecordingFile file = new RecordingFile(Path.of(args[0]))) {
            while (file.hasMoreEvents()) {
                report.add(file.readEvent());
            }
        }
        StringBuilder text = new StringBuilder("samples\t\t" + report.samples + "\n");
        report.tables.forEach((table, rows) -> rows.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(60)
                .forEach(row -> text.append(table).append('\t').append(row.getKey()).append('\t').append(row.getValue()).append('\n')));
        Files.writeString(Path.of(args[1]), text);
    }

    private void count(String table, String row) {
        tables.computeIfAbsent(table, any -> new HashMap<>()).merge(row, 1, Integer::sum);
    }

    private void add(RecordedEvent event) {
        String type = event.getEventType().getName();
        RecordedStackTrace trace = event.getStackTrace();
        if (!type.equals("jdk.CPUTimeSample") && !type.equals("jdk.ExecutionSample") || trace == null || trace.getFrames().isEmpty()) {
            return;
        }
        samples++;
        List<RecordedFrame> frames = trace.getFrames();
        String stage = stage(frames);
        int own = nearestOfMod(frames);
        String kind = kind(frames.get(0), own, stage);
        count("stage", stage);
        count("kind", kind);
        count("stage and kind", stage + " / " + kind);
        count("own time", name(frames.get(0)));
        count("own time by line", place(frames.get(0)));
        if (own > 0) {
            count("called from the mod", place(frames.get(own)) + " -> " + name(frames.get(own - 1)));
        }
        Map<String, Boolean> seen = new HashMap<>();
        for (RecordedFrame frame : frames) {
            String name = name(frame);
            if ((name.startsWith(MOD) || name.startsWith(GAME)) && seen.put(name, true) == null) {
                count(name.startsWith(MOD) ? "within mod methods" : "within game methods", name);
            }
        }
    }

    /** What kind of code a sample is in, from what is easy to change to what is not ours. */
    private static String kind(RecordedFrame top, int own, String stage) {
        if (own == 0) {
            return "1 the mod's own code";
        }
        if (own > 0) {
            return "2 called by the mod's code";
        }
        return switch (stage) {
            case "biomes", "noise", "surface", "carvers", "features" -> "3 the game's code, working on the mod's data";
            default -> "4 the game's engine";
        };
    }

    private static int nearestOfMod(List<RecordedFrame> frames) {
        for (int i = 0; i < frames.size(); i++) {
            String name = name(frames.get(i));
            // The test harness is under the same package, at the bottom of the main thread's stacks.
            if (name.startsWith(MOD) && !name.startsWith(MOD + "qa.")) {
                return i;
            }
        }
        return -1;
    }

    private static String stage(List<RecordedFrame> frames) {
        for (RecordedFrame frame : frames) {
            String stage = STAGES.get(name(frame));
            if (stage != null) {
                return stage;
            }
        }
        return "other";
    }

    private static String name(RecordedFrame frame) {
        RecordedMethod method = frame.getMethod();
        // Each start gives hidden classes another number.
        return (method.getType().getName() + "." + method.getName()).replaceAll("/0x[0-9a-f]+", "").replaceAll("\\$\\$Lambda.*", "\\$\\$Lambda");
    }

    private static String place(RecordedFrame frame) {
        return name(frame) + ":" + frame.getLineNumber();
    }
}
