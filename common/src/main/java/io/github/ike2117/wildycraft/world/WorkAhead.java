package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
//? if >=26.1 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}

/**
 * Has squares of land worked out before anybody needs them, on the game's threads for work in the background. Features are laid by one thread for a whole
 * dimension, so all chunks would wait if that had to do it. Only one square is worked on at a time, and the other threads stay free for chunks.
 * Nobody has to wait for this: whatever is not done yet when it is needed is worked out then, with the same result.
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

    private final Work work;
    /** All below only with a lock on this. */
    private final LongLinkedOpenHashSet asked = new LongLinkedOpenHashSet();
    private final LongArrayFIFOQueue waiting = new LongArrayFIFOQueue();
    private boolean isWorking;

    WorkAhead(Work work) {
        this.work = work;
    }

    /** Returns at once. */
    synchronized void ask(int squareX, int squareZ) {
        long key = (long) squareX << Integer.SIZE | squareZ & 0xFFFFFFFFL;
        if (waiting.size() >= MOST_WAITING || !asked.add(key)) {
            return;
        }
        if (asked.size() > REMEMBERED) {
            asked.removeFirstLong();
        }
        waiting.enqueue(key);
        if (!isWorking) {
            isWorking = true;
            Util.backgroundExecutor().execute(this::next);
        }
    }

    private synchronized long take() {
        return waiting.dequeueLong();
    }

    private void next() {
        long key = take();
        try {
            work.run((int) (key >> Integer.SIZE), (int) key);
        } finally {
            // Also after an error, which the game logs. Whoever needs that square meets the same one.
            goOn();
        }
    }

    private synchronized void goOn() {
        isWorking = !waiting.isEmpty();
        if (isWorking) {
            Util.backgroundExecutor().execute(this::next);
        }
    }
}
