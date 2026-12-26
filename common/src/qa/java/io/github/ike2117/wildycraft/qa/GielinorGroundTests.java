package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
    /** The square around the origin that caves and lakes leave alone, and the depth to which caves do. */
    private static final int ARRIVAL = 8;
    private static final int ARRIVAL_DEPTH = 50;
    /** The ground at the origin is above this. */
    private static final int SEA = 63;
    private static final int CAVE_LAVA = 10;
    /** How far a lake's lava can be from the air over it. */
    private static final int LAKE = 4;
    private static final int LAKE_DEPTH = 5;
    private static final int LINE = 6000;
    private static final int LINES = 30;
    private static final int LINE_Y = 100;
    private static final int RAYS = 12;
    private static final int RAY = 5500;
    /** Where the land that is on no map begins, in worlds of how many seeds and in how many directions from each. */
    private static final int EDGE_FROM = 1200;
    private static final int EDGE_TO = 2800;
    private static final int EDGE_SEEDS = 10;
    private static final int EDGE_RAYS = 24;
    private static final String CINDER = "forinthry_cinder";
    /** A corner and the size of the land around the middle of Fossil Island, in the seed of the tests' world. */
    private static final int ISLAND_X = -1250;
    private static final int ISLAND_Z = -200;
    private static final int ISLAND = 700;
    private static final int BEACH = 66;
    /** A mound ends within so many blocks of its top, and is so many blocks higher than all of the ground there. */
    private static final int MOUND = 12;
    /** Blocks between two places where the ground is looked at. */
    private static final int GRID = 4;
    private static final int PARTS = 8;
    private static final double LOWEST_MOUND = 1.5;
    private static final double HIGHEST_MOUND = 8;
    /** The corner of a square of slopes in Troll Country, on the borders of chunks. */
    private static final GielinorMap.Spot TROLLS = new GielinorMap.Spot(-1888, -400);
    private static final int TROLL_CHUNKS = 6;
    private static final Set<Block> BANDS = Set.of(Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.DRIPSTONE_BLOCK);

    private GielinorGroundTests() {
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, WildycraftMod.id(name));
    }

    /** A lake that starts in the air sinks to the ground. 1.20.1 has no tag for air, and a rule that used it did nothing. */
    static void lakesSink(QaContext q) {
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
                QaContext.equal(found, List.of(new BlockPos(2, ground, 2)), "where " + lake + " lands from " + DROP + " blocks up");
            }
        });
    }

    /** The volcano's biome may be in a dimension without the volcano. Its lava used to crash the generation of chunks there. */
    static void craterElsewhere(QaContext q) {
        q.server(() -> {
            ServerLevel overworld = q.mc.getSingleplayerServer().overworld();
            BlockPos pos = new BlockPos(0, 100, 0);
            overworld.getChunk(pos);
            boolean placed = overworld.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                    .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id("crater_lava"))).value()
                    .place(overworld, overworld.getChunkSource().getGenerator(), RandomSource.create(1), pos);
            QaContext.check(!placed, "there is lava from a volcano of Gielinor in the overworld");
        });
    }

    /** A data pack may put biomes of vanilla and Gielinor into one dimension, if they agree on the order of features. */
    static void mixedBiomes(QaContext q) {
        int count = q.server(() -> {
            List<Holder.Reference<Biome>> biomes = GielinorMap.level(q).registryAccess().lookupOrThrow(Registries.BIOME)
                    .listElements().toList();
            // Throws if two biomes want the same two features in opposite orders.
            FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true);
            return biomes.size();
        });
        QaContext.check(count > GielinorBiome.ALL.size() + 50, "only " + count + " biomes");
    }

    /** Cinder is what most of the Wilderness is made of, and no other land. A pickaxe gets it whole, with or without Silk Touch. */
    static void cinder(QaContext q) {
        q.server(() -> {
            BlockState cinder = QaItems.block(CINDER).defaultBlockState();
            ItemStack pickaxe = QaItems.stack("rune_pickaxe");
            QaContext.check(pickaxe.isCorrectToolForDrops(cinder), "a pickaxe is no tool for cinder");
            QaContext.check(cinder.requiresCorrectToolForDrops(), "cinder needs no tool");
            ItemStack silk = QaItems.enchant(q, QaItems.stack("rune_pickaxe"), Enchantments.SILK_TOUCH, 1);
            for (ItemStack tool : List.of(pickaxe, silk)) {
                List<String> dropped = Block.getDrops(cinder, q.level(), BlockPos.ZERO, null, q.player(), tool).stream()
                        .map(QaItems::label).toList();
                QaContext.equal(dropped, List.of("1 wildycraft:" + CINDER), "drops of cinder");
            }
            BlockPos air = new BlockPos(0, 200, 0);
            q.level().setBlock(air.below(), cinder, Block.UPDATE_CLIENTS);
            boolean grows = Blocks.DEAD_BUSH.defaultBlockState().canSurvive(q.level(), air);
            q.level().setBlock(air.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            QaContext.check(grows, "a dead bush cannot stand on cinder");
        });
        int wilderness = q.server(() -> cinderAround(q, -1300, 1180));
        QaContext.check(wilderness > 40, "only " + wilderness + " of 100 columns in the Wilderness are cinder");
        for (GielinorMap.Spot spot : List.of(new GielinorMap.Spot(0, 0), new GielinorMap.Spot(-952, 334))) {
            QaContext.equal(q.server(() -> cinderAround(q, spot.x(), spot.z())), 0, "cinder around " + spot);
        }
        q.note(wilderness + " of 100 columns in the Wilderness are cinder");
    }

    /** How many of 100 columns in 5 by 5 chunks have cinder on top. */
    private static int cinderAround(QaContext q, int x, int z) {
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
    static void mounds(QaContext q) {
        Climate.Sampler sampler = q.server(() -> GielinorMap.level(q).getChunkSource().randomState().sampler());
        double[][] heights = heights(q, sampler);
        List<Double> found = new ArrayList<>();
        for (int x = ISLAND_X; x < ISLAND_X + ISLAND; x += GRID) {
            for (int z = ISLAND_Z; z < ISLAND_Z + ISLAND; z += GRID) {
                double top = height(heights, x, z);
                double rise = rise(x, z, top, heights);
                if (rise > LOWEST_MOUND && top > BEACH && GielinorMap.biome(x, z, sampler) == GielinorBiome.FOSSIL_MUSHROOM_FOREST) {
                    QaContext.check(rise < HIGHEST_MOUND, "a mound of " + rise + " blocks at " + x + ", " + z);
                    found.add(rise);
                }
            }
        }
        double highest = found.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        q.note(String.format(Locale.ROOT, "%d places on top of mounds, the highest %.1f blocks above all around it", found.size(), highest));
        QaContext.check(found.size() > 60, "only " + found.size() + " places on top of mounds");
    }

    /** The slopes of Troll Country are stairs of steep walls and ledges, and the walls show level bands of several rocks. */
    static void trollRock(QaContext q) {
        int side = 16 * TROLL_CHUNKS;
        int[] heights = new int[side * side];
        BlockState[] tops = new BlockState[side * side];
        for (int i = 0; i < TROLL_CHUNKS * TROLL_CHUNKS; i++) {
            int chunk = i;
            q.server(() -> survey(GielinorMap.level(q), chunk % TROLL_CHUNKS, chunk / TROLL_CHUNKS, heights, tops));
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
        QaContext.check(counts[0] > side * side / 5 && counts[1] > side * side / 10, "no ledges between walls: " + counts[0] + " level columns and "
                + counts[1] + " steep ones of " + side * side);
        QaContext.check(bare * 100 > counts[1] * 80, "only " + bare + " of " + counts[1] + " steep columns are bare rock");
        QaContext.check(rocks.values().stream().filter(count -> count * 100 > bare * 4).count() >= 4, "too few bands of rock: " + rocks);
        QaContext.check(counts[3] * 100 > counts[2] * 80, "the bands are not level: " + counts[3] + " of " + counts[2]);
    }

    /** The ground of one chunk without what stands on it. */
    private static void survey(ServerLevel level, int chunkX, int chunkZ, int[] heights, BlockState[] tops) {
        int minX = TROLLS.x() + 16 * chunkX;
        int minZ = TROLLS.z() + 16 * chunkZ;
        level.getChunk(minX >> 4, minZ >> 4);
        for (int column = 0; column < 256; column++) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(minX + (column & 15), 0, minZ + (column >> 4));
            int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1;
            for (int y = top; y > top - DROP && !GroundBlocks.isEarth(level.getBlockState(pos.setY(y))); y--) {
                top = y - 1;
            }
            int index = (16 * chunkZ + (column >> 4)) * 16 * TROLL_CHUNKS + 16 * chunkX + (column & 15);
            heights[index] = top;
            tops[index] = level.getBlockState(pos.setY(top));
        }
    }

    /** The ground in and around that part of the island, on the grid that all the places to compare are on. */
    private static double[][] heights(QaContext q, Climate.Sampler sampler) {
        double[][] heights = new double[(ISLAND + 2 * MOUND) / GRID + 1][(ISLAND + 2 * MOUND) / GRID + 1];
        QaWork.inOrder(q, IntStream.range(0, PARTS).boxed().toList(), part -> {
            for (int column = part; column < heights.length; column += PARTS) {
                for (int row = 0; row < heights.length; row++) {
                    heights[column][row] = GielinorMap.height(ISLAND_X - MOUND + column * GRID, ISLAND_Z - MOUND + row * GRID, sampler);
                }
            }
            return part;
        }, part -> { });
        return heights;
    }

    private static double height(double[][] heights, int x, int z) {
        int column = x - ISLAND_X + MOUND;
        int row = z - ISLAND_Z + MOUND;
        QaContext.check(column % GRID == 0 && row % GRID == 0, x + ", " + z + " is not on the grid");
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

    /** Caves are dug after the ground is made, and must not leave sand hanging over them. */
    static void sandLies(QaContext q) {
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
        QaContext.check(counts[0] > 5000, "only " + counts[0] + " columns of sand in the desert");
        QaContext.check(counts[1] > 100, "only " + counts[1] + " blocks of cave below the desert");
        QaContext.check(holes.isEmpty(), holes.size() + " columns of sand over a hole: " + holes);
        q.note(counts[0] + " columns of sand lie firmly above " + counts[1] + " blocks of cave");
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
                if (state.isAir() && above.is(Blocks.SAND) && !overLake(level, pos.immutable())) {
                    holes.add(pos.getX() + ", " + y + ", " + pos.getZ() + " below ground at " + top);
                }
                counts[1] += state.isAir() && y < top - 8 ? 1 : 0;
                above = state;
            }
        }
    }

    /**
     * Whether a hole belongs to one of the game's lakes, which leaves sand over itself in the overworld, too. Their lava
     * lies above {@link #CAVE_LAVA}, where caves have none.
     */
    private static boolean overLake(ServerLevel level, BlockPos hole) {
        for (BlockPos pos : BlockPos.betweenClosed(hole.offset(-LAKE, -LAKE_DEPTH, -LAKE), hole.offset(LAKE, 0, LAKE))) {
            if (pos.getY() > CAVE_LAVA && level.getBlockState(pos).is(Blocks.LAVA)) {
                return true;
            }
        }
        return false;
    }

    /** Where people arrive there is dry ground without holes. */
    static void arrival(QaContext q) {
        int[] checked = new int[1];
        List<String> wrong = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            List<String> found = new ArrayList<>();
            for (BlockPos column : BlockPos.betweenClosed(-ARRIVAL, 0, -ARRIVAL, ARRIVAL, 0, ARRIVAL)) {
                // Where no chunk is loaded, the game says that the ground is at the bottom of the world.
                level.getChunk(column.getX() >> 4, column.getZ() >> 4);
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ());
                int solid = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
                for (int y = ARRIVAL_DEPTH; y <= Math.min(top, solid); y++) {
                    BlockState state = level.getBlockState(new BlockPos(column.getX(), y, column.getZ()));
                    checked[0]++;
                    if (state.isAir() && y < solid - 1 && !underTree(level, column, y) || !state.getFluidState().isEmpty()) {
                        found.add(QaContext.id(state) + " at " + column.getX() + ", " + y + ", " + column.getZ());
                    }
                }
            }
            return found;
        });
        QaContext.check(wrong.isEmpty(), "in the ground at the origin: " + wrong);
        int columns = (2 * ARRIVAL + 1) * (2 * ARRIVAL + 1);
        QaContext.check(checked[0] >= columns * (SEA - ARRIVAL_DEPTH), "looked at only " + checked[0] + " blocks in " + columns + " columns");
        q.note(checked[0] + " blocks in the ground at the origin");
    }

    /** Air above the ground, below the limb of a tree. */
    private static boolean underTree(ServerLevel level, BlockPos column, int y) {
        for (int above = y; above < y + DROP; above++) {
            BlockState state = level.getBlockState(new BlockPos(column.getX(), above, column.getZ()));
            if (!state.isAir()) {
                return state.is(BlockTags.LOGS);
            }
        }
        return true;
    }

    /**
     * From the middle of the map, over its end and out into the wild lands, the shape of the land changes a little from
     * each block to the next and never at once. In worlds of several seeds, in several directions.
     */
    static void noSteps(QaContext q) {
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
        QaContext.check(most[0] < 0.08 && most[1] < 0.08, "a step in the land: " + result);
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

    /** The most that a function changes from one block to the next around the edge of the map, in one direction. */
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
     * map has filled in a river. From one block to the next, density changes there as little as elsewhere. It is sampled
     * without the smoothing that chunks get.
     */
    static void seamless(QaContext q) {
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
        QaContext.check(flips[1] > 40, "only " + flips[1] + " places where weirdness flips");
        QaContext.check(atFlips < 3 * elsewhere, "seams in the terrain: density changes by " + atFlips + " where weirdness flips");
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
