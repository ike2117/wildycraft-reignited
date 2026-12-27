package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** What a sapling becomes: one of the trees that its wood has in the wild. No biome has this feature. */
public final class PlantedTreeFeature extends Feature<PlantedTreeFeature.Config> {
    private static final int MOST_TREES = 8;

    /**
     * A kind of tree.
     *
     * @param weight how often it grows, compared to the others that can grow at a place
     * @param sand   whether it only grows on sand, or only on other ground
     */
    record Kind(GielinorTree tree, int weight, Optional<Boolean> sand) {
        private static final Codec<Kind> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GielinorTree.CODEC.fieldOf("tree").forGetter(Kind::tree),
                Codec.intRange(1, 1000).fieldOf("weight").forGetter(Kind::weight),
                Codec.BOOL.optionalFieldOf("sand").forGetter(Kind::sand)).apply(instance, Kind::new));

        private int weight(boolean onSand) {
            return sand.isEmpty() || sand.get() == onSand ? weight : 0;
        }
    }

    record Config(List<Kind> trees) implements FeatureConfiguration {
        private static final Codec<Config> CODEC =
                GroveFeature.atMost(MOST_TREES, Kind.CODEC).fieldOf("trees").xmap(Config::new, Config::trees).codec();
    }

    public PlantedTreeFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        BlockPos pos = context.origin();
        List<Kind> trees = context.config().trees();
        boolean onSand = level.getBlockState(pos.below()).is(BlockTags.SAND);
        int sum = 0;
        for (Kind kind : trees) {
            sum += kind.weight(onSand);
        }
        RandomSource random = context.random();
        int left = sum == 0 ? 0 : random.nextInt(sum);
        for (Kind kind : trees) {
            left -= kind.weight(onSand);
            if (left < 0) {
                return kind.tree().growPlanted(level, random, pos);
            }
        }
        return false;
    }
}
