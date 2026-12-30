package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.world.Footpaths;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import io.github.ike2117.wildycraft.world.GielinorTints;
import io.github.ike2117.wildycraft.world.NearbyStructures;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * All trees of a region, and the rocks between them. The land is divided into cells, and each has at most one tree, whose kind
 * and place follow from the world's seed and the cell. Together with {@link TreePlan#plant} this makes a wood look the same
 * in whatever order its chunks are finished. It runs once for each chunk.
 */
public final class GroveFeature extends Feature<GroveFeature.Config> {
    /** Two trees are at least this far apart, unless a grove wants them farther. */
    private static final int APART = 4;
    /** Two groups of rocks or reeds are at least this far apart, so that no column belongs to both. */
    private static final int ROCKS_APART = 2 * Outcrop.REACH + 1;
    private static final int MOST_TREES = 16;
    private static final int MOST_ROCKS = 4;
    /** No tree is closer to the middle of an outcrop: neither its roots nor a fallen log reach the rocks then. */
    private static final int OFF_ROCKS = 8;
    /** Nothing is closer to what {@link NearbyStructures} counts as a structure's own. */
    private static final int OFF_STRUCTURES = 4;
    /** How far from a biome's border rocks are, as the trees behind it do not know of them. */
    private static final int INSIDE = 8;
    /**
     * How far away a tree may be from the biome that it has to be beside. The game looks some blocks past a place for its
     * biome, and it stops when a chunk reads more than 16 blocks beyond its own border.
     */
    private static final int[] BESIDE = {4, 8, 12};
    private static final int WIDEST = 32;
    private static final int FARTHEST = 256;
    /** No other tree or rock is closer to a solitary tree. */
    private static final int GLADE = 11;
    private static final int SOLITARY = 2000;
    /** Between these shares of the land there is a screen: from where on it has few patches of another one to where it has none. */
    private static final double MIXED = 0.75;
    private static final double WHOLE = 0.985;

    /**
     * A kind of tree.
     *
     * @param weight how often it grows, compared to the others that can grow at a place
     * @param from   the lowest ground it grows on
     * @param below  the ground from which on it does not grow any more
     * @param teal   whether it only grows where the grass is {@link GielinorTints#isTeal teal}, or only where it is not
     * @param beside a biome that has to be close
     */
    record Kind(GielinorTree tree, int weight, int from, int below, Optional<Boolean> teal, Optional<ResourceKey<Biome>> beside) {
        private static final Codec<Kind> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GielinorTree.CODEC.fieldOf("tree").forGetter(Kind::tree),
                Codec.intRange(1, 1000).fieldOf("weight").forGetter(Kind::weight),
                Codec.INT.optionalFieldOf("from", -64).forGetter(Kind::from),
                Codec.INT.optionalFieldOf("below", 384).forGetter(Kind::below),
                Codec.BOOL.optionalFieldOf("teal").forGetter(Kind::teal),
                ResourceKey.codec(Registries.BIOME).optionalFieldOf("beside").forGetter(Kind::beside)).apply(instance, Kind::new));
    }

    /** One group in some of the cells, which are larger than those of trees. The chance is in percent, and {@code from} the lowest ground. */
    record Rocks(Outcrop kind, int cell, int chance, int from) {
        private static final Codec<Rocks> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Outcrop.CODEC.fieldOf("kind").forGetter(Rocks::kind),
                Codec.intRange(OFF_ROCKS, WIDEST).fieldOf("cell").forGetter(Rocks::cell),
                Codec.intRange(1, 100).fieldOf("chance").forGetter(Rocks::chance),
                Codec.INT.optionalFieldOf("from", -64).forGetter(Rocks::from)).apply(instance, Rocks::new));
    }

    /**
     * @param biome     where it all grows, or everywhere
     * @param cell      the width of a tree's cell
     * @param apart     the least distance between two trees
     * @param chance    how many cells have a tree, in percent
     * @param clearings from which value of the noise "gielinor_groves" on there are no trees
     * @param solitary  a rare tree
     * @param screen    what grows in place of all others where another land ends, also in clearings
     * @param bare      how often nothing grows instead of a tree, compared to the trees' weights
     */
    record Config(Optional<ResourceKey<Biome>> biome, int cell, int apart, int chance, double clearings, int bare, List<Kind> trees,
                  List<Rocks> rocks, Optional<Solitary> solitary, Optional<GielinorTree> screen)
            implements FeatureConfiguration {
        private static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.BIOME).optionalFieldOf("biome").forGetter(Config::biome),
                Codec.intRange(APART + 1, WIDEST).fieldOf("cell").forGetter(Config::cell),
                Codec.intRange(APART, WIDEST).optionalFieldOf("apart", APART).forGetter(Config::apart),
                Codec.intRange(0, 100).fieldOf("chance").forGetter(Config::chance),
                Codec.DOUBLE.optionalFieldOf("clearings", 9.0).forGetter(Config::clearings),
                Codec.intRange(0, 1000).optionalFieldOf("bare", 0).forGetter(Config::bare),
                atMost(MOST_TREES, Kind.CODEC).fieldOf("trees").forGetter(Config::trees),
                // Not optional, as 1.20.1 takes a wrong list for a missing one.
                atMost(MOST_ROCKS, Rocks.CODEC).fieldOf("rocks").forGetter(Config::rocks),
                Solitary.CODEC.optionalFieldOf("solitary").forGetter(Config::solitary),
                GielinorTree.CODEC.optionalFieldOf("screen").forGetter(Config::screen)).apply(instance, Config::new));
    }

    /** A list with a limited length, as all of it is gone through for each cell. */
    static <T> Codec<List<T>> atMost(int most, Codec<T> codec) {
        Function<List<T>, DataResult<List<T>>> check = list -> list.size() <= most ? DataResult.success(list)
                : DataResult.error(() -> "A list of " + list.size() + " is longer than " + most);
        return codec.listOf().flatXmap(check, check);
    }

    /** A tree that is rare, and stands alone in a glade. The chance is in percent. */
    record Solitary(GielinorTree tree, int cell, int chance) {
        private static final Codec<Solitary> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GielinorTree.CODEC.fieldOf("tree").forGetter(Solitary::tree),
                Codec.intRange(4 * GLADE, FARTHEST).fieldOf("cell").forGetter(Solitary::cell),
                Codec.intRange(1, 100).fieldOf("chance").forGetter(Solitary::chance)).apply(instance, Solitary::new));
    }

    /** A place in a cell, with what decides on all else there. */
    private record Seedling(int x, int z, RandomSource random) {
        /** @param apart how far it is from those in all other cells, at least */
        static Seedling in(long seed, int salt, int cell, int apart, int cellX, int cellZ) {
            long mixed = seed ^ cellX * 0x9E3779B97F4A7C15L ^ cellZ * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
            RandomSource random = RandomSource.create(mixed ^ mixed >>> 29);
            int room = Math.max(1, cell - apart + 1);
            return new Seedling(cellX * cell + random.nextInt(room), cellZ * cell + random.nextInt(room), random);
        }

        boolean isWithin(int distance, Seedling other) {
            return Math.max(Math.abs(x - other.x), Math.abs(z - other.z)) < distance;
        }

        boolean isIn(BlockPos corner) {
            return x >> 4 == corner.getX() >> 4 && z >> 4 == corner.getZ() >> 4;
        }
    }

    public GroveFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        Config config = context.config();
        BlockPos corner = new BlockPos(SectionPos.blockToSectionCoord(context.origin().getX()) << 4, 0,
                SectionPos.blockToSectionCoord(context.origin().getZ()) << 4);
        Ground ground = new Ground(level);
        NearbyStructures structures = NearbyStructures.of(level, corner);
        boolean placed = false;
        for (int i = 0; i < config.rocks().size(); i++) {
            placed |= rocks(level, ground, structures, config, i, corner);
        }
        return placed | trees(level, ground, structures, config, corner) | solitary(level, ground, structures, config, corner);
    }

    /** Whether a place is in this chunk and neither at a structure nor on a footpath. */
    private static boolean isFree(WorldGenLevel level, NearbyStructures structures, Seedling place, BlockPos corner) {
        return place.isIn(corner) && !structures.isNear(place.x(), place.z(), OFF_STRUCTURES)
                && !Footpaths.isBeside(level, place.x(), place.z(), GielinorTree.PATH_GLADE);
    }

    // ---- Trees ----

    private static boolean trees(WorldGenLevel level, Ground ground, NearbyStructures structures, Config config, BlockPos corner) {
        NormalNoise groves = Ground.noise(level, "gielinor_groves");
        int cell = config.cell();
        boolean placed = false;
        for (int cellX = Math.floorDiv(corner.getX(), cell); cellX * cell < corner.getX() + 16; cellX++) {
            for (int cellZ = Math.floorDiv(corner.getZ(), cell); cellZ * cell < corner.getZ() + 16; cellZ++) {
                Seedling seedling = Seedling.in(level.getSeed(), cell, cell, config.apart(), cellX, cellZ);
                if (isFree(level, structures, seedling, corner) && seedling.random().nextInt(100) < config.chance()
                        && !isByRocks(level, config, seedling) && !isBySolitary(level, config, seedling)) {
                    boolean clear = groves.getValue(seedling.x(), 0, seedling.z()) >= config.clearings();
                    placed |= (!clear || config.screen().isPresent()) && tree(level, ground, config, seedling, clear);
                }
            }
        }
        return placed;
    }

    private static boolean solitary(WorldGenLevel level, Ground ground, NearbyStructures structures, Config config, BlockPos corner) {
        if (config.solitary().isEmpty()) {
            return false;
        }
        Solitary solitary = config.solitary().get();
        // Its cell is wider than a chunk, so that a chunk's corners show all the cells it touches.
        boolean placed = false;
        for (int i = 0; i < 4; i++) {
            int cellX = Math.floorDiv(corner.getX() + 15 * (i & 1), solitary.cell());
            int cellZ = Math.floorDiv(corner.getZ() + 15 * (i >> 1), solitary.cell());
            Seedling place = lonely(level, solitary, cellX, cellZ);
            boolean again = (i & 1) == 1 && cellX == Math.floorDiv(corner.getX(), solitary.cell())
                    || i > 1 && cellZ == Math.floorDiv(corner.getZ(), solitary.cell());
            if (again || !isFree(level, structures, place, corner) || place.random().nextInt(100) >= solitary.chance()
                    || yields(level, solitary, place, cellX, cellZ)) {
                continue;
            }
            BlockPos pos = new BlockPos(place.x(), ground.earth(place.x(), place.z()) + 1, place.z());
            placed |= pos.getY() != Ground.WET + 1 && isIn(level, config, pos) && solitary.tree().suits(ground, pos)
                    && solitary.tree().growInGrove(level, place.random(), pos);
        }
        return placed;
    }

    private static Seedling lonely(WorldGenLevel level, Solitary solitary, int cellX, int cellZ) {
        return Seedling.in(level.getSeed(), SOLITARY, solitary.cell(), APART, cellX, cellZ);
    }

    /** Whether another one may stand too close in one of the cells before its own: the one to the north or west goes first. */
    private static boolean yields(WorldGenLevel level, Solitary solitary, Seedling tree, int cellX, int cellZ) {
        for (int i = 0; i < 4; i++) {
            Seedling other = lonely(level, solitary, cellX + i % 3 - 1, cellZ + i / 3 - 1);
            if (tree.isWithin(GLADE, other) && other.random().nextInt(100) < solitary.chance()) {
                return true;
            }
        }
        return false;
    }

    private static boolean tree(WorldGenLevel level, Ground ground, Config config, Seedling seedling, boolean clear) {
        int y = ground.earth(seedling.x(), seedling.z());
        BlockPos pos = new BlockPos(seedling.x(), y + 1, seedling.z());
        if (y == Ground.WET || !isIn(level, config, pos)) {
            return false;
        }
        if (config.screen().isPresent() && config.biome().isPresent() && isScreened(level, config.biome().get(), pos)) {
            GielinorTree screen = config.screen().get();
            return screen.suits(ground, pos) && screen.growInGrove(level, seedling.random(), pos);
        }
        Kind kind = clear ? null : choose(level, ground, config, pos, seedling.random());
        return kind != null && kind.tree().growInGrove(level, seedling.random(), pos);
    }

    /** One of the kinds that can grow at a place, by their weights, or nothing. */
    @Nullable
    private static Kind choose(WorldGenLevel level, Ground ground, Config config, BlockPos pos, RandomSource random) {
        int sum = config.bare();
        for (Kind kind : config.trees()) {
            sum += suits(level, ground, kind, pos) ? kind.weight() : 0;
        }
        int left = sum == 0 ? 0 : random.nextInt(sum);
        for (Kind kind : config.trees()) {
            if (!suits(level, ground, kind, pos)) {
                continue;
            }
            left -= kind.weight();
            if (left < 0) {
                return kind;
            }
        }
        return null;
    }

    private static boolean suits(WorldGenLevel level, Ground ground, Kind kind, BlockPos pos) {
        return pos.getY() - 1 >= kind.from() && pos.getY() - 1 < kind.below()
                && (kind.teal().isEmpty() || kind.teal().get() == GielinorTints.isTeal(pos.getX(), pos.getZ()))
                && kind.tree().suits(ground, pos)
                && (kind.beside().isEmpty() || isBeside(level, kind.beside().get(), pos));
    }

    private static boolean isBeside(WorldGenLevel level, ResourceKey<Biome> biome, BlockPos pos) {
        return isNear(level, pos, near -> near.is(biome));
    }

    /**
     * Whether a place is right behind the band in which its land and another one mix, or at a border without such a band, as at a beach.
     * Where the lands mix, their usual trees do so as well.
     */
    private static boolean isScreened(WorldGenLevel level, ResourceKey<Biome> own, BlockPos pos) {
        double share = GielinorBiomeSource.share(level.getLevel(), own, pos.getX(), pos.getZ());
        return share >= MIXED && (share < WHOLE || isAtBorder(level, own, pos));
    }

    /** Whether another land, or a beach, is close. A river is not, as it mostly has the same land on both sides. */
    private static boolean isAtBorder(WorldGenLevel level, ResourceKey<Biome> own, BlockPos pos) {
        return isNear(level, pos, near -> !near.is(own) && !near.is(GielinorBiome.GIELINOR_RIVER.key()));
    }

    private static boolean isNear(WorldGenLevel level, BlockPos pos, Predicate<Holder<Biome>> wanted) {
        for (int distance : BESIDE) {
            for (int i = 0; i < 8; i++) {
                int dx = (int) Math.round(distance * Math.cos(i * Math.PI / 4));
                int dz = (int) Math.round(distance * Math.sin(i * Math.PI / 4));
                if (wanted.test(level.getBiome(pos.offset(dx, 0, dz)))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isIn(WorldGenLevel level, Config config, BlockPos pos) {
        return config.biome().isEmpty() || level.getBiome(pos).is(config.biome().get());
    }

    // ---- Rocks ----

    private static Seedling outcrop(WorldGenLevel level, Config config, int index, int cellX, int cellZ) {
        Rocks rocks = config.rocks().get(index);
        return Seedling.in(level.getSeed(), 1000 + index, rocks.cell(), ROCKS_APART, cellX, cellZ);
    }

    private static boolean rocks(WorldGenLevel level, Ground ground, NearbyStructures structures, Config config, int index, BlockPos corner) {
        Rocks rocks = config.rocks().get(index);
        int cell = rocks.cell();
        boolean placed = false;
        for (int cellX = Math.floorDiv(corner.getX(), cell); cellX * cell < corner.getX() + 16; cellX++) {
            for (int cellZ = Math.floorDiv(corner.getZ(), cell); cellZ * cell < corner.getZ() + 16; cellZ++) {
                Seedling place = outcrop(level, config, index, cellX, cellZ);
                if (!isFree(level, structures, place, corner) || place.random().nextInt(100) >= rocks.chance() || isBySolitary(level, config, place)
                        || isByOthers(level, config, index, place)) {
                    continue;
                }
                int y = ground.earth(place.x(), place.z());
                if (y != Ground.WET && y >= rocks.from() && isWellIn(level, config, new BlockPos(place.x(), y + 1, place.z()))) {
                    SnowCover snow = new SnowCover(level, place.x(), place.z(), Outcrop.REACH);
                    placed |= rocks.kind().place(level, ground, place.random(), place.x(), y, place.z());
                    snow.renew();
                }
            }
        }
        return placed;
    }

    private static boolean isWellIn(WorldGenLevel level, Config config, BlockPos pos) {
        return isIn(level, config, pos) && isIn(level, config, pos.offset(INSIDE, 0, 0)) && isIn(level, config, pos.offset(-INSIDE, 0, 0))
                && isIn(level, config, pos.offset(0, 0, INSIDE)) && isIn(level, config, pos.offset(0, 0, -INSIDE));
    }

    /** Whether a rare tree may stand close by. */
    private static boolean isBySolitary(WorldGenLevel level, Config config, Seedling other) {
        if (config.solitary().isEmpty()) {
            return false;
        }
        Solitary solitary = config.solitary().get();
        for (int i = 0; i < 9; i++) {
            Seedling place = lonely(level, solitary, Math.floorDiv(other.x(), solitary.cell()) + i % 3 - 1,
                    Math.floorDiv(other.z(), solitary.cell()) + i / 3 - 1);
            if (other.isWithin(GLADE, place) && place.random().nextInt(100) < solitary.chance()) {
                return true;
            }
        }
        return false;
    }

    /** Whether there may be rocks close by. It does not look at them, as those of the next chunk may still be missing. */
    private static boolean isByRocks(WorldGenLevel level, Config config, Seedling tree) {
        for (int index = 0; index < config.rocks().size(); index++) {
            if (config.rocks().get(index).kind().isApart() && isBy(level, config, index, OFF_ROCKS, tree)) {
                return true;
            }
        }
        return false;
    }

    /** The same for a group of rocks and those of the kinds that are listed before its own. */
    private static boolean isByOthers(WorldGenLevel level, Config config, int index, Seedling place) {
        for (int before = 0; before < index; before++) {
            if (isBy(level, config, before, ROCKS_APART, place)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBy(WorldGenLevel level, Config config, int index, int distance, Seedling place) {
        Rocks rocks = config.rocks().get(index);
        for (int i = 0; i < 9; i++) {
            Seedling other = outcrop(level, config, index, Math.floorDiv(place.x(), rocks.cell()) + i % 3 - 1,
                    Math.floorDiv(place.z(), rocks.cell()) + i / 3 - 1);
            if (place.isWithin(distance, other) && other.random().nextInt(100) < rocks.chance()) {
                return true;
            }
        }
        return false;
    }
}
