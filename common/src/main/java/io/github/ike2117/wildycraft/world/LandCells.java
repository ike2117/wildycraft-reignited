package io.github.ike2117.wildycraft.world;

import org.jetbrains.annotations.Nullable;

/**
 * Things that lie scattered over a world without an end: at most one in each cell of a grid. What is in a cell follows from the seed
 * and the noise alone, so it can be worked out anew at any time, and this only remembers the last few cells. For one thread.
 */
final class LandCells<T> {
    /** Far more than the 9 cells around a position. */
    private static final int SIDE = 8;

    /** Works out what a cell has in it. */
    interface Maker<T> {
        @Nullable T make(int cellX, int cellZ);
    }

    private final Maker<T> maker;
    private final int side;
    private final int[] xs;
    private final int[] zs;
    private final boolean[] known;
    private final Object[] things;

    LandCells(Maker<T> maker) {
        this(SIDE, maker);
    }

    /** @param side the width of the square of cells that is remembered, a power of 2 */
    LandCells(int side, Maker<T> maker) {
        if (Integer.bitCount(side) != 1) {
            throw new IllegalArgumentException(side + " is no power of 2");
        }
        this.side = side;
        this.maker = maker;
        this.xs = new int[side * side];
        this.zs = new int[side * side];
        this.known = new boolean[side * side];
        this.things = new Object[side * side];
    }

    /** What is in a cell, or null. */
    @SuppressWarnings("unchecked")
    @Nullable T at(int cellX, int cellZ) {
        int slot = cellX & side - 1 | (cellZ & side - 1) * side;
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
