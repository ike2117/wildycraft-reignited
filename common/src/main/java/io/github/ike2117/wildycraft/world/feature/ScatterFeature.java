package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** A patch of small plants on the ground, of one kind most of the time. Vanilla describes its own in a new way in 26.1. */
public final class ScatterFeature extends Feature<ScatterFeature.Config> {
    private static final int MOST = 96;
    private static final int WIDEST = 8;
    /** One plant in so many is of another kind than the rest of the patch. */
    private static final int STRAY = 6;

    record Config(List<BlockState> plants, int tries, int spread) implements FeatureConfiguration {
        private static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.listOf().fieldOf("plants").forGetter(Config::plants),
                Codec.intRange(1, MOST).fieldOf("tries").forGetter(Config::tries),
                Codec.intRange(1, WIDEST).fieldOf("spread").forGetter(Config::spread)).apply(instance, Config::new));
    }

    public ScatterFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        Config config = context.config();
        if (config.plants().isEmpty()) {
            return false;
        }
        BlockState main = any(config, random);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < config.tries(); i++) {
            int x = context.origin().getX() + random.nextInt(config.spread() + 1) - random.nextInt(config.spread() + 1);
            int z = context.origin().getZ() + random.nextInt(config.spread() + 1) - random.nextInt(config.spread() + 1);
            pos.set(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            BlockState plant = random.nextInt(STRAY) == 0 ? any(config, random) : main;
            if (level.getBlockState(pos).isAir() && plant.canSurvive(level, pos)) {
                placed |= plant.getBlock() instanceof DoublePlantBlock ? tall(level, plant, pos)
                        : level.setBlock(pos, plant, Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }

    /** A plant of two blocks. */
    private static boolean tall(WorldGenLevel level, BlockState plant, BlockPos pos) {
        BlockPos above = pos.above();
        if (level.isOutsideBuildHeight(above) || !level.getBlockState(above).isAir()) {
            return false;
        }
        DoublePlantBlock.placeAt(level, plant, pos, Block.UPDATE_CLIENTS);
        return level.getBlockState(pos).is(plant.getBlock()) && level.getBlockState(above).is(plant.getBlock());
    }

    private static BlockState any(Config config, RandomSource random) {
        return config.plants().get(random.nextInt(config.plants().size()));
    }
}
