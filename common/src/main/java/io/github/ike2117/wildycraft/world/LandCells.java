package io.github.ike2117.wildycraft.world;

import org.jetbrains.annotations.Nullable;

/**
 * Things that lie scattered over a world without an end: at most one in each cell of a grid. What is in a cell follows from the seed
 * and the noise alone, so it can be worked out anew at any time, and this only remembers the last few cells. For one thread.
 */
final class LandCells<T> {
    /** A power of 2. Far more than the 9 cells around a position. */
    private static final int SIDE = 8;
    private static final int MASK = SIDE - 1;
    private static final int SLOTS = SIDE * SIDE;

    /** Works out what a cell has in it. */
    interface Maker<T> {
        @Nullable T make(int cellX, int cellZ);
    }

    private final Maker<T> maker;
    private final int[] xs = new int[SLOTS];
    private final int[] zs = new int[SLOTS];
    private final boolean[] known = new boolean[SLOTS];
    private final Object[] things = new Object[SLOTS];

    LandCells(Maker<T> maker) {
        this.maker = maker;
    }

    /** What is in a cell, or null. */
    @SuppressWarnings("unchecked")
    @Nullable T at(int cellX, int cellZ) {
        int slot = cellX & MASK | (cellZ & MASK) * SIDE;
        if (!known[slot] || xs[slot] != cellX || zs[slot] != cellZ) {
            T made = maker.make(cellX, cellZ);
            things[slot] = made;
            xs[slot] = cellX;
            zs[slot] = cellZ;
            known[slot] = true;
            return made;
        }
        return (T) things[slot];
    }

    /** A number for a cell that has nothing to do with those of the cells around it. */
    static long hash(long seed, int cellX, int cellZ) {
        long hash = seed ^ cellX * 0x9E3779B97F4A7C15L ^ cellZ * 0xC2B2AE3D27D4EB4FL;
        hash = (hash ^ hash >>> 30) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
        return hash ^ hash >>> 31;
    }
}
