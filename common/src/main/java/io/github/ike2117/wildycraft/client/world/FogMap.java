package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
//? if <26.1
/*import net.minecraft.core.BlockPos;*/
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
//? if <26.1
/*import net.minecraft.world.level.chunk.ChunkAccess;*/
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Where around the camera the lands with fog of their own are, and how high the ground is there: a map of cells that the graphics card
 * reads as two pictures. A cell has the same place in the pictures wherever the camera is, so that nothing moves when the camera does.
 * Each tick reads a fixed number of cells, and what they show changes over a second at most. A cell that is out of reach shows nothing.
 * After it is made, this allocates nothing.
 */
public final class FogMap {
    /** The lands with fog of their own. */
    public static final List<GielinorBiome> LANDS = GielinorFog.LANDS.stream().map(GielinorFog.Mist::land).toList();
    /** Cells along each side, and blocks along the side of a cell. The shader has the same numbers. */
    public static final int SIDE = 128;
    public static final int CELL = 8;
    /** How far the map reaches, in blocks. The rest of its side keeps cells apart that share a place in the pictures. */
    public static final int FARTHEST = 480;
    /** Blocks for each step of a pixel with a height. */
    public static final float STEP = 1.5F;
    static final int CELLS = SIDE * SIDE;
    /** The bytes of a cell in each picture. The last one of the second picture is the height. */
    static final int BYTES = 4;
    private static final int GROUND = LANDS.size();

    private static final int WATER = GielinorBiome.GIELINOR_BEACH.ordinal();
    private static final int NOWHERE = -1;
    private static final int READ = 512;
    private static final int FADE = 16;
    /** A camera that moves on by more cells than this at once has jumped. */
    private static final int JUMP = 12;
    /** How many cells to each side a cell's fog reaches out. */
    private static final int BLUR = 2;
    private static final int BLURRED = 2 * BLUR + 1;
    /** How many cells to each side of the camera {@link Underground} asks about, and how many of them that takes to be read. */
    private static final int CLOSE = 3;
    private static final int CLOSE_AIMED = 2 * CLOSE + 1;
    private static final int CLOSE_READ = CLOSE_AIMED + 2 * BLUR;

    /** The places in a cell, from its middle. */
    private static final int[] PLACES_X = {0, -3, 2, 3};
    private static final int[] PLACES_Z = {0, 2, -3, 3};
    //? if >=26.1 {
    private static final Heightmap.Types HEIGHTS = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
    //?} else {
    /*/^* The server does not send the heights without leaves yet. ^/
    private static final Heightmap.Types HEIGHTS = Heightmap.Types.MOTION_BLOCKING;
    /^* From the top of a tree to the ground. ^/
    private static final int TALLEST = 64;

    private final BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();
    *///?}

    private final GielinorAir air = new GielinorAir();
    private final int[] cellX = new int[CELLS];
    private final int[] cellZ = new int[CELLS];
    private final int[] biome = new int[CELLS];
    private final float[] height = new float[CELLS];
    /** What the pictures show, one after the other, and what they are going to. */
    private final byte[] shown = new byte[2 * BYTES * CELLS];
    private final byte[] goal = new byte[2 * BYTES * CELLS];
    private final float[] shares = new float[LANDS.size()];
    /** Whether any cell shows the fog of each land. */
    private final boolean[] there = new boolean[LANDS.size()];
    private int middleX;
    private int middleZ;
    /** How many cells to each side of the middle are read. */
    private int reach;
    private int reading;
    /** Whether the pictures have to be copied, and whether what is known about all cells has to be found out again. */
    private boolean changed;
    private boolean uncounted;
    /** Whether the cells around the camera have been read since the map was empty. */
    private boolean settled;
    private boolean foggy;
    private float highest;
    private float lowest;
    /** The first and the last cells with any fog. */
    private int lowX;
    private int lowZ;
    private int highX;
    private int highZ;

    public FogMap() {
        clear();
    }

    public void clear() {
        Arrays.fill(biome, NOWHERE);
        Arrays.fill(cellX, Integer.MIN_VALUE);
        Arrays.fill(shown, (byte) 0);
        Arrays.fill(goal, (byte) 0);
        changed = true;
        uncounted = false;
        settled = false;
        nothing();
    }

    private void nothing() {
        Arrays.fill(there, false);
        foggy = false;
        highest = 0;
        lowest = Float.MAX_VALUE;
        lowX = Integer.MAX_VALUE;
        lowZ = Integer.MAX_VALUE;
        highX = Integer.MIN_VALUE;
        highZ = Integer.MIN_VALUE;
    }

    /** What the map knows of one world means nothing in another one. */
    public void leave() {
        clear();
        air.forget();
    }

    /** Called once for every tick in Gielinor. The range is in blocks. */
    public void tick(ClientLevel level, double x, double z, int range) {
        int atX = Math.floorDiv(Mth.floor(x), CELL);
        int atZ = Math.floorDiv(Mth.floor(z), CELL);
        if (Math.abs(atX - middleX) > JUMP || Math.abs(atZ - middleZ) > JUMP) {
            clear();
        }
        int far = Math.min(range, FARTHEST) / CELL + BLUR;
        if (atX != middleX || atZ != middleZ || far != reach) {
            middleX = atX;
            middleZ = atZ;
            reach = far;
            evict();
        }
        if (!settled) {
            settled = settle(level);
        }
        int across = 2 * reach + 1;
        for (int i = 0; i < READ; i++) {
            reading = (reading + 1) % (across * across);
            read(level, atX - reach + reading % across, atZ - reach + reading / across);
            // Its neighbours on every side have been read since the last time, except for those of the first round.
            aim(atX - reach + reading % across - BLUR, atZ - reach + reading / across - BLUR);
        }
        fade();
        if (uncounted) {
            count();
        }
    }

    /** Reads the cells around the camera at once, and returns whether the world has all of them already. */
    private boolean settle(ClientLevel level) {
        boolean all = true;
        for (int i = 0; i < CLOSE_READ * CLOSE_READ; i++) {
            int x = middleX - CLOSE - BLUR + i % CLOSE_READ;
            int z = middleZ - CLOSE - BLUR + i / CLOSE_READ;
            read(level, x, z);
            all &= biome[place(x, z)] != NOWHERE;
        }
        // Not those at the edge: with the shortest view, nothing would change what they show until they are out of reach.
        for (int i = 0; i < CLOSE_AIMED * CLOSE_AIMED; i++) {
            aim(middleX - CLOSE + i % CLOSE_AIMED, middleZ - CLOSE + i / CLOSE_AIMED);
        }
        return all;
    }

    /** Empties the cells that are out of reach now. No two within it share a place, so none of those is in the way of another one. */
    private void evict() {
        for (int place = 0; place < CELLS; place++) {
            if (cellX[place] == Integer.MIN_VALUE) {
                continue;
            }
            long east = (long) cellX[place] - middleX;
            long south = (long) cellZ[place] - middleZ;
            if (Math.abs(east) > reach || Math.abs(south) > reach) {
                cellX[place] = Integer.MIN_VALUE;
                biome[place] = NOWHERE;
                blank(place);
            } else if (Math.max(east, south) > reach - BLUR) {
                // The last rows are only read for those before them. Nothing would change what they show, until they are out of reach.
                blank(place);
            }
        }
    }

    private void blank(int place) {
        for (int channel = 0; channel <= GROUND; channel++) {
            shown[index(place, channel)] = 0;
            goal[index(place, channel)] = 0;
        }
        changed = true;
        uncounted = true;
    }

    private static int place(int x, int z) {
        return Math.floorMod(z, SIDE) * SIDE + Math.floorMod(x, SIDE);
    }

    private static int first(int place) {
        return BYTES * place;
    }

    /** Where a land's share is, or the height, which comes after all of them. */
    private static int index(int place, int channel) {
        return first(place) + channel % BYTES + channel / BYTES * BYTES * CELLS;
    }

    private void read(ClientLevel level, int x, int z) {
        int place = place(x, z);
        int blockX = x * CELL + CELL / 2;
        int blockZ = z * CELL + CELL / 2;
        boolean there = level.getChunkSource().hasChunk(blockX >> 4, blockZ >> 4);
        cellX[place] = x;
        cellZ[place] = z;
        biome[place] = there ? air.index(level.getNoiseBiome(QuartPos.fromBlock(blockX), 0, QuartPos.fromBlock(blockZ))) : NOWHERE;
        if (there) {
            height[place] = ground(level, blockX, blockZ);
        }
    }

    /** The lowest of a few places in a cell, which is hardly ever the top of a tree. */
    private int ground(ClientLevel level, int x, int z) {
        int low = Integer.MAX_VALUE;
        int lowest = 0;
        for (int i = 0; i < PLACES_X.length; i++) {
            int top = level.getHeight(HEIGHTS, x + PLACES_X[i], z + PLACES_Z[i]);
            lowest = top < low ? i : lowest;
            low = Math.min(low, top);
        }
        //? if >=26.1 {
        return low;
        //?} else {
        /*return belowLeaves(level, x + PLACES_X[lowest], low, z + PLACES_Z[lowest]);
        *///?}
    }
    //? if <26.1 {

    /*/^* Goes down from the top of a tree to what would be the height without leaves. ^/
    private int belowLeaves(ClientLevel level, int x, int top, int z) {
        ChunkAccess chunk = level.getChunk(x >> 4, z >> 4);
        for (int y = top - 1; y >= top - TALLEST; y--) {
            if (Heightmap.Types.MOTION_BLOCKING_NO_LEAVES.isOpaque().test(chunk.getBlockState(spot.set(x, y, z)))) {
                return y + 1;
            }
        }
        return top;
    }
    *///?}

    /** What a cell should show: how much of the land around it each of the foggy ones has, and how high the ground is about there. */
    private void aim(int x, int z) {
        int place = place(x, z);
        if (cellX[place] != x || cellZ[place] != z) {
            return;
        }
        Arrays.fill(shares, 0);
        float all = 0;
        float land = 0;
        float up = 0;
        for (int i = 0; i < BLURRED * BLURRED; i++) {
            int dx = i % BLURRED - BLUR;
            int dz = i / BLURRED - BLUR;
            int other = place(x + dx, z + dz);
            if (biome[other] == NOWHERE || cellX[other] != x + dx || cellZ[other] != z + dz) {
                continue;
            }
            float weight = (BLUR + 1 - Math.abs(dx)) * (BLUR + 1 - Math.abs(dz));
            all += weight;
            up += weight * height[other];
            if (biome[other] < WATER) {
                land += weight;
                share(biome[other], weight);
            }
        }
        // Water has the fog of the lands on its banks, less of it where only some of them are foggy, and none out at sea.
        boolean water = biome[place] >= WATER;
        float near = water ? Math.min(1, 3 * land / Math.max(all, 1)) : 1;
        for (int i = 0; i < shares.length; i++) {
            float share = land > 0 ? shares[i] / land : 0;
            goal[index(place, i)] = (byte) Math.round(255 * near * (water ? share * share : share));
        }
        // 0 is for ground of which nothing is known.
        level(index(place, GROUND), all > 0 ? (byte) Mth.clamp(Math.round(up / all / STEP), 1, 255) : 0);
    }

    /** Sets the height that a cell should show. Between known and unknown there is nothing that it could pass on its way. */
    private void level(int index, byte ground) {
        goal[index] = ground;
        if (shown[index] != ground && (shown[index] == 0 || ground == 0)) {
            shown[index] = ground;
            changed = true;
            uncounted = true;
        }
    }

    private void share(int from, float weight) {
        for (int i = 0; i < shares.length; i++) {
            shares[i] += LANDS.get(i).ordinal() == from ? weight : 0;
        }
    }

    private void fade() {
        if (Arrays.equals(shown, goal)) {
            return;
        }
        for (int i = 0; i < shown.length; i++) {
            int now = shown[i] & 0xFF;
            shown[i] = (byte) (now + Mth.clamp((goal[i] & 0xFF) - now, -FADE, FADE));
        }
        changed = true;
        uncounted = true;
    }

    /** Finds out which lands show, where, and how high the ground is there. */
    private void count() {
        uncounted = false;
        nothing();
        for (int place = 0; place < CELLS; place++) {
            int ground = shown[index(place, GROUND)] & 0xFF;
            // 0 is a cell of which nothing is known.
            lowest = ground == 0 ? lowest : Math.min(lowest, STEP * ground);
            boolean any = false;
            for (int land = 0; land < GROUND; land++) {
                boolean has = shown[index(place, land)] != 0;
                there[land] |= has;
                any |= has;
            }
            if (any) {
                foggy = true;
                highest = Math.max(highest, STEP * ground);
                lowX = Math.min(lowX, cellX[place]);
                lowZ = Math.min(lowZ, cellZ[place]);
                highX = Math.max(highX, cellX[place]);
                highZ = Math.max(highZ, cellZ[place]);
            }
        }
    }

    /** Whether there is any land with fog on the map. */
    public boolean isFoggy() {
        return foggy;
    }

    /** Whether any fog of one of {@link #LANDS} is on the map. */
    public boolean has(int land) {
        return there[land];
    }

    /** Where the cells with any fog begin and end along each axis, in blocks. Only if there is any. */
    public int west() {
        return lowX * CELL;
    }

    public int north() {
        return lowZ * CELL;
    }

    public int east() {
        return (highX + 1) * CELL;
    }

    public int south() {
        return (highZ + 1) * CELL;
    }

    /** How high the ground below any fog is at most. */
    public float highest() {
        return highest;
    }

    /** How high the ground is at least, wherever that is known. */
    public float lowest() {
        return lowest;
    }

    /** About how high the ground is at a place, as the shader sees it, and 0 or little where that is not known. */
    float ground(double x, double z) {
        double cellsX = x / CELL - 0.5;
        double cellsZ = z / CELL - 0.5;
        int west = Mth.floor(cellsX);
        int north = Mth.floor(cellsZ);
        float partX = (float) (cellsX - west);
        float partZ = (float) (cellsZ - north);
        return Mth.lerp(partZ, Mth.lerp(partX, groundOf(west, north), groundOf(west + 1, north)),
                Mth.lerp(partX, groundOf(west, north + 1), groundOf(west + 1, north + 1)));
    }

    private float groundOf(int x, int z) {
        int place = place(x, z);
        return cellX[place] == x && cellZ[place] == z ? STEP * (shown[index(place, GROUND)] & 0xFF) : 0;
    }

    /** Copies the two pictures, each four bytes for a cell. Returns false if they are the same as the last time. */
    public boolean copy(ByteBuffer first, ByteBuffer second) {
        if (!changed) {
            return false;
        }
        first.clear().put(shown, 0, BYTES * CELLS).flip();
        second.clear().put(shown, BYTES * CELLS, BYTES * CELLS).flip();
        changed = false;
        return true;
    }
}
