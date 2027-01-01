package io.github.ike2117.wildycraft.qa;

import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/**
 * A part of Gielinor that the server keeps loaded while nobody is there, for checks that need no picture. Until it is closed, hardly any
 * frame is drawn.
 */
final class GielinorChunks implements AutoCloseable {
    /** Chunks take real time to generate, and in lockstep many ticks pass meanwhile, a thousand a second on a server. The test's deadline is the real limit. */
    private static final int PATIENCE = 120_000;
    /** How far a ticket reaches around its chunk: that chunk alone is finished, or it also ticks and the ones beside it are finished, or its mobs move, too. */
    private static final int FINISHED = 0;
    private static final int TICKING = 1;
    private static final int LIVING = 2;

    private final QaServerContext q;
    private final int west;
    private final int north;
    private final int east;
    private final int south;
    private final int reach;

    private GielinorChunks(QaServerContext q, GielinorMap.Spot middle, int blocks, int reach) {
        this.q = q;
        this.west = middle.x() - blocks >> 4;
        this.north = middle.z() - blocks >> 4;
        this.east = middle.x() + blocks >> 4;
        this.south = middle.z() + blocks >> 4;
        this.reach = reach;
    }

    /** All chunks within so many blocks of a place, finished but standing still. */
    static GielinorChunks finished(QaServerContext q, GielinorMap.Spot middle, int blocks) {
        return new GielinorChunks(q, middle, blocks, FINISHED).load();
    }

    /** All chunks within so many blocks of a place, in which blocks and fluids tick, and those beside them. */
    static GielinorChunks ticking(QaServerContext q, GielinorMap.Spot middle, int blocks) {
        return new GielinorChunks(q, middle, blocks, TICKING).load();
    }

    /** The same, but mobs move as well. The game stops that some time after the last player has gone, unless {@link ServerLevel#resetEmptyTime} is called. */
    static GielinorChunks living(QaServerContext q, GielinorMap.Spot middle, int blocks) {
        return new GielinorChunks(q, middle, blocks, LIVING).load();
    }

    private GielinorChunks load() {
        q.server(() -> tickets(true));
        watched(false);
        try {
            q.waitServer("the chunks from " + west + ", " + north + " to " + east + ", " + south, PATIENCE, this::isLoaded);
        } catch (RuntimeException e) {
            close();
            throw e;
        }
        return this;
    }

    private void watched(boolean watched) {
        q.host.unseen(!watched);
        q.rare(!watched);
    }

    /** Whether all chunks that the tickets reach are there. */
    private boolean isLoaded() {
        ServerLevel level = GielinorMap.level(q);
        for (int x = west - reach; x <= east + reach; x++) {
            for (int z = north - reach; z <= south + reach; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private void tickets(boolean hold) {
        ServerChunkCache source = GielinorMap.level(q).getChunkSource();
        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                ticket(source, new ChunkPos(x, z), hold);
            }
        }
    }

    private void ticket(ServerChunkCache source, ChunkPos at, boolean hold) {
        //? if >=26.1 {
        if (hold) {
            source.addTicketWithRadius(TicketType.FORCED, at, reach);
        } else {
            source.removeTicketWithRadius(TicketType.FORCED, at, reach);
        }
        //?} else {
        /*if (hold) {
            source.addRegionTicket(TicketType.FORCED, at, reach, at);
        } else {
            source.removeRegionTicket(TicketType.FORCED, at, reach, at);
        }
        *///?}
    }

    @Override
    public void close() {
        watched(true);
        q.server(() -> tickets(false));
    }
}
