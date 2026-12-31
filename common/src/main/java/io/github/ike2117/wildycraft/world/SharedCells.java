package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import org.jetbrains.annotations.Nullable;

/**
 * What lies in the cells of a grid, like {@link LandCells}, but for all threads of a world together: for things that take long to work out. One thread
 * does so for a cell, and only those that need the same cell meanwhile wait for it. What is known never changes. Those cells that
 * nobody has asked for lately are forgotten.
 *
 * <p>A maker may ask for other cells as long as that never leads back to its own, or two threads would wait for each other.
 */
final class SharedCells<T> {
    private final LandCells.Maker<T> maker;
    private final int most;
    /** The one asked for last is at the end. Only to be used in {@link #cell}. */
    private final Long2ObjectLinkedOpenHashMap<Cell<T>> cells = new Long2ObjectLinkedOpenHashMap<>();

    private static final class Cell<T> {
        private volatile boolean isKnown;
        private @Nullable T thing;

        @Nullable T get(LandCells.Maker<T> maker, int x, int z) {
            if (!isKnown) {
                synchronized (this) {
                    if (!isKnown) {
                        thing = maker.make(x, z);
                        isKnown = true;
                    }
                }
            }
            return thing;
        }
    }

    /** @param most how many cells are remembered */
    SharedCells(int most, LandCells.Maker<T> maker) {
        this.most = most;
        this.maker = maker;
    }

    /** What is in a cell, or null. */
    @Nullable T at(int x, int z) {
        // The lock on all of them is not held while one is worked out.
        return cell(x, z).get(maker, x, z);
    }

    private synchronized Cell<T> cell(int x, int z) {
        long key = (long) x << Integer.SIZE | z & 0xFFFFFFFFL;
        Cell<T> cell = cells.getAndMoveToLast(key);
        if (cell == null) {
            cell = new Cell<>();
            cells.putAndMoveToLast(key, cell);
            if (cells.size() > most) {
                cells.removeFirst();
            }
        }
        return cell;
    }
}
