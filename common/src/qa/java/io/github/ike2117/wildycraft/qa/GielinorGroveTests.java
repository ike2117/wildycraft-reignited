package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
    private static final int TOP = FLOOR + 38;
    /** The width of the part of a field that has all its trees. */
    private static final int WALK = 16 * (SIDE - 2);
    private static final int LIVING = LeavesBlock.DECAY_DISTANCE - 1;
    private static final String JUNGLE = "karamja_jungle";
    /** Every region's grove on the ground it stands on. The rest are places where two things once met in the wrong way, in worlds with the seed 42. */
    private static final List<Field> FIELDS = List.of(Field.of("kandarin", Blocks.GRASS_BLOCK).withStream(),
            Field.of("tirannwn", Blocks.GRASS_BLOCK), Field.of("morytania_swamp", Blocks.MUD).withStream(),
            Field.of("morytania_forest", Blocks.GRASS_BLOCK), Field.of("kharidian_desert", Blocks.SAND),
            Field.of("kharidian_oasis", Blocks.GRASS_BLOCK), Field.of("karamja_jungle", Blocks.GRASS_BLOCK),
            Field.of("karamja_volcano", Blocks.BASALT), Field.of("fremennik", Blocks.SNOW_BLOCK).inIceLands(),
            Field.of("fremennik_peaks", Blocks.SNOW_BLOCK).inIceLands(),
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

    static void sameInAnyOrder(QaServerContext q) {
        crowded(q);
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

    /**
     * A jungle of nothing but palms, bushes and bamboo, as close as they can be. Everywhere in it a bush takes out bamboo that
     * a vine of a palm runs into, which is rare elsewhere.
     */
    private static void crowded(QaServerContext q) {
        Field field = Field.of(JUNGLE, Blocks.GRASS_BLOCK).at(40, 20);
        try {
            Map<BlockPos, BlockState> found = inAnyOrder(q, field, q.server(() ->
                    List.of(crowd(q.level(), "karamja_undergrowth", "jungle_bush"), crowd(q.level(), JUNGLE, "jungle_palm"))));
            for (Block part : List.of(Blocks.BAMBOO, Blocks.VINE, Blocks.JUNGLE_LEAVES)) {
                QaServerContext.check(found.values().stream().filter(state -> state.is(part)).count() > 100, "too little of " + part + " in a crowded jungle");
            }
        } finally {
            q.server(() -> lay(q.level(), field, Blocks.AIR));
        }
    }

    /** A grove of only one kind of tree, with only the first kind of its rocks and plants. */
    private static ConfiguredFeature<?, ?> crowd(ServerLevel level, String name, String only) {
        JsonObject json = json(level, name);
        JsonObject config = json.getAsJsonObject("config");
        config.addProperty("cell", 5);
        config.addProperty("chance", 100);
        config.addProperty("bare", 0);
        JsonArray trees = new JsonArray();
        config.getAsJsonArray("trees").forEach(tree -> {
            if (tree.getAsJsonObject().get("tree").getAsString().equals(only)) {
                trees.add(tree);
            }
        });
        config.add("trees", trees);
        JsonArray rocks = config.getAsJsonArray("rocks");
        while (rocks.size() > 1) {
            rocks.remove(rocks.size() - 1);
        }
        rocks.forEach(kind -> {
            kind.getAsJsonObject().addProperty("cell", 8);
            kind.getAsJsonObject().addProperty("chance", 100);
        });
        return parse(level, json);
    }

    private static void compare(QaServerContext q, Field field) {
        Map<BlockPos, BlockState> first = inAnyOrder(q, field, q.server(() -> together(q.level(), field.grove())));
        q.server(() -> sound(q.level(), field.grove(), first));
        if (field.grove().equals(JUNGLE)) {
            q.server(() -> thick(q.level(), field, first));
        } else if (field.grove().equals("morytania_forest")) {
            slim(first);
        }
        if (field.grove().startsWith("morytania")) {
            q.server(() -> walk(q.level(), field));
        }
        q.note(field.grove() + ": " + first.size() + " blocks");
    }

    /** Lets groves grow in chunks that are finished in several orders, and returns what is there each time. */
    private static Map<BlockPos, BlockState> inAnyOrder(QaServerContext q, Field field, List<ConfiguredFeature<?, ?>> grove) {
        Map<BlockPos, BlockState> first = q.server(() -> grown(q.level(), field, grove, 0, 1));
        // Backwards, and in leaps from somewhere in the middle.
        for (int[] order : new int[][] {{inner() - 1, -1}, {5, 7}}) {
            Map<BlockPos, BlockState> other = q.server(() -> grown(q.level(), field, grove, order[0], order[1]));
            Set<BlockPos> differ = new HashSet<>(first.keySet());
            differ.addAll(other.keySet());
            differ.removeIf(pos -> first.getOrDefault(pos, Blocks.AIR.defaultBlockState())
                    .equals(other.getOrDefault(pos, Blocks.AIR.defaultBlockState())));
            QaServerContext.check(differ.isEmpty(), differ.size() + " of " + first.size() + " blocks of " + field
                    + " depend on the order of the chunks: " + differ.stream().limit(5)
                    .map(pos -> pos.toShortString() + " " + first.get(pos) + " or " + other.get(pos)).toList());
        }
        return first;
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
                .getOrThrow(QaServerCompat.key(Registries.CONFIGURED_FEATURE, namespace, name)).value();
    }

    /** All groves of a region, in the order in which each of its chunks gets them. */
    private static List<ConfiguredFeature<?, ?>> together(ServerLevel level, String name) {
        return name.equals(JUNGLE) ? List.of(anywhere(level, "karamja_undergrowth"), anywhere(level, name)) : List.of(anywhere(level, name));
    }

    /** A region's grove from the data files, without the biomes it is bound to and without its clearings. */
    private static ConfiguredFeature<?, ?> anywhere(ServerLevel level, String name) {
        return parse(level, json(level, name));
    }

    private static ConfiguredFeature<?, ?> parse(ServerLevel level, JsonObject json) {
        return ConfiguredFeature.DIRECT_CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, level.registryAccess()), json).result().orElseThrow();
    }

    private static JsonObject json(ServerLevel level, String name) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        ResourceKey<ConfiguredFeature<?, ?>> key = ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id("grove_" + name));
        ConfiguredFeature<?, ?> grove = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(key).value();
        JsonObject json = ConfiguredFeature.DIRECT_CODEC.encodeStart(ops, grove).result().orElseThrow().getAsJsonObject();
        JsonObject config = json.getAsJsonObject("config");
        config.remove("biome");
        config.remove("clearings");
        config.getAsJsonArray("trees").forEach(tree -> tree.getAsJsonObject().remove("beside"));
        // The field lies far below the heights that some trees and rocks are found at.
        for (String list : List.of("trees", "rocks")) {
            config.getAsJsonArray(list).forEach(entry -> entry.getAsJsonObject().remove("from"));
        }
        return json;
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
        QaServerContext.check(parts > (List.of("karamja_volcano", "troll_country").contains(name) ? 5 : 20), "only " + parts + " logs and cacti of " + grove.size() + " blocks grow in " + name);
        Map<BlockPos, BlockState> leaves = new HashMap<>();
        Map<BlockPos, Integer> alive = new HashMap<>();
        Map<String, Integer> woods = new HashMap<>();
        grove.forEach((pos, state) -> {
            QaServerContext.equal(state.getLightEmission(), 0, "light from " + state + " in " + name);
            QaServerContext.check(state.canSurvive(level, pos), state + " of " + name + " cannot stay at " + pos.toShortString());
            if (state.is(BlockTags.LEAVES)) {
                QaServerContext.check(!state.getValue(LeavesBlock.PERSISTENT), "leaves of " + name + " never fall");
                leaves.put(pos, state);
            } else if (state.is(BlockTags.LOGS)) {
                alive.put(pos, 0);
                woods.merge(QaServerContext.id(state).replace("_wood", "_log"), 1, Integer::sum);
            }
        });
        GielinorTreeTests.spread(alive, leaves, LIVING);
        List<BlockPos> dying = new ArrayList<>(leaves.keySet());
        dying.removeAll(alive.keySet());
        QaServerContext.check(dying.isEmpty(), dying.size() + " leaves of " + name + " are too far from wood: " + dying.stream().limit(5).toList());
        int all = woods.values().stream().mapToInt(Integer::intValue).sum();
        for (Share share : SHARES) {
            int part = share.grove().equals(name) ? 100 * woods.getOrDefault(share.wood(), 0) / Math.max(1, all) : share.least();
            QaServerContext.check(part >= share.least() && part <= share.most(), part + "% of the wood in " + share.grove() + " is "
                    + share.wood() + ": " + woods);
        }
    }

    /** A jungle is thick with plants of several kinds, and a player still gets through: around them, and never only over them. */
    private static void thick(ServerLevel level, Field field, Map<BlockPos, BlockState> grove) {
        Map<Block, Integer> plants = new HashMap<>();
        grove.values().forEach(state -> plants.merge(state.getBlock(), 1, Integer::sum));
        for (Block plant : List.of(Blocks.BAMBOO, Blocks.VINE, Blocks.FERN, Blocks.LARGE_FERN, Blocks.BIG_DRIPLEAF)) {
            QaServerContext.check(plants.getOrDefault(plant, 0) >= 20, "only " + plants.get(plant) + " of " + plant + " in " + field);
        }
        QaServerContext.check(plants.get(Blocks.BAMBOO) < 4 * plants.get(Blocks.VINE) + 2000, "more bamboo than jungle: " + plants);
        walk(level, field);
    }

    /** A player gets through a field and to nearly every place in it. */
    private static void walk(ServerLevel level, Field field) {
        Map<BlockPos, Integer> feet = new HashMap<>();
        for (int i = 0; i < WALK * WALK; i++) {
            BlockPos column = new BlockPos((field.chunkX() << 4) + 16 + i % WALK, 0, (field.chunkZ() << 4) + 16 + i / WALK);
            int y = height(column.getX(), column.getZ()) + 1;
            if (canStand(level, column.atY(y))) {
                feet.put(column, y);
            }
        }
        int columns = WALK * WALK;
        QaServerContext.check(feet.size() * 100 > columns * 60, "one can stand on only " + feet.size() + " of " + columns + " columns of " + field);
        cross(level, field, feet, Direction.SOUTH);
        if (!field.wet()) {
            // Otherwise the stream is in the way.
            cross(level, field, feet, Direction.EAST);
        }
    }

    /** Whether a player has ground under the feet, not a plant or water, and room above it. */
    private static boolean canStand(ServerLevel level, BlockPos feet) {
        BlockPos ground = feet.below();
        BlockState footing = level.getBlockState(ground);
        return GroundBlocks.isEarth(footing) && footing.isFaceSturdy(level, ground, Direction.UP) && isOpen(level, feet) && isOpen(level, feet.above());
    }

    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    /** Walks from one whole side of a field towards the other, and along the way to nearly every place where one can stand. */
    private static void cross(ServerLevel level, Field field, Map<BlockPos, Integer> feet, Direction towards) {
        int start = towards == Direction.SOUTH ? field.chunkZ() : field.chunkX();
        int near = (start << 4) + 16;
        int far = near + WALK - 1;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(feet.keySet().stream().filter(pos -> pos.get(towards.getAxis()) == near).toList());
        Set<BlockPos> reached = new HashSet<>(queue);
        // Every column is added once at most.
        for (int i = 0; i < feet.size() && !queue.isEmpty(); i++) {
            BlockPos from = queue.remove();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos to = from.relative(side);
                if (feet.containsKey(to) && canStep(level, from.atY(feet.get(from)), to.atY(feet.get(to))) && reached.add(to)) {
                    queue.add(to);
                }
            }
        }
        QaServerContext.check(reached.stream().anyMatch(pos -> pos.get(towards.getAxis()) == far), "no way " + towards + " through " + field);
        QaServerContext.check(reached.size() * 100 > feet.size() * 95, "only " + reached.size() + " of " + feet.size() + " places in " + field
                + " can be reached on foot on the way " + towards);
    }

    /** One block up with a jump, for which there has to be room, or down. */
    private static boolean canStep(ServerLevel level, BlockPos from, BlockPos to) {
        int rise = to.getY() - from.getY();
        return rise == 0 || rise == 1 && isOpen(level, from.above(2)) || rise == -1 && isOpen(level, to.above(2));
    }

    /** The dead trees of the Haunted Woods stay apart: nowhere above their roots does wood make up a thick pillar. */
    private static void slim(Map<BlockPos, BlockState> grove) {
        List<BlockPos> thick = grove.keySet().stream().filter(corner -> corner.getY() > FLOOR + 6
                && BlockPos.betweenClosedStream(corner, corner.offset(1, 2, 1))
                .allMatch(pos -> grove.containsKey(pos) && grove.get(pos).is(BlockTags.LOGS))).toList();
        QaServerContext.check(thick.isEmpty(), "pillars of dead wood at " + thick);
    }

    /** Two magic trees whose cells put them five blocks apart: only one of them grows. */
    static void lonelyTrees(QaServerContext q) {
        Field field = Field.of("tirannwn", Blocks.GRASS_BLOCK).at(193, 315);
        try {
            q.server(() -> {
                Map<BlockPos, BlockState> grove = grown(q.level(), field, together(q.level(), field.grove()), 0, 1);
                List<BlockPos> magic = grove.keySet().stream()
                        .filter(pos -> QaServerContext.id(grove.get(pos)).equals("wildycraft:magic_log")).toList();
                QaServerContext.check(!magic.isEmpty(), "no magic tree grows where there should be one");
                for (BlockPos pos : magic) {
                    QaServerContext.check(Math.abs(pos.getX() - magic.get(0).getX()) < 9 && Math.abs(pos.getZ() - magic.get(0).getZ()) < 9,
                            "two magic trees grow together at " + pos.toShortString() + " and " + magic.get(0).toShortString());
                }
            });
        } finally {
            q.server(() -> lay(q.level(), field, Blocks.AIR));
        }
    }

    /** A data file cannot ask for more kinds of tree or rocks than a grove can go through quickly. */
    static void boundedLists(QaServerContext q) {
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
                QaServerContext.check(ConfiguredFeature.DIRECT_CODEC.parse(ops, longer).result().isEmpty(), "a grove takes 40 " + list);
            }
        });
    }

    /** Sunflowers stand whole: each half has the other one above or below. */
    static void sunflowers(QaServerContext q) {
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
                        QaServerContext.check(other.is(Blocks.SUNFLOWER) && other.getValue(DoublePlantBlock.HALF) != half
                                && state.canSurvive(level, pos), "half a sunflower at " + pos.toShortString());
                    }
                }
                QaServerContext.check(halves > 10, halves + " halves of sunflowers");
            });
        } finally {
            q.server(() -> lay(q.level(), field, Blocks.AIR));
        }
    }
}
