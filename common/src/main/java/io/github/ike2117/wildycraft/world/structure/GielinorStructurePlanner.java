package io.github.ike2117.wildycraft.world.structure;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.world.LegacyTerrain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Decides, from the seed and the generated terrain alone, which chunks start which 1.7.10 WorldGenHandler structures.
 *
 * <p>Each chunk replays WorldGenHandler's attempts with Forge's per-chunk world generator random, checking the exact
 * surface blocks upstream tests at the same random heights, against the chunk's terrain after surface and carvers
 * (other decorations and structures are not seen). A structure's contents use their own seed, drawn when its check
 * passes, so every chunk it covers builds the same blocks. Slayer Towers and Volcanoes keep upstream's three-chunk
 * spacing: a candidate wins unless a nearer-ranked winning candidate lies within three chunks, which needs no lava
 * marker at y=30 and gives the same answer whichever chunk asks first.
 */
public final class GielinorStructurePlanner {
    /** The furthest any structure reaches from the minimum corner of the chunk that starts it. */
    public static final int REACH_MIN = -53, REACH_MAX = 78;
    private static final byte ASH = 1, SNOW = 2, SOIL = 3, SAND = 4, TAINTED = 5, BASALT = 6;
    private static final Map<Long, GielinorStructurePlanner> PLANNERS = new ConcurrentHashMap<>();

    /** A structure at a world position, built from {@code seed}. {@code param} is the Wilderness ruins' size. */
    public record Placement(StructureKind kind, int x, int y, int z, int param, long seed) {
        public int minX() {
            return x + kind.minDx;
        }

        public int maxX() {
            return x + kind.maxDx;
        }

        public int minZ() {
            return z + kind.minDz;
        }

        public int maxZ() {
            return z + kind.maxDz;
        }

        public boolean intersects(int minX, int minZ, int maxX, int maxZ) {
            return minX() <= maxX && maxX() >= minX && minZ() <= maxZ && maxZ() >= minZ;
        }
    }

    private record Candidates(List<Placement> before, Placement lava, long lavaRank, Placement lunar) {
    }

    private final long seed;
    private final Lru<byte[]> markers = new Lru<>(1024);
    private final Lru<Candidates> candidates = new Lru<>(8192);
    private final Lru<Boolean> lavaWins = new Lru<>(8192);
    private final Lru<List<Placement>> plans = new Lru<>(8192);

    private GielinorStructurePlanner(long seed) {
        this.seed = seed;
    }

    public static GielinorStructurePlanner forSeed(long seed) {
        if (PLANNERS.size() > 8 && !PLANNERS.containsKey(seed)) PLANNERS.clear();
        return PLANNERS.computeIfAbsent(seed, GielinorStructurePlanner::new);
    }

    /**
     * The structures chunk {@code (cx, cz)} starts, in upstream order. {@code terrain} is scratch space for this
     * thread built with the planner's seed.
     */
    public List<Placement> plan(LegacyTerrain terrain, int cx, int cz) {
        long key = key(cx, cz);
        List<Placement> plan = plans.get(key);
        if (plan != null) return plan;
        Candidates found = candidates(terrain, cx, cz);
        List<Placement> list = new ArrayList<>(found.before);
        if (found.lava != null && lavaWins(terrain, cx, cz)) list.add(found.lava);
        if (found.lunar != null) list.add(found.lunar);
        plan = Collections.unmodifiableList(list);
        plans.put(key, plan);
        return plan;
    }

    private boolean lavaWins(LegacyTerrain terrain, int cx, int cz) {
        long key = key(cx, cz);
        Boolean known = lavaWins.get(key);
        if (known != null) return known;
        Candidates self = candidates(terrain, cx, cz);
        boolean wins = self.lava != null;
        for (int dx = -3; wins && dx <= 3; dx++) {
            for (int dz = -3; wins && dz <= 3; dz++) {
                if (dx == 0 && dz == 0) continue;
                Candidates other = candidates(terrain, cx + dx, cz + dz);
                if (other.lava == null || !before(other.lavaRank, cx + dx, cz + dz, self.lavaRank, cx, cz)) continue;
                // Ranks strictly decrease along this recursion, so it ends.
                if (lavaWins(terrain, cx + dx, cz + dz)) wins = false;
            }
        }
        lavaWins.put(key, wins);
        return wins;
    }

    private static boolean before(long rank, int x, int z, long otherRank, int otherX, int otherZ) {
        if (rank != otherRank) return rank < otherRank;
        return x != otherX ? x < otherX : z < otherZ;
    }

    private Candidates candidates(LegacyTerrain terrain, int cx, int cz) {
        long key = key(cx, cz);
        Candidates found = candidates.get(key);
        if (found != null) return found;
        found = replay(terrain, cx, cz);
        candidates.put(key, found);
        return found;
    }

    /** WorldGenHandler.generateSurface's attempts for the chunk, with Forge's world generator random. */
    private Candidates replay(LegacyTerrain terrain, int cx, int cz) {
        Random random = new Random(seed);
        long xSeed = random.nextLong() >> 2 + 1L;
        long zSeed = random.nextLong() >> 2 + 1L;
        random.setSeed(xSeed * cx + zSeed * cz ^ seed);
        int x = cx * 16, z = cz * 16;
        List<Placement> before = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            int px = x + random.nextInt(16), py = random.nextInt(128), pz = z + random.nextInt(16);
            int size = 3 + random.nextInt(4);
            // isAirBlock(posY + 1) holds above every surface block of the terrain.
            if (is(terrain, px, py, pz, ASH)) {
                before.add(new Placement(StructureKind.WILDERNESS_RUINS, px, py, pz, size, random.nextLong()));
            }
        }
        for (int i = 0; i < 15; i++) {
            int px = x + random.nextInt(16), py = random.nextInt(128), pz = z + random.nextInt(16);
            if (is(terrain, px, py, pz, ASH) && is(terrain, px + 43, py, pz + 23, ASH) && is(terrain, px + 6, py, pz + 13, ASH)) {
                before.add(new Placement(StructureKind.BLACK_KNIGHTS_FORTRESS, px, py, pz, 0, random.nextLong()));
            }
        }
        for (int i = 0; i < 8; i++) {
            int px = x + random.nextInt(16), py = random.nextInt(128), pz = z + random.nextInt(16);
            if (square(terrain, px, py, pz, 20, 20, SNOW)) {
                before.add(new Placement(StructureKind.FREMENNIK_VILLAGE, px, py, pz, 0, random.nextLong()));
            }
        }
        for (int i = 0; i < 3; i++) {
            int px = x + random.nextInt(16), py = random.nextInt(128), pz = z + random.nextInt(16);
            if (square(terrain, px, py, pz, 5, 5, SOIL)) {
                before.add(new Placement(StructureKind.DARK_WIZARDS_CIRCLE, px, py + 1, pz, 0, random.nextLong()));
            }
        }
        for (int i = 0; i < 12; i++) {
            int px = x + random.nextInt(16), py = random.nextInt(128), pz = z + random.nextInt(16);
            if (is(terrain, px, py, pz, SOIL) && is(terrain, px + 11, py, pz + 11, SOIL) && is(terrain, px, py, pz + 12, SOIL)
                    && is(terrain, px + 11, py, pz, SOIL)) {
                before.add(new Placement(StructureKind.DARK_WIZARDS_TOWER, px, py, pz, 0, random.nextLong()));
            }
        }
        for (int i = 0; i < 12; i++) {
            int px = x + random.nextInt(16), py = random.nextInt(128), pz = z + random.nextInt(16);
            if (square(terrain, px, py, pz, 15, 15, SNOW)) {
                before.add(new Placement(StructureKind.LIGHTHOUSE, px, py, pz, 0, random.nextLong()));
            }
        }
        for (int i = 0; i < 8; i++) {
            int px = x + random.nextInt(16), py = random.nextInt(64) + 30, pz = z + random.nextInt(16);
            if (square(terrain, px, py, pz, 20, 20, SAND)) {
                before.add(new Placement(StructureKind.DESERT_PYRAMID, px, py, pz, 0, random.nextLong()));
            }
        }
        Placement lava = null;
        int towerY = random.nextInt(120) + 10;
        if (is(terrain, x, towerY, z, TAINTED)) {
            lava = new Placement(StructureKind.SLAYER_TOWER, x, towerY + 5, z, 0, random.nextLong());
        }
        // Upstream stops after the first Volcano check that passes. A Slayer Tower in this chunk leaves its lava
        // marker here, and a losing candidate has a winner's marker nearby, so either way only a lone Volcano places.
        boolean volcano = false;
        for (int i = 0; i < 2 && !volcano; i++) {
            int volcanoY = random.nextInt(50) + 50;
            if (is(terrain, x, volcanoY, z, BASALT)) {
                volcano = true;
                if (lava == null) {
                    int vx = x + random.nextInt(16), vz = z + random.nextInt(16);
                    lava = new Placement(StructureKind.VOLCANO, vx, volcanoY - 15, vz, 0, random.nextLong());
                }
            }
        }
        Placement lunar = null;
        int lunarY = random.nextInt(120) + 10;
        if (is(terrain, x, lunarY, z, SNOW)) {
            int lx = x + random.nextInt(16) - 53, ly = lunarY + random.nextInt(60) + 40, lz = z + random.nextInt(16) - 50;
            lunar = new Placement(StructureKind.LUNAR_ISLE, lx, ly, lz, 0, random.nextLong());
        }
        return new Candidates(List.copyOf(before), lava, lava == null ? 0 : mix(seed ^ key(cx, cz)), lunar);
    }

    private boolean square(LegacyTerrain terrain, int x, int y, int z, int dx, int dz, byte marker) {
        return is(terrain, x, y, z, marker) && is(terrain, x + dx, y, z + dz, marker) && is(terrain, x, y, z + dz, marker)
                && is(terrain, x + dx, y, z, marker);
    }

    /** Whether the terrain block at a position is the given surface marker. */
    private boolean is(LegacyTerrain terrain, int x, int y, int z, byte marker) {
        if (y < 0 || y >= 128) return false;
        byte[] column = markers(terrain, x >> 4, z >> 4);
        int base = ((x & 15) * 16 + (z & 15)) * 4;
        return column[base] == y && column[base + 1] == marker || column[base + 2] == y && column[base + 3] == marker;
    }

    /** The two highest surface markers of every column of a chunk, as (y, marker) pairs; y is -1 for none. */
    private byte[] markers(LegacyTerrain terrain, int cx, int cz) {
        long key = key(cx, cz);
        byte[] found = markers.get(key);
        if (found != null) return found;
        if (terrain.seed != seed) throw new IllegalArgumentException("terrain seed " + terrain.seed + " is not " + seed);
        Block[] blocks = terrain.carvedChunk(cx, cz);
        found = new byte[256 * 4];
        java.util.Arrays.fill(found, (byte) -1);
        for (int column = 0; column < 256; column++) {
            int slot = 0;
            for (int y = 127; y >= 0 && slot < 2; y--) {
                byte marker = marker(blocks[column * 128 + y]);
                if (marker == 0) continue;
                found[column * 4 + slot * 2] = (byte) y;
                found[column * 4 + slot * 2 + 1] = marker;
                slot++;
            }
        }
        markers.put(key, found);
        return found;
    }

    private static byte marker(Block block) {
        if (block == null || block == Blocks.AIR || block == Blocks.STONE) return 0;
        if (block == ModBlocks.ASH.get()) return ASH;
        if (block == Blocks.SNOW_BLOCK) return SNOW;
        if (block == ModBlocks.GIELINOR_SOIL.get()) return SOIL;
        if (block == ModBlocks.GIELINOR_SAND.get()) return SAND;
        if (block == ModBlocks.TAINTED_EARTH.get()) return TAINTED;
        if (block == ModBlocks.BASALT.get()) return BASALT;
        return 0;
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 | cz & 0xFFFFFFFFL;
    }

    private static long mix(long z) {
        z = (z ^ z >>> 30) * 0xbf58476d1ce4e5b9L;
        z = (z ^ z >>> 27) * 0x94d049bb133111ebL;
        return z ^ z >>> 31;
    }

    /** A small least-recently-used cache shared by the world generation threads. */
    private static final class Lru<V> {
        private final Map<Long, V> map;

        Lru(int capacity) {
            map = new LinkedHashMap<>(capacity, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, V> eldest) {
                    return size() > capacity;
                }
            };
        }

        synchronized V get(long key) {
            return map.get(key);
        }

        synchronized void put(long key, V value) {
            map.put(key, value);
        }
    }
}
