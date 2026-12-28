package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.util.Locale;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/** A stay in Gielinor with a longer view than other tests have. Closing it puts everything back. */
final class GielinorVisit implements AutoCloseable {
    static final int USUAL_VIEW = 2;
    /** Chunks take real time to generate, and in lockstep many ticks pass meanwhile. The test's deadline is the real limit. */
    private static final int PATIENCE = 6_000;
    private static final int SETTLED = 4;

    private final QaContext q;
    private final int view;

    GielinorVisit(QaContext q, int view) {
        this.q = q;
        this.view = view;
        see(view);
    }

    private void see(int chunks) {
        see(q, chunks);
    }

    /** How many chunks around the player are drawn. */
    static void see(QaContext q, int chunks) {
        q.client(() -> {
            q.mc.options.renderDistance().set(chunks);
            // What closing the options screen does. The server sends no more than it is asked for.
            q.mc.options.broadcastOptions();
        });
    }

    /**
     * Goes to a place and waits until all that can be seen from it is drawn. Of the frames until then only some are drawn,
     * enough of them between two checks for the game to find what there is to draw.
     */
    void go(double x, double y, double z, float yaw, float pitch) {
        q.unseen(() -> move(x, y, z, yaw, pitch));
    }

    private void move(double x, double y, double z, float yaw, float pitch) {
        QaTimes.Trip trip = new QaTimes.Trip(q.runtime);
        q.cmd(String.format(Locale.ROOT, "execute in %s run tp @s %.2f %.2f %.2f %.1f %.1f", "wildycraft:gielinor", x, y, z, yaw, pitch));
        q.waitClient("Gielinor on the client", 400, () -> q.mc.screen == null && q.mc.level != null && q.mc.player != null
                && q.mc.level.dimension() == GielinorWorld.GIELINOR && q.mc.player.position().distanceToSqr(x, y, z) < 4);
        q.client(() -> {
            q.mc.player.setDeltaMovement(0, 0, 0);
            q.mc.player.setXRot(pitch);
            q.mc.player.setYRot(yaw);
        });
        trip.was(QaTimes.Phase.TELEPORT);
        int chunkX = (int) Math.floor(x) >> 4;
        int chunkZ = (int) Math.floor(z) >> 4;
        q.waitClient("the land around " + (int) x + ", " + (int) z, PATIENCE, () -> loaded(chunkX, chunkZ));
        trip.was(QaTimes.Phase.CHUNKS);
        waitForLand(trip);
        trip.print((int) x + ", " + (int) z + " view " + view);
    }

    /** Waits until all that can be seen from here is drawn, after the game has begun to build it again. */
    void settle() {
        q.unseen(() -> waitForLand(new QaTimes.Trip(q.runtime)));
    }

    private void waitForLand(QaTimes.Trip trip) {
        // Between two checks the game may find more to draw, as each part shows the way to the next.
        // After a search, all of the checks start again, until the test's deadline.
        for (int settled = 0; settled < SETTLED; settled++) {
            q.ticks(10);
            trip.was(QaTimes.Phase.PASSING);
            q.waitClient("the land to be drawn", PATIENCE, () -> QaCompat.allSectionsRendered(q.mc));
            trip.was(QaTimes.Phase.SECTIONS);
            if (!q.client(() -> QaCompat.allSectionsFound(q.mc))) {
                q.waitClient("the land in view to be found", PATIENCE, () -> QaCompat.allSectionsFound(q.mc));
                settled = -1;
                trip.restarts();
            }
            trip.was(QaTimes.Phase.SEARCH);
        }
    }

    private boolean loaded(int chunkX, int chunkZ) {
        for (int dx = -view; dx <= view; dx++) {
            for (int dz = -view; dz <= view; dz++) {
                // The server sends a circle.
                boolean near = dx * dx + dz * dz < view * view - view;
                if (near && !q.mc.level.getChunkSource().hasChunk(chunkX + dx, chunkZ + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void close() {
        see(USUAL_VIEW);
        q.resetView();
        leave(q);
        q.gameMode(GameType.CREATIVE);
    }

    /** Back to the arena, from whatever dimension the player is in. */
    static void leave(QaContext q) {
        if (q.server(() -> q.player().level().dimension() == Level.OVERWORLD)) {
            return;
        }
        q.cmd("execute in minecraft:overworld run tp @s 0.5 -60 0.5 0 0");
        q.unseen(() -> q.waitClient("the Overworld on the client", 400, () -> q.mc.screen == null && q.mc.level != null
                && q.mc.level.dimension() == Level.OVERWORLD && q.mc.player != null
                && q.mc.level.getChunkSource().hasChunk(0, 0)));
    }
}
