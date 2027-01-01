package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import io.github.ike2117.wildycraft.world.feature.TrollRock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;

/** Rules that Gielinor's ground and data files keep. Each one was broken once. */
final class GielinorGroundTests {
    private static final int DROP = 20;
    private static final int DESERT_CHUNKS = 4;
    /** What falls, and what it turns to over a lake. */
    private static final Map<Block, Block> LOOSE = Map.of(Blocks.SAND, Blocks.SANDSTONE, Blocks.RED_SAND, Blocks.RED_SANDSTONE, Blocks.GRAVEL, Blocks.STONE);
    /** So many lakes of each kind are made for each of them. */
    private static final int LAKES = 8;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** The square around the origin that caves and lakes leave alone, and the depth to which caves do. */
    private static final int ARRIVAL = 8;
    private static final int ARRIVAL_DEPTH = 50;
    private static final int LINE = 6000;
    private static final int LINES = 120;
    private static final int LINE_Y = 100;
    private static final int RAYS = 12;
    private static final int RAY = 5500;
    /** Where the Misthalin around the origin ends and the noise alone decides, in worlds of how many seeds and in how many directions from each. */
    private static final int EDGE_FROM = 300;
    private static final int EDGE_TO = 1700;
    private static final int EDGE_SEEDS = 10;
    private static final int EDGE_RAYS = 24;
    private static final String CINDER = "forinthry_cinder";
    /** The size of the land in the valley and the mushroom forest of Fossil Island that is looked at. */
    private static final int ISLAND = 700;
    private static final int BEACH = 66;
    private static final Set<GielinorBiome> MOUNDED = Set.of(GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_VALLEY);
    /** A mound ends within so many blocks of its top, and is so many blocks higher than all of the ground there. */
    private static final int MOUND = 12;
    /** Blocks between two places where the ground is looked at. */
    private static final int GRID = 4;
    private static final int PARTS = 8;
    private static final double LOWEST_MOUND = 1.5;
    private static final double HIGHEST_MOUND = 8;
    private static final int TROLL_CHUNKS = 6;
    /** Chunks between two places in Troll Country, and how many of them there are at most along each side of a square. */
    private static final int APART = 9;
    private static final int PLACES = 25;
    /** How many walls to look at, and how many of those that are only steep below powder snow. */
    private static final int ENOUGH_WALLS = 200;
    private static final int ENOUGH_SNOWY = 20;
    private static final int WET = Integer.MIN_VALUE;
    private static final List<GielinorBiome> MOUNTAINS =
            List.of(GielinorBiome.TROLL_COUNTRY, GielinorBiome.FREMENNIK_PEAKS, GielinorBiome.KARAMJA_VOLCANO,
                    GielinorBiome.WILDERNESS_VOLCANIC);
    private static final double FEWEST_EMERALDS = 3;
    private static final double MOST_EMERALDS = 30;
    private static final double STRAY_EMERALDS = 0.3;
    private static final int EMERALDS_HIGH = 64;
    /** No ground is higher. */
    private static final int HIGHEST = 359;
    private static final Set<Block> BANDS = Set.of(Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.DRIPSTONE_BLOCK);
    /**
     * All features of Gielinor in the order in which the game counts them, one line for each step of decoration, with a hyphen for
     * an empty one. A feature's place in its line is part of its seed, so one that moves grows elsewhere in every world and every
     * land that has it. New ones belong at the end of a line, or in one of their own.
     */
    private static final String SEEDS = """
            troll_rock
            crater_lava lava_river lake_water lake_lava lake_lava_high lake_lava_volcanic lake_lava_wilderness lava_crack
            minecraft:amethyst_geode
            minecraft:fossil_upper monster_room
            war_craters basalt_columns warzone
            ore_emerald
            ore_dirt ore_gravel ore_coal ore_iron ore_gold ore_redstone ore_diamond ore_lapis ore_copper ore_gold_rich \
            ore_coal_rich ore_iron_rich ore_mithril_rich ore_mithril ore_adamantite_rich ore_runite_rich ore_adamantite ore_runite \
            minecraft:disk_sand minecraft:disk_clay minecraft:disk_gravel
            grove_karamja_undergrowth
            spring_water spring_lava grove_fremennik_peaks
            grove_beach fossil_island fossil_toadstools grove_varlamore flowers_varlamore sunflowers minecraft:patch_tall_grass \
            minecraft:patch_grass_savanna minecraft:glow_lichen grove_tirannwn flowers_tirannwn grove_troll_country \
            grove_fremennik flowers_fremennik minecraft:patch_grass_taiga_2 minecraft:patch_berry_common grove_karamja_volcano \
            grove_karamja_jungle flowers_karamja grove_kharidian_oasis flowers_oasis grove_kharidian_desert \
            minecraft:patch_dead_bush_2 minecraft:patch_sugar_cane_desert grove_morytania_forest grove_morytania_swamp \
            trees_wilderness_volcanic trees_wilderness grove_kandarin flax_kandarin flowers_kandarin trees_misthalin_woods \
            trees_misthalin_plains willows shrubs flowers_misthalin minecraft:patch_large_fern minecraft:patch_grass_jungle \
            minecraft:patch_grass_normal minecraft:patch_dead_bush minecraft:brown_mushroom_taiga minecraft:patch_pumpkin \
            minecraft:patch_waterlily minecraft:brown_mushroom_swamp minecraft:patch_sugar_cane_swamp minecraft:seagrass_swamp \
            minecraft:patch_tall_grass_2 minecraft:patch_grass_forest minecraft:patch_grass_plain minecraft:brown_mushroom_normal \
            minecraft:red_mushroom_normal minecraft:patch_sugar_cane minecraft:seagrass_normal minecraft:kelp_cold \
            minecraft:patch_melon minecraft:seagrass_river minecraft:patch_berry_rare
            minecraft:freeze_top_layer snow_drift lilies_oasis footpath
            """;

    private GielinorGroundTests() {
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, WildycraftMod.id(name));
    }

    /** A lake that starts in the air sinks to the ground. 1.20.1 has no tag for air, and a rule that used it did nothing. */
    static void lakesSink(QaServerContext q) {
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            PlacementContext context = new PlacementContext(level, level.getChunkSource().getGenerator(), Optional.empty());
            level.getChunk(0, 0);
            int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE, 2, 2) - 1;
            HolderLookup.RegistryLookup<PlacedFeature> features = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
            for (String lake : List.of("lake_water", "lake_lava", "lake_lava_high")) {
                List<BlockPos> found = features.getOrThrow(placed(lake)).value().placement().stream()
                        .filter(EnvironmentScanPlacement.class::isInstance)
                        .flatMap(scan -> scan.getPositions(context, RandomSource.create(1), new BlockPos(2, ground + DROP, 2)))
                        .toList();
                QaServerContext.equal(found, List.of(new BlockPos(2, ground, 2)), "where " + lake + " lands from " + DROP + " blocks up");
            }
        });
    }

    /** The volcano's biome may be in a dimension without the volcano. Its lava used to crash the generation of chunks there. */
    static void craterElsewhere(QaServerContext q) {
        q.server(() -> {
            ServerLevel overworld = q.level();
            BlockPos pos = new BlockPos(0, 100, 0);
            overworld.getChunk(pos);
            boolean placed = overworld.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                    .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id("crater_lava"))).value()
                    .place(overworld, overworld.getChunkSource().getGenerator(), RandomSource.create(1), pos);
            QaServerContext.check(!placed, "there is lava from a volcano of Gielinor in the overworld");
        });
    }

    /** A data pack may put biomes of vanilla and Gielinor into one dimension, if they agree on the order of features. */
    static void mixedBiomes(QaServerContext q) {
        int count = q.server(() -> {
            List<Holder.Reference<Biome>> biomes = GielinorMap.level(q).registryAccess().lookupOrThrow(Registries.BIOME)
                    .listElements().toList();
            // Throws if two biomes want the same two features in opposite orders.
            FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true);
            return biomes.size();
        });
        QaServerContext.check(count > GielinorBiome.ALL.size() + 50, "only " + count + " biomes");
    }

    /** Worlds from before Fossil Island had its parts have a list of biomes in them, without two of today's. They still open. */
    static void oldWorlds(QaServerContext q) {
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
            String old = "{\"type\":\"wildycraft:gielinor\",\"biomes\":[\"wildycraft:misthalin_plains\",\"wildycraft:misthalin_woods\"]}";
            BiomeSource source = BiomeSource.CODEC.parse(ops, JsonParser.parseString(old)).result().orElseThrow();
            QaServerContext.equal(source.possibleBiomes().size(), GielinorBiome.ALL.size(), "biomes of Gielinor in an old world");
        });
    }

    /** A new feature for one land does not change where trees, ruins and flowers are in the others. */
    static void steadySeeds(QaServerContext q) {
        List<String> found = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            Map<PlacedFeature, String> names = new IdentityHashMap<>();
            level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE).listElements()
                    .forEach(feature -> names.put(feature.value(), QaServerCompat.path(feature.key())));
            // The same call as in the game's ChunkGenerator.
            List<Holder<Biome>> biomes = List.copyOf(level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes());
            return FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true).stream()
                    .map(step -> step.features().stream().map(names::get).collect(Collectors.joining(" "))).toList();
        });
        List<String> expected = SEEDS.lines().map(line -> line.equals("-") ? "" : line.replace("minecraft:", "")).toList();
        QaServerContext.equal(found.size(), expected.size(), "steps of decoration");
        for (int step = 0; step < expected.size(); step++) {
            QaServerContext.equal(found.get(step), expected.get(step), "features and their seeds in step " + step);
        }
    }

    /**
     * As in vanilla, emeralds are in the mountains only, more of them the higher the ground. A chunk of Troll Country has about
     * as many as one of vanilla's mountains.
     */
    static void emeralds(QaServerContext q) {
        q.server(() -> GielinorMap.level(q).registryAccess().lookupOrThrow(Registries.BIOME).listElements()
                .filter(biome -> biome.key().toString().contains(WildycraftMod.MOD_ID + ":")).forEach(biome -> {
                    boolean has = biome.value().getGenerationSettings().features().stream().flatMap(step -> step.stream())
                            .anyMatch(feature -> feature.is(ResourceKey.create(Registries.PLACED_FEATURE, WildycraftMod.id("ore_emerald"))));
                    QaServerContext.equal(has, MOUNTAINS.stream().anyMatch(land -> biome.is(land.key())), "emeralds in " + biome.key());
                }));
        GielinorMap map = GielinorMap.known(q);
        for (GielinorBiome biome : MOUNTAINS) {
            Emeralds found = emeraldsIn(q, biome, map.inside(biome));
            q.note(biome.path() + ": " + found);
            QaServerContext.check(found.perChunk() >= FEWEST_EMERALDS && found.perChunk() <= MOST_EMERALDS, biome.path() + " has " + found);
            // The middle of the Fremennik's is a pass, so there is little high ground around it, and its walls are deepslate, not stone.
            double richer = biome == GielinorBiome.FREMENNIK_PEAKS ? 1.2 : 1.5;
            QaServerContext.check(found.high() > richer * found.low(), "no more emeralds higher up in " + biome.path() + ": " + found);
        }
        for (GielinorBiome biome : List.of(GielinorBiome.MISTHALIN_PLAINS, GielinorBiome.WILDERNESS, GielinorBiome.FREMENNIK_ICELANDS)) {
            // One may lie in a vein that reaches in from the land beside it.
            QaServerContext.check(emeraldsIn(q, biome, map.inside(biome)).perChunk() < STRAY_EMERALDS, "emeralds in " + biome.path());
        }
    }

    /** Emeralds for each 256 columns of a biome, and for each million blocks of the lower and the higher ground. */
    private record Emeralds(double perChunk, double low, double high) {
    }

    private static Emeralds emeraldsIn(QaServerContext q, GielinorBiome biome, GielinorMap.Spot spot) {
        int[] ores = new int[2];
        long[] ground = new long[2];
        int[] columns = new int[1];
        for (int i = 0; i < 25; i++) {
            int chunkX = (spot.x() >> 4) + i % 5 - 2;
            int chunkZ = (spot.z() >> 4) + i / 5 - 2;
            q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                level.getChunk(chunkX, chunkZ);
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                for (int column = 0; column < 256; column++) {
                    if (!level.getBiome(pos.set((chunkX << 4) + column % 16, 1, (chunkZ << 4) + column / 16)).is(biome.key())) {
                        continue;
                    }
                    columns[0]++;
                    for (int y = 1; y <= HIGHEST; y++) {
                        BlockState state = level.getBlockState(pos.setY(y));
                        int half = y < EMERALDS_HIGH ? 0 : 1;
                        ores[half] += state.is(Blocks.EMERALD_ORE) ? 1 : 0;
                        ground[half] += state.isAir() ? 0 : 1;
                    }
                }
            });
        }
        return new Emeralds(256.0 * (ores[0] + ores[1]) / columns[0], 1e6 * ores[0] / Math.max(1, ground[0]), 1e6 * ores[1] / Math.max(1, ground[1]));
    }

    /** Cinder is what most of the Wilderness is made of, and no other land. A pickaxe gets it whole, with or without Silk Touch. */
    static void cinder(QaServerContext q) {
        q.server(() -> {
            BlockState cinder = QaItems.block(CINDER).defaultBlockState();
            ItemStack pickaxe = QaItems.stack("rune_pickaxe");
            QaServerContext.check(pickaxe.isCorrectToolForDrops(cinder), "a pickaxe is no tool for cinder");
            QaServerContext.check(cinder.requiresCorrectToolForDrops(), "cinder needs no tool");
            ItemStack silk = QaItems.enchant(q, QaItems.stack("rune_pickaxe"), Enchantments.SILK_TOUCH, 1);
            for (ItemStack tool : List.of(pickaxe, silk)) {
                List<String> dropped = Block.getDrops(cinder, q.level(), BlockPos.ZERO, null, null, tool).stream()
                        .map(QaItems::label).toList();
                QaServerContext.equal(dropped, List.of("1 wildycraft:" + CINDER), "drops of cinder");
            }
            BlockPos air = new BlockPos(0, 200, 0);
            q.level().setBlock(air.below(), cinder, Block.UPDATE_CLIENTS);
            boolean grows = Blocks.DEAD_BUSH.defaultBlockState().canSurvive(q.level(), air);
            q.level().setBlock(air.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            QaServerContext.check(grows, "a dead bush cannot stand on cinder");
        });
        GielinorMap map = GielinorMap.known(q);
        GielinorMap.Spot desolate = map.inside(GielinorBiome.WILDERNESS);
        int wilderness = q.server(() -> cinderAround(q, desolate.x(), desolate.z()));
        QaServerContext.check(wilderness > 40, "only " + wilderness + " of 100 columns in the Wilderness are cinder");
        for (GielinorMap.Spot spot : List.of(map.inside(GielinorBiome.MISTHALIN_PLAINS), map.inside(GielinorBiome.FOSSIL_VALLEY))) {
            QaServerContext.equal(q.server(() -> cinderAround(q, spot.x(), spot.z())), 0, "cinder around " + spot);
        }
        q.note(wilderness + " of 100 columns in the Wilderness are cinder");
    }

    /** How many of 100 columns in 5 by 5 chunks have cinder on top. */
    private static int cinderAround(QaServerContext q, int x, int z) {
        ServerLevel level = GielinorMap.level(q);
        Block cinder = QaItems.block(CINDER);
        int count = 0;
        for (int i = 0; i < 25; i++) {
            int minX = (x >> 4) + i % 5 - 2 << 4;
            int minZ = (z >> 4) + i / 5 - 2 << 4;
            level.getChunk(minX >> 4, minZ >> 4);
            for (int column = 0; column < 256; column++) {
                int blockX = minX + (column & 15);
                int blockZ = minZ + (column >> 4);
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, blockX, blockZ) - 1;
                count += level.getBlockState(new BlockPos(blockX, top, blockZ)).is(cinder) ? 1 : 0;
            }
        }
        return count * 100 / (25 * 256);
    }

    /** Fossil Island has many small mounds behind its beaches, and none of them is a hill. */
    static void mounds(QaServerContext q) {
        Climate.Sampler sampler = q.server(() -> GielinorMap.level(q).getChunkSource().randomState().sampler());
        GielinorMap.Spot corner = island(q);
        double[][] heights = heights(q, corner, sampler);
        List<Double> found = new ArrayList<>();
        for (int x = corner.x(); x < corner.x() + ISLAND; x += GRID) {
            for (int z = corner.z(); z < corner.z() + ISLAND; z += GRID) {
                double top = height(heights, x - corner.x(), z - corner.z());
                double rise = rise(x - corner.x(), z - corner.z(), top, heights);
                if (rise > LOWEST_MOUND && top > BEACH && MOUNDED.contains(GielinorMap.biome(x, z, sampler))) {
                    QaServerContext.check(rise < HIGHEST_MOUND, "a mound of " + rise + " blocks at " + x + ", " + z);
                    found.add(rise);
                }
            }
        }
        double highest = found.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        q.note(String.format(Locale.ROOT, "%d places on top of mounds, the highest %.1f blocks above all around it", found.size(), highest));
        QaServerContext.check(found.size() > 60, "only " + found.size() + " places on top of mounds");
    }

    /** The slopes of Troll Country are stairs of steep walls and ledges, and the walls show level bands of several rocks. */
    static void trollRock(QaServerContext q) {
        GielinorMap.Spot corner = trolls(q);
        bandsFirst(q, corner);
        int side = 16 * TROLL_CHUNKS;
        int[] heights = new int[side * side];
        BlockState[] tops = new BlockState[side * side];
        for (int i = 0; i < TROLL_CHUNKS * TROLL_CHUNKS; i++) {
            int chunk = i;
            q.server(() -> survey(GielinorMap.level(q), corner, chunk % TROLL_CHUNKS, chunk / TROLL_CHUNKS, heights, tops));
        }
        Map<Block, Integer> rocks = new HashMap<>();
        int[] counts = new int[4];
        for (int i = side + 1; i < side * (side - 1) - 1; i++) {
            int drop = heights[i] - Math.min(Math.min(heights[i - 1], heights[i + 1]), Math.min(heights[i - side], heights[i + side]));
            boolean edge = i % side == 0 || i % side == side - 1;
            counts[0] += !edge && drop == 0 ? 1 : 0;
            if (edge || drop < 2 || !BANDS.contains(tops[i].getBlock())) {
                counts[1] += !edge && drop > 1 ? 1 : 0;
                continue;
            }
            counts[1]++;
            rocks.merge(tops[i].getBlock(), 1, Integer::sum);
            if (heights[i + 1] == heights[i] && BANDS.contains(tops[i + 1].getBlock())) {
                counts[2]++;
                counts[3] += tops[i].is(tops[i + 1].getBlock()) ? 1 : 0;
            }
        }
        int bare = rocks.values().stream().mapToInt(Integer::intValue).sum();
        q.note(counts[0] + " level columns, " + counts[1] + " steep ones, " + bare + " of bare rock: " + rocks + "; " + counts[3] + " of "
                + counts[2] + " neighbours at one height are alike");
        QaServerContext.check(counts[0] > side * side / 5 && counts[1] > side * side / 10, "no ledges between walls: " + counts[0] + " level columns and "
                + counts[1] + " steep ones of " + side * side);
        QaServerContext.check(bare * 100 > counts[1] * 80, "only " + bare + " of " + counts[1] + " steep columns are bare rock");
        QaServerContext.check(rocks.values().stream().filter(count -> count * 100 > bare * 4).count() >= 4, "too few bands of rock: " + rocks);
        QaServerContext.check(counts[3] * 100 > counts[2] * 80, "the bands are not level: " + counts[3] + " of " + counts[2]);
    }

    /**
     * Ore replaces stone, but not tuff. So a chunk's features may only come once its neighbours have their bands wherever its
     * veins can reach, also if those chunks are not finished yet. Otherwise the order of the chunks would show.
     */
    private static void bandsFirst(QaServerContext q, GielinorMap.Spot trolls) {
        Climate.Sampler sampler = q.server(() -> GielinorMap.level(q).getChunkSource().randomState().sampler());
        // The nearest first, and more than one run needs: chunks that something has finished before are of no use here.
        List<GielinorMap.Spot> places = IntStream.range(0, PLACES * PLACES)
                .mapToObj(i -> new GielinorMap.Spot(trolls.x() + 16 * APART * (i % PLACES - PLACES / 2),
                        trolls.z() + 16 * APART * (i / PLACES - PLACES / 2)))
                .sorted(Comparator.comparingDouble(trolls::distance))
                .filter(place -> GielinorMap.biome(place.x(), place.z(), sampler) == GielinorBiome.TROLL_COUNTRY).toList();
        Walls all = new Walls();
        Walls snowy = new Walls();
        int used = 0;
        for (int i = 0; i < places.size() && (all.count < ENOUGH_WALLS || snowy.count < ENOUGH_SNOWY); i++) {
            GielinorMap.Spot place = places.get(i);
            used += q.server(() -> countBands(GielinorMap.level(q), place.x() >> 4, place.z() >> 4, all, snowy)) ? 1 : 0;
        }
        q.note(all + " walls beside a finished chunk have their bands, and " + snowy + " that are only steep below powder snow, at "
                + used + " places");
        QaServerContext.check(all.count >= ENOUGH_WALLS && snowy.count >= ENOUGH_SNOWY, "too few walls to look at: " + all.count + ", "
                + snowy.count + " of them below powder snow, at " + used + " of " + places.size() + " places");
        QaServerContext.check(all.banded * 100 > all.count * 90, "only " + all + " walls beside a finished chunk have their bands before its ore");
        QaServerContext.check(snowy.banded * 100 > snowy.count * 90, "only " + snowy + " walls below powder snow have their bands");
    }

    /** How many walls were looked at, and how many of them have their bands. */
    private static final class Walls {
        private int count;
        private int banded;

        private void add(boolean isBanded) {
            count++;
            banded += isBanded ? 1 : 0;
        }

        @Override
        public String toString() {
            return banded + " of " + count;
        }
    }

    /**
     * Finishes one chunk, and counts the walls close to it in those around that are not finished. Does nothing and returns false
     * if any of the five was finished before.
     */
    private static boolean countBands(ServerLevel level, int chunkX, int chunkZ, Walls all, Walls snowy) {
        // As far as each chunk has come by itself, in memory or on the disk.
        boolean fresh = isUnfinished(level.getChunk(chunkX, chunkZ, ChunkStatus.EMPTY));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            fresh &= isUnfinished(level.getChunk(chunkX + side.getStepX(), chunkZ + side.getStepZ(), ChunkStatus.EMPTY));
        }
        if (!fresh) {
            return false;
        }
        level.getChunk(chunkX, chunkZ, ChunkStatus.FEATURES);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            ChunkAccess chunk = level.getChunk(chunkX + side.getStepX(), chunkZ + side.getStepZ(), ChunkStatus.CARVERS);
            QaServerContext.check(isUnfinished(chunk), "the chunk at " + chunk.getPos() + " was finished along with the one beside it");
            for (int column = 0; column < 256; column++) {
                int x = column & 15;
                int z = column >> 4;
                // Of the half of the chunk that is closer to the finished one.
                int off = side.getAxis() == Direction.Axis.X ? x : z;
                if (side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? off < 8 : off > 7) {
                    countWall(level, chunk, x, z, all, snowy);
                }
            }
        }
        return true;
    }

    /** Whether a chunk has none of its own features yet. A chunk's class does not tell, as only complete ones have another. */
    private static boolean isUnfinished(ChunkAccess chunk) {
        //? if >=1.21 {
        return chunk.getPersistedStatus().isBefore(ChunkStatus.FEATURES);
        //?} else {
        /*return !chunk.getStatus().isOrAfter(ChunkStatus.FEATURES);
        *///?}
    }

    private static void countWall(ServerLevel level, ChunkAccess chunk, int x, int z, Walls all, Walls snowy) {
        if (!isSteep(chunk, x, z, 1, true)) {
            return;
        }
        BlockPos pos = chunk.getPos().getWorldPosition().offset(x, ground(chunk, x, z, true), z);
        // Troll Country may end between two columns of a chunk.
        if (!level.getBiome(pos).is(GielinorBiome.TROLL_COUNTRY.key())) {
            return;
        }
        boolean banded = chunk.getBlockState(pos).equals(TrollRock.at(pos.getX(), pos.getY(), pos.getZ()));
        all.add(banded);
        // The game looks two blocks far, so only there it is certain that it would not have found this one.
        if (x > 1 && x < 14 && z > 1 && z < 14 && !isSteep(chunk, x, z, 2, false)) {
            snowy.add(banded);
        }
    }

    /**
     * Whether a column is two blocks higher than another within a distance, as the carvers left the ground. Those with water on
     * them do not count, nor do those beyond the edge of the chunk.
     */
    private static boolean isSteep(ChunkAccess chunk, int x, int z, int distance, boolean belowSnow) {
        int top = ground(chunk, x, z, belowSnow);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int step = 1; step <= distance && top != WET; step++) {
                int besideX = x + step * side.getStepX();
                int besideZ = z + step * side.getStepZ();
                boolean inside = (besideX & 15) == besideX && (besideZ & 15) == besideZ;
                int beside = inside ? ground(chunk, besideX, besideZ, belowSnow) : WET;
                if (beside != WET && top - beside > 1) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The Y of the ground of a column in a chunk, or {@link #WET} if there is water on it, or snow that nobody looks below. */
    private static int ground(ChunkAccess chunk, int x, int z, boolean belowSnow) {
        int floor = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        BlockPos top = chunk.getPos().getWorldPosition().offset(x, surface, z);
        return surface == floor || belowSnow && chunk.getBlockState(top).is(Blocks.POWDER_SNOW) ? floor : WET;
    }

    /** The ground of one chunk without what stands on it. */
    private static void survey(ServerLevel level, GielinorMap.Spot corner, int chunkX, int chunkZ, int[] heights, BlockState[] tops) {
        int minX = corner.x() + 16 * chunkX;
        int minZ = corner.z() + 16 * chunkZ;
        level.getChunk(minX >> 4, minZ >> 4);
        for (int column = 0; column < 256; column++) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(minX + (column & 15), 0, minZ + (column >> 4));
            int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1;
            int lowest = top - DROP;
            while (top > lowest && !GroundBlocks.isEarth(level.getBlockState(pos.setY(top)))) {
                top--;
            }
            QaServerContext.check(top > lowest, "no ground within " + DROP + " blocks of the top at " + pos.toShortString());
            int index = (16 * chunkZ + (column >> 4)) * 16 * TROLL_CHUNKS + 16 * chunkX + (column & 15);
            heights[index] = top;
            tops[index] = level.getBlockState(pos.setY(top));
        }
    }

    /** The corner of a square of land around the middle of Fossil Island's valley. */
    private static GielinorMap.Spot island(QaServerContext q) {
        GielinorMap.Spot valley = GielinorMap.known(q).inside(GielinorBiome.FOSSIL_VALLEY);
        return new GielinorMap.Spot(valley.x() - ISLAND / 2, valley.z() - ISLAND / 2);
    }

    /** The corner of a square of slopes in Troll Country, on the borders of chunks. */
    private static GielinorMap.Spot trolls(QaServerContext q) {
        GielinorMap.Spot middle = GielinorMap.known(q).inside(GielinorBiome.TROLL_COUNTRY);
        return new GielinorMap.Spot(((middle.x() >> 4) - TROLL_CHUNKS / 2) << 4, ((middle.z() >> 4) - TROLL_CHUNKS / 2) << 4);
    }

    /** The ground in and around that part of the island, on the grid that all the places to compare are on. */
    private static double[][] heights(QaServerContext q, GielinorMap.Spot corner, Climate.Sampler sampler) {
        double[][] heights = new double[(ISLAND + 2 * MOUND) / GRID + 1][(ISLAND + 2 * MOUND) / GRID + 1];
        QaWork.inOrder(q, IntStream.range(0, PARTS).boxed().toList(), part -> {
            for (int column = part; column < heights.length; column += PARTS) {
                for (int row = 0; row < heights.length; row++) {
                    heights[column][row] = GielinorMap.height(corner.x() - MOUND + column * GRID, corner.z() - MOUND + row * GRID, sampler);
                }
            }
            return part;
        }, part -> { });
        return heights;
    }

    /** The height at so many blocks from the corner. */
    private static double height(double[][] heights, int x, int z) {
        int column = x + MOUND;
        int row = z + MOUND;
        QaServerContext.check(column % GRID == 0 && row % GRID == 0, x + ", " + z + " is not on the grid");
        return heights[column / GRID][row / GRID];
    }

    /** How much higher a place is than the highest of the ground on a circle around it. */
    private static double rise(int x, int z, double top, double[][] heights) {
        double rise = Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            int besideX = x + (int) Math.round(MOUND * Math.cos(i * Math.PI / 4));
            int besideZ = z + (int) Math.round(MOUND * Math.sin(i * Math.PI / 4));
            rise = Math.min(rise, top - height(heights, besideX, besideZ));
        }
        return rise;
    }

    /** Caves and lakes are dug after the ground is made, and must not leave sand hanging over them: it would all fall as soon as somebody is near. */
    static void sandLies(QaServerContext q) {
        GielinorMap.Spot spot = GielinorMap.known(q).inside(GielinorBiome.KHARIDIAN_DESERT);
        int[] counts = new int[2];
        List<String> holes = new ArrayList<>();
        for (int dx = -DESERT_CHUNKS; dx <= DESERT_CHUNKS; dx++) {
            for (int dz = -DESERT_CHUNKS; dz <= DESERT_CHUNKS; dz++) {
                int chunkX = (spot.x() >> 4) + dx;
                int chunkZ = (spot.z() >> 4) + dz;
                q.server(() -> countSand(GielinorMap.level(q), chunkX << 4, chunkZ << 4, counts, holes));
            }
        }
        QaServerContext.check(counts[0] > 5000, "only " + counts[0] + " columns of sand in the desert");
        QaServerContext.check(counts[1] > 100, "only " + counts[1] + " blocks of cave below the desert");
        QaServerContext.check(holes.isEmpty(), holes.size() + " columns of sand over a hole: " + holes);
        q.note(counts[0] + " columns of sand lie firmly above " + counts[1] + " blocks of cave");
    }

    /** Whatever falls and lies over a lake, be it over the hollow or right over the water at its rim, turns to stone, and all else stays. */
    static void lakesHold(QaServerContext q) {
        int[] held = new int[2];
        q.server(() -> {
            LOOSE.forEach((loose, firm) -> {
                for (int seed = 0; seed < LAKES; seed++) {
                    lake(q.level(), "lake_water", seed, loose, firm, held);
                    lake(q.level(), "lake_lava", seed, loose, firm, held);
                }
            });
        });
        q.note(held[0] + " blocks are held over hollows and " + held[1] + " right over a lake");
        QaServerContext.check(held[0] > 0 && held[1] > 0, "too few lakes to tell");
    }

    private static void lake(ServerLevel level, String name, int seed, Block loose, Block firm, int[] held) {
        BlockPos middle = new BlockPos(0, 150, 0);
        Iterable<BlockPos> ground = BlockPos.betweenClosed(middle.offset(-8, -6, -8), middle.offset(15, 6, 15));
        ground.forEach(pos -> level.setBlock(pos, (pos.getY() < middle.getY() - 2 ? Blocks.STONE : loose).defaultBlockState(), QUIET));
        boolean isPlaced = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id(name))).value()
                .place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), middle);
        List<String> wrong = new ArrayList<>();
        for (BlockPos pos : ground) {
            BlockState state = level.getBlockState(pos);
            BlockState below = level.getBlockState(pos.below());
            // Nothing is below the lowest layer.
            if (pos.getY() < middle.getY() - 2 || !FallingBlock.isFree(below)) {
                continue;
            }
            if (state.is(loose)) {
                wrong.add(pos.toShortString() + " over " + QaServerContext.id(below));
            }
            held[below.isAir() ? 0 : 1] += state.is(firm) ? 1 : 0;
        }
        ground.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET));
        QaServerContext.check(isPlaced, name + " does not fit with seed " + seed);
        QaServerContext.check(wrong.isEmpty(), loose + " hangs over " + name + " with seed " + seed + " at " + wrong);
    }

    private static void countSand(ServerLevel level, int minX, int minZ, int[] counts, List<String> holes) {
        level.getChunk(minX >> 4, minZ >> 4);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int column = 0; column < 256; column++) {
            pos.set(minX + (column & 15), 0, minZ + (column >> 4));
            int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1;
            BlockState above = Blocks.AIR.defaultBlockState();
            for (int y = top; y > 10; y--) {
                BlockState state = level.getBlockState(pos.setY(y));
                boolean onTop = y == top && state.is(Blocks.SAND);
                counts[0] += onTop ? 1 : 0;
                if (state.isAir() && above.is(Blocks.SAND)) {
                    holes.add(pos.getX() + ", " + y + ", " + pos.getZ() + " below ground at " + top);
                }
                counts[1] += state.isAir() && y < top - 8 ? 1 : 0;
                above = state;
            }
        }
    }

    /** Where people arrive, in the court of Lumbridge Castle, there is dry ground without holes below them. */
    static void arrival(QaServerContext q) {
        int[] checked = new int[1];
        List<String> wrong = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            List<String> found = new ArrayList<>();
            for (BlockPos column : BlockPos.betweenClosed(-ARRIVAL, 0, -ARRIVAL, ARRIVAL, 0, ARRIVAL)) {
                // Where no chunk is loaded, the game says that the ground is at the bottom of the world.
                level.getChunk(column.getX() >> 4, column.getZ() >> 4);
                for (int y = ARRIVAL_DEPTH; y <= LumbridgeSite.SURFACE; y++) {
                    BlockState state = level.getBlockState(new BlockPos(column.getX(), y, column.getZ()));
                    checked[0]++;
                    if (state.isAir() || !state.getFluidState().isEmpty()) {
                        found.add(QaServerContext.id(state) + " at " + column.getX() + ", " + y + ", " + column.getZ());
                    }
                }
            }
            for (int y = LumbridgeSite.SURFACE + 1; y <= LumbridgeSite.SURFACE + 2; y++) {
                BlockState state = level.getBlockState(new BlockPos(0, y, 0));
                if (!state.isAir()) {
                    found.add(QaServerContext.id(state) + " where people arrive, at " + y);
                }
            }
            return found;
        });
        QaServerContext.check(wrong.isEmpty(), "in the ground at the origin: " + wrong);
        int columns = (2 * ARRIVAL + 1) * (2 * ARRIVAL + 1);
        QaServerContext.check(checked[0] >= columns * (LumbridgeSite.SURFACE - ARRIVAL_DEPTH), "looked at only " + checked[0] + " blocks in " + columns + " columns");
        q.note(checked[0] + " blocks in the ground at the origin");
    }

    /**
     * From the origin, over the end of the land that is the same in every world and out into all others, the shape of the land changes a little from
     * each block to the next and never at once. In worlds of several seeds, in several directions.
     */
    static void noSteps(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        // Of continentalness and of weirdness.
        double[] most = new double[2];
        QaWork.inOrder(q, IntStream.range(0, RAYS).boxed().toList(), ray -> steps(worlds.apply(ray / 3).router(), 2.4 * ray), steps -> {
            most[0] = Math.max(most[0], steps[0]);
            most[1] = Math.max(most[1], steps[1]);
        });
        QaWork.inOrder(q, IntStream.range(0, EDGE_SEEDS).boxed().toList(), seed -> {
            DensityFunction function = worlds.apply(seed).router().continents();
            return IntStream.range(0, EDGE_RAYS).mapToDouble(ray -> step(function, 2 * Math.PI * ray / EDGE_RAYS)).max().orElseThrow();
        }, step -> most[0] = Math.max(most[0], step));
        String result = String.format(Locale.ROOT, "%.4f of continentalness and %.4f of weirdness", most[0], most[1]);
        q.note("the most that changes from one block to the next is " + result);
        QaServerContext.check(most[0] < 0.08 && most[1] < 0.08, "a step in the land: " + result);
    }

    /** The most that the shape of the land changes from one block to the next on a line from the origin. */
    private static double[] steps(NoiseRouter router, double angle) {
        double[] most = new double[2];
        double lastContinents = Double.NaN;
        double lastWeirdness = Double.NaN;
        for (int r = 0; r < RAY; r++) {
            DensityFunction.SinglePointContext place = new DensityFunction.SinglePointContext(
                    (int) (r * Math.cos(angle)), LINE_Y, (int) (r * Math.sin(angle)));
            double nextContinents = router.continents().compute(place);
            // Its sign may flip.
            double nextWeirdness = Math.abs(router.ridges().compute(place));
            if (r > 0) {
                most[0] = Math.max(most[0], Math.abs(nextContinents - lastContinents));
                most[1] = Math.max(most[1], Math.abs(nextWeirdness - lastWeirdness));
            }
            lastContinents = nextContinents;
            lastWeirdness = nextWeirdness;
        }
        return most;
    }

    /** The most that a function changes from one block to the next around the edge of that land, in one direction. */
    private static double step(DensityFunction function, double angle) {
        double most = 0;
        double last = Double.NaN;
        for (int r = EDGE_FROM; r < EDGE_TO; r++) {
            double next = function.compute(new DensityFunction.SinglePointContext(
                    (int) (r * Math.cos(angle)), LINE_Y, (int) (r * Math.sin(angle))));
            most = r == EDGE_FROM ? 0 : Math.max(most, Math.abs(next - last));
            last = next;
        }
        return most;
    }

    /**
     * The terrain has no seams where weirdness changes its sign without passing through zero, as it does wherever the
     * land has filled in a river. From one block to the next, density changes there as little as elsewhere. It is sampled
     * without the smoothing that chunks get.
     */
    static void seamless(QaServerContext q) {
        NoiseRouter router = q.server(() -> GielinorMap.level(q).getChunkSource().randomState().router());
        // How much the density changes and at how many places: where weirdness flips, and elsewhere.
        double[] flips = new double[2];
        double[] others = new double[2];
        QaWork.inOrder(q, IntStream.range(0, LINES).boxed().toList(), line -> changes(router, -LINE / 2 + line * (LINE / LINES)), line -> {
            for (int i = 0; i < 2; i++) {
                flips[i] += line[0][i];
                others[i] += line[1][i];
            }
        });
        double atFlips = flips[0] / flips[1];
        double elsewhere = others[0] / others[1];
        q.note(String.format(Locale.ROOT, "density changes by %.5f per block where weirdness flips, at %.0f places, and by %.5f elsewhere",
                atFlips, flips[1], elsewhere));
        QaServerContext.check(flips[1] > 40, "only " + flips[1] + " places where weirdness flips");
        QaServerContext.check(atFlips < 3 * elsewhere, "seams in the terrain: density changes by " + atFlips + " where weirdness flips");
    }

    /** The same two sums along one line. */
    private static double[][] changes(NoiseRouter router, int z) {
        double[][] sums = new double[2][2];
        double density = 0;
        double weirdness = 0;
        for (int x = -LINE / 2; x < LINE / 2; x++) {
            DensityFunction.SinglePointContext place = new DensityFunction.SinglePointContext(x, LINE_Y, z);
            double nextDensity = router.finalDensity().compute(place);
            double nextWeirdness = router.ridges().compute(place);
            boolean flip = weirdness * nextWeirdness < 0 && Math.abs(weirdness - nextWeirdness) > 0.15;
            if (x > -LINE / 2) {
                double[] sum = sums[flip ? 0 : 1];
                sum[0] += Math.abs(nextDensity - density);
                sum[1]++;
            }
            density = nextDensity;
            weirdness = nextWeirdness;
        }
        return sums;
    }
}
