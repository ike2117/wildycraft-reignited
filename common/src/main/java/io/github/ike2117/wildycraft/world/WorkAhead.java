package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/**
 * Has squares of land worked out before anybody needs them, on threads for work in the background. Features are laid by one thread for a whole
 * dimension, so all chunks would wait if that had to do it. Only one square is worked on at a time, and the other threads stay free for chunks.
 * Nobody has to wait for this: whatever is not done yet when it is needed is worked out then, with the same result. So it may also stop at any time.
 */
final class WorkAhead {
    /** So many of the last squares are remembered, so that none is asked for again and again. */
    private static final int REMEMBERED = 1024;
    /** With more than this ahead, chunks are faster than this work is. */
    private static final int MOST_WAITING = 64;

    /** Works a square out and leaves the result where others find it. */
    interface Work {
        void run(int squareX, int squareZ);
    }

    private final Executor threads;
    private final Work work;
    /** All below only with a lock on this. */
    private final LongLinkedOpenHashSet asked = new LongLinkedOpenHashSet();
    private final LongArrayFIFOQueue waiting = new LongArrayFIFOQueue();
    private boolean isWorking;
    private boolean isClosed;

    WorkAhead(Executor threads, Work work) {
        this.threads = threads;
        this.work = work;
    }

    /** Returns at once. */
    synchronized void ask(int squareX, int squareZ) {
        long key = (long) squareX << Integer.SIZE | squareZ & 0xFFFFFFFFL;
        if (isClosed || waiting.size() >= MOST_WAITING || !asked.add(key)) {
            return;
        }
        if (asked.size() > REMEMBERED) {
            asked.removeFirstLong();
        }
        waiting.enqueue(key);
        if (!isWorking) {
            goOn();
        }
    }

    /** Forgets all that is still waiting, for a world that nobody is in any more, and takes nothing new. Only the square that is being worked on is finished. */
    synchronized void close() {
        isClosed = true;
        waiting.clear();
        asked.clear();
    }

    private void next() {
        long key;
        synchronized (this) {
            if (waiting.isEmpty()) {
                // The world was closed since this was handed over.
                isWorking = false;
                return;
            }
            key = waiting.dequeueLong();
        }
        try {
            work.run((int) (key >> Integer.SIZE), (int) key);
        } finally {
            // Also after an error, which the game logs. Whoever needs that square meets the same one.
            goOn();
        }
    }

    private synchronized void goOn() {
        isWorking = !waiting.isEmpty();
        if (!isWorking) {
            return;
        }
        try {
            threads.execute(this::next);
        } catch (RejectedExecutionException e) {
            // The game is about to end. The chunks that are still being made work out what they need themselves.
            WildycraftMod.LOGGER.debug("No thread takes work ahead of time any more", e);
            isWorking = false;
            close();
        }
    }
}
