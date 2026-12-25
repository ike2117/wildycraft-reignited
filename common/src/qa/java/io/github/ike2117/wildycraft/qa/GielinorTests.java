package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.carver.CarveArea;
import io.github.ike2117.wildycraft.world.carver.ClassicCaves;
import io.github.ike2117.wildycraft.world.carver.ClassicRavines;
import java.awt.image.BufferedImage;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/** Gielinor's map, and its underground against what Minecraft 1.6.4's own code dug. */
final class GielinorTests {
    private static final long SEED = 42;
    private static final int RANGE = 8;
    private static final int CAVE_RARITY = 15;
    private static final int RAVINE_RARITY = 50;
    private static final byte STONE = 1;
    private static final byte WATER = 9;
    private static final byte LAVA = 10;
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

    /** Half the width, in chunks, of the real underground that is inspected. */
    private static final int SAMPLE = 5;
    private static final int LOWEST_AIR = 11;
    private static final int HIGHEST = 48;
    private static final int SLICE = 24;
    private static final int PIXELS = 3;

    private GielinorTests() {
    }

    // ---- 1.6.4's caves, on solid stone ----

    /** Solid stone in the layout of 1.6.4's chunk arrays: 128 blocks high, one column after the other. */
    private static final class StoneChunk implements CarveArea {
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

    static void classicCarvers(QaContext q) throws Exception {
        counts();
        flooded(q);
        StoneChunk fixture = new StoneChunk(-6, -6);
        fixture.caves(SEED);
        QaContext.equal(fixture.sha(), CAVES_SHA, "1.6.4's caves at chunk -6, -6");
        fixture.ravines(SEED);
        QaContext.equal(fixture.sha(), CAVES_AND_RAVINES_SHA, "1.6.4's caves and ravines at chunk -6, -6");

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
        QaContext.near(100 * deepAir / (columns * 46), 4.648, 0.001, "percent of air from Y=10 to 55");
        QaContext.near(100 * sliceAir / columns, 7.777, 0.001, "percent of air at Y=24");
        QaContext.equal(lava, 19260, "lava blocks");
        q.note("same blocks as the original 1.6.4 code");
    }

    /** Caves keep a wall of stone between them and water, and go on as before away from it. */
    private static void flooded(QaContext q) throws Exception {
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
        QaContext.check(counts[0] > 1000 && counts[1] > 1000, "too few caves near the water: " + Arrays.toString(counts));
        QaContext.equal(HexFormat.of().formatHex(digest.digest()), FLOODED_SHA, "caves around water");
    }

    private static void compareFlooded(StoneChunk dry, StoneChunk wet, int[] counts) {
        for (int i = 0; i < wet.blocks.length; i++) {
            int y = i % 128;
            byte block = wet.blocks[i];
            boolean water = y >= WATER_FROM && y <= WATER_TO;
            QaContext.check((block == WATER) == water, "water dug away at Y=" + y);
            QaContext.check(block == STONE || water || dry.blocks[i] == block, "a cave that only the water made at Y=" + y);
            boolean beside = y == WATER_FROM - 1 || y == WATER_TO + 1;
            QaContext.check(!beside || block == STONE, "a cave open to the water at Y=" + y);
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
        QaContext.equal(List.of(starts, total, most), List.of(454, 2858, 30), "chunks with caves, caves, most in a chunk");
    }

    // ---- The map ----

    static void atlas(QaContext q) throws Exception {
        GielinorMap map = GielinorMap.sample(q);
        q.writeImage("gielinor-atlas.png", map.biomeImage());
        q.writeImage("gielinor-terrain.png", map.terrainImage());
        Map<GielinorBiome, double[]> centres = map.centres(GielinorMap.NEAR);
        for (GielinorBiome biome : GielinorBiome.values()) {
            QaContext.check(centres.containsKey(biome), "no " + biome.path() + " within 2800 blocks of the origin");
        }
        // North is -Z and east is +X.
        lies(centres, GielinorBiome.WILDERNESS, 0, -1);
        lies(centres, GielinorBiome.WILDERNESS_VOLCANIC, 0, -1);
        lies(centres, GielinorBiome.TROLL_COUNTRY, 0, -1);
        lies(centres, GielinorBiome.FREMENNIK_ICELANDS, -1, -1);
        lies(centres, GielinorBiome.KANDARIN_WOODLANDS, -1, 0);
        lies(centres, GielinorBiome.TIRANNWN_FOREST, -1, 1);
        lies(centres, GielinorBiome.VARLAMORE_SAVANNAH, -1, 0);
        lies(centres, GielinorBiome.MORYTANIA_SWAMP, 1, 0);
        lies(centres, GielinorBiome.MORYTANIA_FOREST, 1, 0);
        lies(centres, GielinorBiome.KHARIDIAN_DESERT, 1, 1);
        lies(centres, GielinorBiome.KARAMJA_JUNGLE, 0, 1);
        lies(centres, GielinorBiome.KARAMJA_VOLCANO, 0, 1);
        lies(centres, GielinorBiome.FOSSIL_MUSHROOM_FOREST, 1, -1);
        origins(q);
        locates(q);
        q.note("all " + centres.size() + " biomes near the origin");
    }

    private static void lies(Map<GielinorBiome, double[]> centres, GielinorBiome biome, int east, int south) {
        double[] centre = centres.get(biome);
        boolean right = (east == 0 || centre[0] * east > 300) && (south == 0 || centre[1] * south > 300);
        QaContext.check(right, String.format(Locale.ROOT, "%s is around %.0f, %.0f", biome.path(), centre[0], centre[1]));
    }

    /** In any world, the origin is on dry land in Misthalin. */
    private static void origins(QaContext q) {
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
            for (long seed = 0; seed < 24; seed++) {
                RandomState state = RandomState.create(generator.generatorSettings().value(),
                        level.registryAccess().lookupOrThrow(Registries.NOISE), seed);
                GielinorBiome biome = GielinorMap.biome(0, 0, state.sampler());
                QaContext.check(biome == GielinorBiome.MISTHALIN_PLAINS || biome == GielinorBiome.MISTHALIN_WOODS,
                        "the origin is in " + biome.path() + " with seed " + seed);
                int height = generator.getBaseHeight(0, 0, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
                QaContext.check(height >= 63, "the ground at the origin is at " + height + " with seed " + seed);
            }
        });
    }

    private static void locates(QaContext q) {
        BlockPos volcano = q.server(() -> {
            var found = GielinorMap.level(q).findClosestBiome3d(
                    biome -> biome.is(GielinorBiome.KARAMJA_VOLCANO.key()), new BlockPos(0, 70, 0), 6400, 32, 64);
            return found == null ? null : found.getFirst();
        });
        QaContext.check(volcano != null && volcano.getZ() > 900, "/locate biome finds Karamja's volcano at " + volcano);
    }

    // ---- The real underground ----

    /** What generated chunks look like underground, next to 1.6.4's caves for the same seed. */
    static void underground(QaContext q) throws Exception {
        int width = SAMPLE * 2 * 16;
        BufferedImage image = new BufferedImage(width * PIXELS, (width + 128) * PIXELS, BufferedImage.TYPE_INT_RGB);
        Tally tally = new Tally();
        for (int chunkX = -SAMPLE; chunkX < SAMPLE; chunkX++) {
            for (int chunkZ = -SAMPLE; chunkZ < SAMPLE; chunkZ++) {
                StoneChunk classic = new StoneChunk(chunkX, chunkZ);
                classic.caves(SEED);
                // The game gives each carver of a biome its own seed. Ravines come second.
                classic.ravines(SEED + 1);
                int x = chunkX;
                int z = chunkZ;
                q.server(() -> inspect(GielinorMap.level(q).getChunk(x, z), classic, tally, image));
            }
        }
        q.writeImage("gielinor-cave-slice.png", image);
        tally.check(q);
        cavePicture(q, tally.roomiest);
    }

    private static final class Tally {
        private int classicAir;
        private int stillOpen;
        private int stillDry;
        private int flooded;
        private int burning;
        private int classicSolid;
        private int newlyOpen;
        private int classicLava;
        private int stillLava;
        private int bedrockHoles;
        private int mostSpace;
        private BlockPos roomiest = BlockPos.ZERO;
        private final Map<String, Integer> blocks = new TreeMap<>();

        void check(QaContext q) {
            double open = 100.0 * stillOpen / classicAir;
            double extra = 100.0 * newlyOpen / classicSolid;
            double lava = 100.0 * stillLava / classicLava;
            double dry = 100.0 * stillDry / classicAir;
            double wet = 100.0 * flooded / classicAir;
            q.note(String.format(Locale.ROOT, "%.2f%% of 1.6.4's cave air is air, %.2f%% water and %.2f%% lava", dry, wet,
                    100.0 * burning / classicAir));
            QaContext.check(dry > 97, "only " + dry + "% of 1.6.4's caves for this seed are dry");
            QaContext.check(wet < 1, wet + "% of the caves are flooded");
            q.note(String.format(Locale.ROOT, "%.2f%% of 1.6.4's caves are there, and %.3f%% more of the rest is open; "
                    + "%.1f%% of the lava", open, extra, lava));
            QaContext.check(open > 97, "only " + open + "% of 1.6.4's caves for this seed are there");
            QaContext.check(extra < 1, extra + "% of what 1.6.4 left solid is open");
            QaContext.check(lava > 95, "only " + lava + "% of 1.6.4's cave lava is there");
            QaContext.equal(bedrockHoles, 0, "holes in the bottom of the world");
            for (String ore : List.of("minecraft:coal_ore", "minecraft:iron_ore", "minecraft:gold_ore", "minecraft:redstone_ore",
                    "minecraft:lapis_ore", "minecraft:diamond_ore", "minecraft:copper_ore", "wildycraft:mithril_ore",
                    "wildycraft:adamantite_ore", "wildycraft:runite_ore")) {
                QaContext.check(blocks.getOrDefault(ore, 0) > 0, "no " + ore + " underground");
            }
            QaContext.check(!blocks.containsKey("minecraft:deepslate"), "deepslate underground");
        }
    }

    private static void inspect(LevelChunk chunk, StoneChunk classic, Tally tally, BufferedImage image) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int blockX = classic.minBlockX() + x;
                int blockZ = classic.minBlockZ() + z;
                tally.bedrockHoles += chunk.getBlockState(pos.set(blockX, 0, blockZ)).is(Blocks.BEDROCK) ? 0 : 1;
                for (int y = 5; y < HIGHEST; y++) {
                    compare(chunk.getBlockState(pos.set(blockX, y, blockZ)), classic.at(x, y, z), y, tally);
                }
                draw(chunk, classic, x, z, image);
            }
        }
        int space = 0;
        for (BlockPos near : BlockPos.betweenClosed(5, 20, 5, 11, 25, 11)) {
            space += chunk.getBlockState(near).isAir() ? 1 : 0;
        }
        if (space > tally.mostSpace) {
            tally.mostSpace = space;
            tally.roomiest = new BlockPos(classic.minBlockX() + 8, 22, classic.minBlockZ() + 8);
        }
    }

    private static void compare(BlockState state, byte classic, int y, Tally tally) {
        tally.blocks.merge(QaContext.id(state), 1, Integer::sum);
        if (classic == LAVA) {
            tally.classicLava++;
            tally.stillLava += state.is(Blocks.LAVA) || state.is(Blocks.OBSIDIAN) ? 1 : 0;
        }
        if (y < LOWEST_AIR) {
            return;
        }
        // Springs and lakes run into caves after they were dug.
        boolean open = state.isAir() || !state.getFluidState().isEmpty();
        if (classic == 0) {
            tally.classicAir++;
            tally.stillOpen += open ? 1 : 0;
            tally.stillDry += state.isAir() ? 1 : 0;
            tally.flooded += state.is(Blocks.WATER) ? 1 : 0;
            tally.burning += state.is(Blocks.LAVA) ? 1 : 0;
        } else {
            tally.classicSolid++;
            tally.newlyOpen += open ? 1 : 0;
        }
    }

    /** Above, the layer at {@link #SLICE} from above. Below, a cut from west to east through the origin. */
    private static void draw(LevelChunk chunk, StoneChunk classic, int x, int z, BufferedImage image) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int blockX = classic.minBlockX() + x;
        int blockZ = classic.minBlockZ() + z;
        int width = SAMPLE * 2 * 16;
        dot(image, blockX + width / 2, blockZ + width / 2, color(chunk.getBlockState(pos.set(blockX, SLICE, blockZ))));
        if (blockZ == 0) {
            for (int y = 0; y < 128; y++) {
                dot(image, blockX + width / 2, width + 127 - y, color(chunk.getBlockState(pos.set(blockX, y, blockZ))));
            }
        }
    }

    private static int color(BlockState state) {
        if (state.isAir()) {
            return 0x101010;
        }
        if (state.is(Blocks.LAVA)) {
            return 0xFF6010;
        }
        if (state.is(Blocks.WATER)) {
            return 0x3060FF;
        }
        String id = QaContext.id(state);
        if (id.endsWith("_ore")) {
            return id.startsWith("wildycraft") ? 0x40C0C0 : 0xE0C040;
        }
        return state.is(Blocks.STONE) ? 0x808080 : state.is(Blocks.BEDROCK) ? 0x303030 : 0x9A7A5A;
    }

    private static void dot(BufferedImage image, int x, int y, int color) {
        for (int dx = 0; dx < PIXELS; dx++) {
            for (int dy = 0; dy < PIXELS; dy++) {
                image.setRGB(x * PIXELS + dx, y * PIXELS + dy, color);
            }
        }
    }

    private static void cavePicture(QaContext q, BlockPos room) {
        // A ravine can be over 100 blocks long, and where its end is not loaded the sky shows.
        try (GielinorVisit visit = new GielinorVisit(q, 7)) {
            q.gameMode(GameType.SPECTATOR);
            visit.go(room.getX() + 0.5, room.getY(), room.getZ() + 0.5, 30, 5);
            // After the journey, on which 1.20.1 loses effects on the client.
            q.cmd("effect give @s minecraft:night_vision 600 0 true");
            q.waitClient("Night Vision", 40, () -> q.mc.player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION));
            q.ticks(3);
            q.screenshot("gielinor-cave.png");
        }
    }
}
