package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.carver.CarveArea;
import io.github.ike2117.wildycraft.world.carver.ClassicCaves;
import io.github.ike2117.wildycraft.world.carver.ClassicRavines;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;

/** Server-safe tests for Gielinor's map and its classic 1.6.4 cave and ravine carvers. */
final class GielinorAtlasTests {
    static final long SEED = 42;
    private static final int RANGE = 8;
    private static final int CAVE_RARITY = 15;
    private static final int RAVINE_RARITY = 50;
    static final byte STONE = 1;
    static final byte WATER = 9;
    static final byte LAVA = 10;
    /** From running the original server's MapGenCaves and MapGenRavine on solid stone, with seed 42, at chunk (-6, -6). */
    private static final String CAVES_SHA = "a1899a438e6b0c57a1a77535afc7e18c68e9a77e19d4fac4a676181ae04e1ac3";
    private static final String CAVES_AND_RAVINES_SHA = "8e99b87bb9db1e6ab9e95d95d686a8209e5897923784d2a25b9947e37da7383a";

    /**
     * Chunks from (-6, -6) on with water from Y=30 to 37, dug by this mod's code. A review compared that code with the
     * original server's in 2,500 chunks, half of them with water, and no block was different.
     */
    private static final String FLOODED_SHA = "26abb871357e68fdf60a264787efef5d7c7cf704b1c45a27d21a5800ca24ef19";
    private static final int WATER_FROM = 30;
    private static final int WATER_TO = 37;
    private static final int FLOODED_CHUNKS = 6;
    private static final int SLICE = 24;
    private static final double LOCATED_WITHIN = 3200;

    private GielinorAtlasTests() {
    }

    /** Solid stone in the layout of 1.6.4's chunk arrays: 128 blocks high, one column after the other. */
    static final class StoneChunk implements CarveArea {
        private final byte[] blocks = new byte[16 * 16 * 128];
        private final int chunkX;
        private final int chunkZ;

        StoneChunk(int chunkX, int chunkZ) {
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            Arrays.fill(blocks, STONE);
        }

        byte at(int x, int y, int z) {
            return blocks[(x * 16 + z) * 128 + y];
        }

        @Override
        public int minBlockX() {
            return chunkX * 16;
        }

        @Override
        public int minBlockZ() {
            return chunkZ * 16;
        }

        @Override
        public BlockState get(int x, int y, int z) {
            byte block = at(x, y, z);
            Block type = switch (block) {
                case STONE -> Blocks.STONE;
                case WATER -> Blocks.WATER;
                case LAVA -> Blocks.LAVA;
                default -> Blocks.CAVE_AIR;
            };
            return type.defaultBlockState();
        }

        @Override
        public boolean carvable(int x, int y, int z, BlockState state) {
            return state.is(Blocks.STONE);
        }

        @Override
        public boolean dig(int x, int y, int z, BlockState cavity) {
            blocks[(x * 16 + z) * 128 + y] = cavity.is(Blocks.LAVA) ? LAVA : 0;
            return true;
        }

        @Override
        public void cover(int x, int y, int z, BlockState turf) {
            throw new IllegalStateException("grass in solid stone");
        }

        void flood() {
            for (int i = 0; i < blocks.length; i++) {
                if (i % 128 >= WATER_FROM && i % 128 <= WATER_TO) {
                    blocks[i] = WATER;
                }
            }
        }

        void caves(long seed) {
            Random multipliers = new Random(seed);
            long factorX = multipliers.nextLong();
            long factorZ = multipliers.nextLong();
            for (int x = chunkX - RANGE; x <= chunkX + RANGE; x++) {
                for (int z = chunkZ - RANGE; z <= chunkZ + RANGE; z++) {
                    LegacyRandomSource random = source(seed, x, z, factorX, factorZ);
                    ClassicCaves.carve(this, random, x * 16, z * 16, ClassicCaves.count(random, CAVE_RARITY));
                }
            }
        }

        void ravines(long seed) {
            Random multipliers = new Random(seed);
            long factorX = multipliers.nextLong();
            long factorZ = multipliers.nextLong();
            for (int x = chunkX - RANGE; x <= chunkX + RANGE; x++) {
                for (int z = chunkZ - RANGE; z <= chunkZ + RANGE; z++) {
                    LegacyRandomSource random = source(seed, x, z, factorX, factorZ);
                    if (ClassicRavines.count(random, RAVINE_RARITY) > 0) {
                        ClassicRavines.carve(this, random, x * 16, z * 16);
                    }
                }
            }
        }

        String sha() throws Exception {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(blocks));
        }
    }

    private static LegacyRandomSource source(long seed, int x, int z, long factorX, long factorZ) {
        return new LegacyRandomSource(x * factorX ^ z * factorZ ^ seed);
    }

    static void classicCarvers(QaServerContext q) throws Exception {
        counts();
        flooded(q);
        StoneChunk fixture = new StoneChunk(-6, -6);
        fixture.caves(SEED);
        QaServerContext.equal(fixture.sha(), CAVES_SHA, "1.6.4's caves at chunk -6, -6");
        fixture.ravines(SEED);
        QaServerContext.equal(fixture.sha(), CAVES_AND_RAVINES_SHA, "1.6.4's caves and ravines at chunk -6, -6");

        int deepAir = 0;
        int sliceAir = 0;
        int lava = 0;
        for (int x = -6; x < 6; x++) {
            for (int z = -6; z < 6; z++) {
                StoneChunk chunk = new StoneChunk(x, z);
                chunk.caves(SEED);
                chunk.ravines(SEED);
                for (int i = 0; i < chunk.blocks.length; i++) {
                    int y = i % 128;
                    boolean air = chunk.blocks[i] == 0;
                    deepAir += air && y >= 10 && y <= 55 ? 1 : 0;
                    sliceAir += air && y == SLICE ? 1 : 0;
                    lava += chunk.blocks[i] == LAVA ? 1 : 0;
                }
            }
            q.ticks(1);
        }
        double columns = 144 * 256;
        QaServerContext.near(100 * deepAir / (columns * 46), 4.648, 0.001, "percent of air from Y=10 to 55");
        QaServerContext.near(100 * sliceAir / columns, 7.777, 0.001, "percent of air at Y=24");
        QaServerContext.equal(lava, 19260, "lava blocks");
        q.note("same blocks as the original 1.6.4 code");
    }

    /** Caves keep a wall of stone between them and water, and go on as before away from it. */
    private static void flooded(QaServerContext q) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        int[] counts = new int[2];
        for (int x = -6; x < -6 + FLOODED_CHUNKS; x++) {
            for (int z = -6; z < -6 + FLOODED_CHUNKS; z++) {
                StoneChunk dry = new StoneChunk(x, z);
                StoneChunk wet = new StoneChunk(x, z);
                wet.flood();
                for (StoneChunk chunk : List.of(dry, wet)) {
                    chunk.caves(SEED);
                    chunk.ravines(SEED);
                }
                compareFlooded(dry, wet, counts);
                digest.update(wet.blocks);
            }
        }
        q.note(counts[0] + " blocks of cave near the water, " + counts[1] + " blocks not dug because of it");
        QaServerContext.check(counts[0] > 1000 && counts[1] > 1000, "too few caves near the water: " + Arrays.toString(counts));
        QaServerContext.equal(HexFormat.of().formatHex(digest.digest()), FLOODED_SHA, "caves around water");
    }

    private static void compareFlooded(StoneChunk dry, StoneChunk wet, int[] counts) {
        for (int i = 0; i < wet.blocks.length; i++) {
            int y = i % 128;
            byte block = wet.blocks[i];
            boolean water = y >= WATER_FROM && y <= WATER_TO;
            QaServerContext.check((block == WATER) == water, "water dug away at Y=" + y);
            QaServerContext.check(block == STONE || water || dry.blocks[i] == block, "a cave that only the water made at Y=" + y);
            boolean beside = y == WATER_FROM - 1 || y == WATER_TO + 1;
            QaServerContext.check(!beside || block == STONE, "a cave open to the water at Y=" + y);
            counts[0] += !water && block != STONE ? 1 : 0;
            counts[1] += block == STONE && dry.blocks[i] != STONE ? 1 : 0;
        }
    }

    /** How many caves start in 10,000 chunks. */
    private static void counts() {
        Random multipliers = new Random(SEED);
        long factorX = multipliers.nextLong();
        long factorZ = multipliers.nextLong();
        int starts = 0;
        int total = 0;
        int most = 0;
        for (int x = -50; x < 50; x++) {
            for (int z = -50; z < 50; z++) {
                int count = ClassicCaves.count(source(SEED, x, z, factorX, factorZ), CAVE_RARITY);
                starts += count > 0 ? 1 : 0;
                total += count;
                most = Math.max(most, count);
            }
        }
        QaServerContext.equal(List.of(starts, total, most), List.of(454, 2858, 30), "chunks with caves, caves, most in a chunk");
    }

    static void atlas(QaServerContext q) throws Exception {
        GielinorMap map = GielinorMap.known(q);
        q.writeImage("gielinor-atlas.png", map.biomeImage());
        q.writeImage("gielinor-terrain.png", map.terrainImage());
        Map<GielinorBiome, double[]> centres = map.centres(GielinorMap.NEAR);
        for (GielinorBiome biome : GielinorBiome.values()) {
            QaServerContext.check(centres.containsKey(biome), "no " + biome.path() + " within 2800 blocks of the origin");
        }
        locates(q, GielinorBiome.KARAMJA_VOLCANO);
        locates(q, GielinorBiome.KHARIDIAN_DESERT);
        locates(q, GielinorBiome.TROLL_COUNTRY);
        locates(q, GielinorBiome.FREMENNIK_PEAKS);
        q.note("all " + centres.size() + " biomes near the origin");
    }

    /** /locate biome finds a biome near the origin, where the world has it. */
    private static void locates(QaServerContext q, GielinorBiome biome) {
        BlockPos place = q.server(() -> {
            var found = GielinorMap.level(q).findClosestBiome3d(
                    candidate -> candidate.is(biome.key()), new BlockPos(0, 70, 0), 6400, 32, 64);
            return found == null ? null : found.getFirst();
        });
        QaServerContext.check(place != null && place.distSqr(new BlockPos(0, 70, 0)) < LOCATED_WITHIN * LOCATED_WITHIN,
                "/locate biome finds " + biome.path() + " at " + place);
        GielinorBiome there = q.server(() -> GielinorMap.biome(place.getX(), place.getZ(),
                GielinorMap.level(q).getChunkSource().randomState().sampler()));
        QaServerContext.equal(there, biome, "the biome that /locate finds at " + place);
    }
}
