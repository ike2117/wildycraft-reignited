package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseRouter;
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

    /** Caves are dug after the ground is made, and must not leave sand hanging over them. */
    static void sandLies(QaContext q) {
        GielinorMap.Spot spot = GielinorMap.sample(q).inside(GielinorBiome.KHARIDIAN_DESERT);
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
        List<String> wrong = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            List<String> found = new ArrayList<>();
            for (BlockPos column : BlockPos.betweenClosed(-ARRIVAL, 0, -ARRIVAL, ARRIVAL, 0, ARRIVAL)) {
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, column.getX(), column.getZ());
                int solid = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
                for (int y = ARRIVAL_DEPTH; y <= Math.min(top, solid); y++) {
                    BlockState state = level.getBlockState(new BlockPos(column.getX(), y, column.getZ()));
                    if (state.isAir() && y < solid - 1 && !underTree(level, column, y) || !state.getFluidState().isEmpty()) {
                        found.add(QaContext.id(state) + " at " + column.getX() + ", " + y + ", " + column.getZ());
                    }
                }
            }
            return found;
        });
        QaContext.check(wrong.isEmpty(), "in the ground at the origin: " + wrong);
    }

    /** Air above the ground, below the limb of a tree. */
    private static boolean underTree(ServerLevel level, BlockPos column, int y) {
        for (int above = y; above < y + DROP; above++) {
            BlockState state = level.getBlockState(new BlockPos(column.getX(), above, column.getZ()));
            if (!state.isAir()) {
                return QaContext.id(state).endsWith("_log");
            }
        }
        return true;
    }

    /**
     * From the middle of the map, over its end and out into the wild lands, the shape of the land changes a little from
     * each block to the next and never at once. In worlds of several seeds, in several directions.
     */
    static void noSteps(QaContext q) {
        double continents = 0;
        double weirdness = 0;
        for (int ray = 0; ray < RAYS; ray++) {
            NoiseRouter router = GielinorSeedTests.state(q, ray / 3).router();
            double angle = 2.4 * ray;
            double lastContinents = Double.NaN;
            double lastWeirdness = Double.NaN;
            for (int r = 0; r < RAY; r++) {
                DensityFunction.SinglePointContext place = new DensityFunction.SinglePointContext(
                        (int) (r * Math.cos(angle)), LINE_Y, (int) (r * Math.sin(angle)));
                double nextContinents = router.continents().compute(place);
                // Its sign may flip.
                double nextWeirdness = Math.abs(router.ridges().compute(place));
                if (r > 0) {
                    continents = Math.max(continents, Math.abs(nextContinents - lastContinents));
                    weirdness = Math.max(weirdness, Math.abs(nextWeirdness - lastWeirdness));
                }
                lastContinents = nextContinents;
                lastWeirdness = nextWeirdness;
            }
            q.ticks(1);
        }
        for (int seed = 0; seed < EDGE_SEEDS; seed++) {
            DensityFunction function = GielinorSeedTests.state(q, seed).router().continents();
            for (int ray = 0; ray < EDGE_RAYS; ray++) {
                continents = Math.max(continents, step(function, 2 * Math.PI * ray / EDGE_RAYS));
            }
            q.ticks(1);
        }
        String most = String.format(Locale.ROOT, "%.4f of continentalness and %.4f of weirdness", continents, weirdness);
        q.note("the most that changes from one block to the next is " + most);
        QaContext.check(continents < 0.08 && weirdness < 0.08, "a step in the land: " + most);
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
        double[] flips = new double[2];
        double[] others = new double[2];
        for (int z = -LINE / 2; z < LINE / 2; z += LINE / LINES) {
            double density = 0;
            double weirdness = 0;
            for (int x = -LINE / 2; x < LINE / 2; x++) {
                DensityFunction.SinglePointContext place = new DensityFunction.SinglePointContext(x, LINE_Y, z);
                double nextDensity = router.finalDensity().compute(place);
                double nextWeirdness = router.ridges().compute(place);
                boolean flip = weirdness * nextWeirdness < 0 && Math.abs(weirdness - nextWeirdness) > 0.15;
                if (x > -LINE / 2) {
                    double[] sum = flip ? flips : others;
                    sum[0] += Math.abs(nextDensity - density);
                    sum[1]++;
                }
                density = nextDensity;
                weirdness = nextWeirdness;
            }
            q.ticks(1);
        }
        double atFlips = flips[0] / flips[1];
        double elsewhere = others[0] / others[1];
        q.note(String.format(Locale.ROOT, "density changes by %.5f per block where weirdness flips, at %.0f places, and by %.5f elsewhere",
                atFlips, flips[1], elsewhere));
        QaContext.check(flips[1] > 40, "only " + flips[1] + " places where weirdness flips");
        QaContext.check(atFlips < 3 * elsewhere, "seams in the terrain: density changes by " + atFlips + " where weirdness flips");
    }
}
