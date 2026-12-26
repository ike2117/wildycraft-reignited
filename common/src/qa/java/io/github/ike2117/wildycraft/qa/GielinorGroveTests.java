package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** The groves of Gielinor's regions, on a field in the test world: the same in whatever order chunks are finished. */
final class GielinorGroveTests {
    /** How many chunks a field has to each side. Only those inside its edge get trees. */
    private static final int SIDE = 6;
    private static final int FLOOR = -30;
    private static final int TOP = FLOOR + 34;
    private static final int LIVING = LeavesBlock.DECAY_DISTANCE - 1;
    private static final String JUNGLE = "karamja_jungle";
    /** Every region's grove on the ground it stands on. The rest are places where two things once met in the wrong way. */
    private static final List<Field> FIELDS = List.of(Field.of("kandarin", Blocks.GRASS_BLOCK).withStream(),
            Field.of("tirannwn", Blocks.GRASS_BLOCK), Field.of("morytania_swamp", Blocks.MUD).withStream(),
            Field.of("morytania_forest", Blocks.GRASS_BLOCK), Field.of("kharidian_desert", Blocks.SAND),
            Field.of("kharidian_oasis", Blocks.GRASS_BLOCK), Field.of("karamja_jungle", Blocks.GRASS_BLOCK),
            Field.of("karamja_volcano", Blocks.BASALT), Field.of("fremennik", Blocks.SNOW_BLOCK).inIceLands(),
            Field.of("troll_country", Blocks.TUFF), Field.of("varlamore", Blocks.GRASS_BLOCK), Field.of("beach", Blocks.SAND),
            // Snow under trees that reach over a finished chunk, and frozen water.
            Field.of("fremennik", Blocks.GRASS_BLOCK).at(24, 8).withStream().inIceLands(),
            // Two outcrops shared a column, and a log lay down in reeds.
            Field.of("troll_country", Blocks.TUFF).at(-2, 53), Field.of("karamja_jungle", Blocks.GRASS_BLOCK).at(-9, 31).withStream(), Field.of("morytania_swamp", Blocks.MUD).at(2, 10).withStream());
    /** Groves of which one wood has to have a certain part, in percent. */
    private static final List<Share> SHARES = List.of(new Share("kandarin", "wildycraft:maple_log", 8, 45),
            new Share(JUNGLE, "wildycraft:palm_log", 45, 90), new Share("kharidian_oasis", "wildycraft:palm_log", 100, 100),
            new Share("varlamore", "minecraft:oak_log", 70, 100), new Share("morytania_swamp", "wildycraft:willow_log", 100, 100));

    private record Share(String grove, String wood, int least, int most) {
    }

    /**
     * @param wet  whether a stream runs through it
     * @param cold whether it lies in the ice lands, where snow falls on each chunk once it has its trees
     */
    private record Field(String grove, Block ground, int chunkX, int chunkZ, boolean wet, boolean cold) {
        static Field of(String grove, Block ground) {
            return new Field(grove, ground, 24, 0, false, false);
        }

        Field at(int x, int z) {
            return new Field(grove, ground, x, z, wet, cold);
        }

        Field withStream() {
            return new Field(grove, ground, chunkX, chunkZ, true, cold);
        }

        Field inIceLands() {
            return new Field(grove, ground, chunkX, chunkZ, wet, true);
        }

        Iterable<BlockPos> blocks(int from, int to) {
            return BlockPos.betweenClosed(chunkX << 4, from, chunkZ << 4, ((chunkX + SIDE) << 4) - 1, to, ((chunkZ + SIDE) << 4) - 1);
        }

        /** A stream that winds, but stays inside. */
        boolean isStream(int x, int z) {
            int along = z - (chunkZ << 4);
            double middle = (chunkX << 4) + 8 * SIDE + 7 * Math.sin(z / 9.0);
            return wet && along > 3 && along < 16 * SIDE - 4 && Math.abs(x - middle) < 2;
        }

        @Override
        public String toString() {
            return grove + " at chunk " + chunkX + ", " + chunkZ;
        }
    }

    private GielinorGroveTests() {
    }

    static void sameInAnyOrder(QaContext q) {
        for (Field field : FIELDS) {
            // The clock goes on without a test that works for ten seconds and lets no tick pass.
            q.ticks(1);
            Holder<Biome> before = q.server(() -> q.level().getBiome(new BlockPos(field.chunkX() << 4, FLOOR, field.chunkZ() << 4)));
            try {
                if (field.cold()) {
                    q.server(() -> climate(q.level(), field, iceLands(q.level())));
                }
                compare(q, field);
            } finally {
                q.server(() -> climate(q.level(), field, before));
                q.server(() -> lay(q.level(), field, Blocks.AIR));
            }
        }
    }

    private static void compare(QaContext q, Field field) {
        List<ConfiguredFeature<?, ?>> grove = q.server(() -> together(q.level(), field.grove()));
        Map<BlockPos, BlockState> first = q.server(() -> grown(q.level(), field, grove, 0, 1));
        // Backwards, and in leaps from somewhere in the middle.
        for (int[] order : new int[][] {{inner() - 1, -1}, {5, 7}}) {
            Map<BlockPos, BlockState> other = q.server(() -> grown(q.level(), field, grove, order[0], order[1]));
            Set<BlockPos> differ = new HashSet<>(first.keySet());
            differ.addAll(other.keySet());
            differ.removeIf(pos -> first.getOrDefault(pos, Blocks.AIR.defaultBlockState())
                    .equals(other.getOrDefault(pos, Blocks.AIR.defaultBlockState())));
            QaContext.check(differ.isEmpty(), differ.size() + " of " + first.size() + " blocks of " + field
                    + " depend on the order of the chunks: " + differ.stream().limit(5)
                    .map(pos -> pos.toShortString() + " " + first.get(pos) + " or " + other.get(pos)).toList());
        }
        q.server(() -> sound(q.level(), field.grove(), first));
        if (field.grove().equals(JUNGLE)) {
            q.server(() -> thick(q.level(), field, first));
        } else if (field.grove().equals("morytania_forest")) {
            slim(first);
        }
        q.note(field.grove() + ": " + first.size() + " blocks");
    }

    private static int inner() {
        return (SIDE - 2) * (SIDE - 2);
    }

    private static Holder<Biome> iceLands(ServerLevel level) {
        return level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(GielinorBiome.FREMENNIK_ICELANDS.key());
    }

    /** Gives a field another biome. */
    private static void climate(ServerLevel level, Field field, Holder<Biome> biome) {
        for (int i = 0; i < SIDE * SIDE; i++) {
            level.getChunk(field.chunkX() + i % SIDE, field.chunkZ() + i / SIDE)
                    .fillBiomesFromNoise((x, y, z, sampler) -> biome, level.getChunkSource().randomState().sampler());
        }
    }

    private static ConfiguredFeature<?, ?> feature(ServerLevel level, String namespace, String name) {
        return level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(QaCompat.key(Registries.CONFIGURED_FEATURE, namespace, name)).value();
    }

    /** All groves of a region, in the order in which each of its chunks gets them. */
    private static List<ConfiguredFeature<?, ?>> together(ServerLevel level, String name) {
        return name.equals(JUNGLE) ? List.of(anywhere(level, name), anywhere(level, "karamja_undergrowth")) : List.of(anywhere(level, name));
    }

    /** A region's grove from the data files, without the biomes it is bound to and without its clearings. */
    private static ConfiguredFeature<?, ?> anywhere(ServerLevel level, String name) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        ResourceKey<ConfiguredFeature<?, ?>> key = ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id("grove_" + name));
        ConfiguredFeature<?, ?> grove = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(key).value();
        JsonObject json = ConfiguredFeature.DIRECT_CODEC.encodeStart(ops, grove).result().orElseThrow().getAsJsonObject();
        JsonObject config = json.getAsJsonObject("config");
        config.remove("biome");
        config.remove("clearings");
        config.getAsJsonArray("trees").forEach(tree -> tree.getAsJsonObject().remove("beside"));
        // The field lies far below the heights that some trees grow at.
        config.getAsJsonArray("trees").forEach(tree -> tree.getAsJsonObject().remove("from"));
        return ConfiguredFeature.DIRECT_CODEC.parse(ops, json).result().orElseThrow();
    }

    /** Lets it grow in each chunk of the field, from one of them on in steps of so many, and returns all that is there. */
    private static Map<BlockPos, BlockState> grown(ServerLevel level, Field field, List<ConfiguredFeature<?, ?>> groves, int start, int step) {
        lay(level, field, field.ground());
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        List<ConfiguredFeature<?, ?>> after = !field.cold() ? List.of()
                : List.of(feature(level, "minecraft", "freeze_top_layer"), feature(level, WildycraftMod.MOD_ID, "snow_drift"));
        for (int i = 0; i < inner(); i++) {
            int chunk = Math.floorMod(start + i * step, inner());
            BlockPos corner = new BlockPos((field.chunkX() + 1 + chunk % (SIDE - 2)) << 4, 0, (field.chunkZ() + 1 + chunk / (SIDE - 2)) << 4);
            RandomSource random = RandomSource.create(i);
            groves.forEach(grove -> grove.place(level, generator, random, corner));
            after.forEach(snow -> snow.place(level, generator, RandomSource.create(1), corner));
        }
        Map<BlockPos, BlockState> found = new HashMap<>();
        for (BlockPos pos : field.blocks(FLOOR - 3, TOP)) {
            BlockState state = level.getBlockState(pos);
            // The ground too, as it can be snowy and water can freeze.
            if (!state.isAir() && pos.getY() >= height(pos.getX(), pos.getZ())) {
                found.put(pos.immutable(), state);
            }
        }
        return found;
    }

    /** Low waves. */
    private static int height(int x, int z) {
        return FLOOR + (int) Math.round(1.6 * Math.sin(x / 9.0) + 1.2 * Math.cos(z / 7.0));
    }

    private static void lay(ServerLevel level, Field field, Block ground) {
        boolean clear = ground == Blocks.AIR;
        Block under = ground == Blocks.SAND ? Blocks.SANDSTONE : Blocks.DIRT;
        for (BlockPos pos : field.blocks(FLOOR - 6, TOP)) {
            int depth = height(pos.getX(), pos.getZ()) - pos.getY();
            Block top = field.isStream(pos.getX(), pos.getZ()) ? Blocks.WATER : ground;
            Block block = depth < 0 || depth > 2 || clear ? Blocks.AIR : depth == 0 ? top : under;
            if (!level.getBlockState(pos).is(block)) {
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ---- What has grown ----

    /** Nothing gives light, every plant can stay where it is, all leaves live, and the woods are mixed as they should be. */
    private static void sound(ServerLevel level, String name, Map<BlockPos, BlockState> grove) {
        long parts = grove.values().stream().filter(state -> state.is(BlockTags.LOGS) || state.is(Blocks.CACTUS)).count();
        // Next to nothing grows on the volcano and the bare mountains.
        QaContext.check(parts > (List.of("karamja_volcano", "troll_country").contains(name) ? 5 : 20), "only " + parts + " logs and cacti of " + grove.size() + " blocks grow in " + name);
        Map<BlockPos, BlockState> leaves = new HashMap<>();
        Map<BlockPos, Integer> alive = new HashMap<>();
        Map<String, Integer> woods = new HashMap<>();
        grove.forEach((pos, state) -> {
            QaContext.equal(state.getLightEmission(), 0, "light from " + state + " in " + name);
            QaContext.check(state.canSurvive(level, pos), state + " of " + name + " cannot stay at " + pos.toShortString());
            if (state.is(BlockTags.LEAVES)) {
                QaContext.check(!state.getValue(LeavesBlock.PERSISTENT), "leaves of " + name + " never fall");
                leaves.put(pos, state);
            } else if (state.is(BlockTags.LOGS)) {
                alive.put(pos, 0);
                woods.merge(QaContext.id(state).replace("_wood", "_log"), 1, Integer::sum);
            }
        });
        GielinorTreeTests.spread(alive, leaves, LIVING);
        List<BlockPos> dying = new ArrayList<>(leaves.keySet());
        dying.removeAll(alive.keySet());
        QaContext.check(dying.isEmpty(), dying.size() + " leaves of " + name + " are too far from wood: " + dying.stream().limit(5).toList());
        int all = woods.values().stream().mapToInt(Integer::intValue).sum();
        for (Share share : SHARES) {
            int part = share.grove().equals(name) ? 100 * woods.getOrDefault(share.wood(), 0) / Math.max(1, all) : share.least();
            QaContext.check(part >= share.least() && part <= share.most(), part + "% of the wood in " + share.grove() + " is "
                    + share.wood() + ": " + woods);
        }
    }

    /** A jungle is thick with plants of several kinds, and a player still gets through: around them, and never only over them. */
    private static void thick(ServerLevel level, Field field, Map<BlockPos, BlockState> grove) {
        Map<Block, Integer> plants = new HashMap<>();
        grove.values().forEach(state -> plants.merge(state.getBlock(), 1, Integer::sum));
        for (Block plant : List.of(Blocks.BAMBOO, Blocks.VINE, Blocks.FERN, Blocks.LARGE_FERN, Blocks.BIG_DRIPLEAF)) {
            QaContext.check(plants.getOrDefault(plant, 0) >= 20, "only " + plants.get(plant) + " of " + plant + " in " + field);
        }
        QaContext.check(plants.get(Blocks.BAMBOO) < 4 * plants.get(Blocks.VINE) + 2000, "more bamboo than jungle: " + plants);
        int from = 16;
        int to = 16 * (SIDE - 1);
        Map<BlockPos, BlockState> open = new HashMap<>();
        for (int i = 0; i < (to - from) * (to - from); i++) {
            int x = (field.chunkX() << 4) + from + i % (to - from);
            int z = (field.chunkZ() << 4) + from + i / (to - from);
            BlockPos feet = new BlockPos(x, height(x, z) + 1, z);
            if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                open.put(new BlockPos(x, 0, z), Blocks.AIR.defaultBlockState());
            }
        }
        // From the open place closest to the middle, on foot.
        BlockPos middle = new BlockPos((field.chunkX() << 4) + 8 * SIDE, 0, (field.chunkZ() << 4) + 8 * SIDE);
        Map<BlockPos, Integer> reached = new HashMap<>();
        reached.put(open.keySet().stream().min(Comparator.comparingDouble(middle::distSqr)).orElseThrow(), 0);
        GielinorTreeTests.spread(reached, open, Integer.MAX_VALUE);
        int columns = (to - from) * (to - from);
        QaContext.check(open.size() * 100 > columns * 65, "only " + open.size() + " of " + columns + " columns of " + field + " are open");
        QaContext.check(reached.size() * 100 > open.size() * 95, "only " + reached.size() + " of " + open.size() + " open columns of "
                + field + " can be reached on foot");
    }

    /** The dead trees of the Haunted Woods stay apart: nowhere above their roots does wood make up a thick pillar. */
    private static void slim(Map<BlockPos, BlockState> grove) {
        List<BlockPos> thick = grove.keySet().stream().filter(corner -> corner.getY() > FLOOR + 6
                && BlockPos.betweenClosedStream(corner, corner.offset(1, 2, 1))
                .allMatch(pos -> grove.containsKey(pos) && grove.get(pos).is(BlockTags.LOGS))).toList();
        QaContext.check(thick.isEmpty(), "pillars of dead wood at " + thick);
    }

    /** Two magic trees whose cells put them five blocks apart: only one of them grows. */
    static void lonelyTrees(QaContext q) {
        Field field = Field.of("tirannwn", Blocks.GRASS_BLOCK).at(148, -38);
        try {
            q.server(() -> {
                Map<BlockPos, BlockState> grove = grown(q.level(), field, together(q.level(), field.grove()), 0, 1);
                List<BlockPos> magic = grove.keySet().stream()
                        .filter(pos -> QaContext.id(grove.get(pos)).equals("wildycraft:magic_log")).toList();
                QaContext.check(!magic.isEmpty(), "no magic tree grows where there should be one");
                for (BlockPos pos : magic) {
                    QaContext.check(Math.abs(pos.getX() - magic.get(0).getX()) < 9 && Math.abs(pos.getZ() - magic.get(0).getZ()) < 9,
                            "two magic trees grow together at " + pos.toShortString() + " and " + magic.get(0).toShortString());
                }
            });
        } finally {
            q.server(() -> lay(q.level(), field, Blocks.AIR));
        }
    }

    /** A data file cannot ask for more kinds of tree or rocks than a grove can go through quickly. */
    static void boundedLists(QaContext q) {
        q.server(() -> {
            RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, q.level().registryAccess());
            JsonObject json = ConfiguredFeature.DIRECT_CODEC.encodeStart(ops, anywhere(q.level(), "kandarin")).result().orElseThrow()
                    .getAsJsonObject();
            for (String list : List.of("trees", "rocks")) {
                JsonObject longer = JsonParser.parseString(json.toString()).getAsJsonObject();
                JsonArray entries = longer.getAsJsonObject("config").getAsJsonArray(list);
                for (int i = 0; i < 40; i++) {
                    entries.add(entries.get(0));
                }
                QaContext.check(ConfiguredFeature.DIRECT_CODEC.parse(ops, longer).result().isEmpty(), "a grove takes 40 " + list);
            }
        });
    }

    /** Sunflowers stand whole: each half has the other one above or below. */
    static void sunflowers(QaContext q) {
        Field field = Field.of("varlamore", Blocks.GRASS_BLOCK);
        try {
            q.server(() -> {
                ServerLevel level = q.level();
                lay(level, field, field.ground());
                ConfiguredFeature<?, ?> flowers = feature(level, WildycraftMod.MOD_ID, "sunflowers");
                BlockPos middle = new BlockPos((field.chunkX() << 4) + 48, FLOOR, 48);
                for (int i = 0; i < 24; i++) {
                    flowers.place(level, level.getChunkSource().getGenerator(), RandomSource.create(i), middle);
                }
                int halves = 0;
                for (BlockPos pos : field.blocks(FLOOR - 2, FLOOR + 8)) {
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.SUNFLOWER)) {
                        halves++;
                        DoubleBlockHalf half = state.getValue(DoublePlantBlock.HALF);
                        BlockState other = level.getBlockState(half == DoubleBlockHalf.LOWER ? pos.above() : pos.below());
                        QaContext.check(other.is(Blocks.SUNFLOWER) && other.getValue(DoublePlantBlock.HALF) != half
                                && state.canSurvive(level, pos), "half a sunflower at " + pos.toShortString());
                    }
                }
                QaContext.check(halves > 10, halves + " halves of sunflowers");
            });
        } finally {
            q.server(() -> lay(q.level(), field, Blocks.AIR));
        }
    }
}
