package io.github.ike2117.wildycraft.qa;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Where the wall clock's time goes: into frames that are drawn, frames that only run their ticks, waiting for the server or the test
 * between two frames, screenshots, and the parts of a {@link GielinorVisit}. What a drawn frame takes longer than one that is not drawn is the
 * most that a graphics card could save. Only for client.log: no check depends on it.
 */
final class QaTimes {
    private static final double SECOND = 1e9;

    /** The parts of a visit to Gielinor. */
    enum Phase {
        /** Until the client is there. */
        TELEPORT("there"),
        /** Until it has the chunks in view. */
        CHUNKS("chunks"),
        /** Ticks that are let pass before each check of whether all is drawn. */
        PASSING("settling"),
        /** Until every part of the world that was found is ready to be drawn. */
        SECTIONS("built"),
        /** Until the game's search for more of them is over. */
        SEARCH("found");

        private final String label;

        Phase(String label) {
            this.label = label;
        }
    }

    /** All that was counted up to a moment. */
    record Count(int drawn, long drawnNanos, int skipped, long skippedNanos, long betweenNanos, int pictures, long gameNanos, long fileNanos) {
        Count since(Count start) {
            return new Count(drawn - start.drawn, drawnNanos - start.drawnNanos, skipped - start.skipped, skippedNanos - start.skippedNanos,
                    betweenNanos - start.betweenNanos, pictures - start.pictures, gameNanos - start.gameNanos, fileNanos - start.fileNanos);
        }

        private String frames() {
            return String.format(Locale.ROOT, "%d frames drawn in %.1f s, %d not drawn in %.1f s, %.1f s between frames",
                    drawn, drawnNanos / SECOND, skipped, skippedNanos / SECOND, betweenNanos / SECOND);
        }

        @Override
        public String toString() {
            return frames() + (pictures == 0 ? "" : String.format(Locale.ROOT, ", %d pictures: %.1f s until taken, %.1f s until written",
                    pictures, gameNanos / SECOND, fileNanos / SECOND));
        }
    }

    private int drawn;
    private long drawnNanos;
    private int skipped;
    private long skippedNanos;
    private long betweenNanos;
    private int pictures;
    private long gameNanos;
    private long fileNanos;
    private long frameBegan;
    private boolean frameSkipped;

    /** The last frame is over. On the client thread. */
    synchronized void frameEnds() {
        long now = System.nanoTime();
        if (frameBegan != 0 && frameSkipped) {
            skipped++;
            skippedNanos += now - frameBegan;
        } else if (frameBegan != 0) {
            drawn++;
            drawnNanos += now - frameBegan;
        }
        frameBegan = now;
    }

    /** The next one begins after all that it had to wait for. */
    synchronized void frameBegins(boolean skip) {
        long now = System.nanoTime();
        betweenNanos += now - frameBegan;
        frameBegan = now;
        frameSkipped = skip;
    }

    synchronized void picture(long untilTaken, long untilWritten) {
        pictures++;
        gameNanos += untilTaken;
        fileNanos += untilWritten;
    }

    synchronized Count count() {
        return new Count(drawn, drawnNanos, skipped, skippedNanos, betweenNanos, pictures, gameNanos, fileNanos);
    }

    /** One trip to a place, measured on the test thread. */
    static final class Trip {
        private final QaClientRuntime runtime;
        private final Map<Phase, long[]> phases = new EnumMap<>(Phase.class);
        private final Count start;
        private long nanos;
        private long ticks;
        private int restarts;

        Trip(QaClientRuntime runtime) {
            this.runtime = runtime;
            start = runtime.times.count();
            nanos = System.nanoTime();
            ticks = runtime.ticks();
        }

        /** Everything since the last call was this. */
        void was(Phase phase) {
            long now = System.nanoTime();
            long tick = runtime.ticks();
            long[] sum = phases.computeIfAbsent(phase, any -> new long[2]);
            sum[0] += now - nanos;
            sum[1] += tick - ticks;
            nanos = now;
            ticks = tick;
        }

        /** More was found, so all checks begin again. */
        void restarts() {
            restarts++;
        }

        void print(String place) {
            StringBuilder line = new StringBuilder("[wildycraft-qa] visit ").append(place).append(':');
            phases.forEach((phase, sum) -> line.append(String.format(Locale.ROOT, " %s %.2f s/%dt,", phase.label, sum[0] / SECOND, sum[1])));
            System.out.println(line.append(' ').append(restarts).append(" restarts, ").append(runtime.times.count().since(start).frames()));
        }
    }
}
