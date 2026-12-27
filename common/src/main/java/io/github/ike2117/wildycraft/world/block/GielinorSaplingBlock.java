package io.github.ike2117.wildycraft.world.block;

//? if >=1.21 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.world.level.block.grower.TreeGrower;
//?} else {
/*import net.minecraft.world.level.block.grower.AbstractTreeGrower;
*///?}
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * A sapling of one of Gielinor's own woods. All of it is vanilla's, which also puts the sapling back if its tree has no room, but
 * for two things: some are slow, and some stand on sand, too. The configured feature {@code planted_<tree>} is what it becomes.
 */
public final class GielinorSaplingBlock extends SaplingBlock {
    //? if >=1.21 {
    private static final MapCodec<GielinorSaplingBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            TreeGrower.CODEC.fieldOf("tree").forGetter(block -> block.treeGrower),
            Codec.intRange(1, 1000).fieldOf("slowness").forGetter(block -> block.slowness),
            Codec.BOOL.fieldOf("on_sand").forGetter(block -> block.onSand),
            propertiesCodec()).apply(instance, GielinorSaplingBlock::new));
    //?}

    private final int slowness;
    private final boolean onSand;

    //? if >=1.21 {
    private GielinorSaplingBlock(TreeGrower grower, int slowness, boolean onSand, Properties properties) {
    //?} else {
    /*private GielinorSaplingBlock(AbstractTreeGrower grower, int slowness, boolean onSand, Properties properties) {
    *///?}
        super(grower, properties);
        this.slowness = slowness;
        this.onSand = onSand;
    }

    /**
     * Only to be called while blocks are registered, as the game keeps a list of all growers.
     *
     * @param tree     the name of the wood
     * @param slowness of so many times that a sapling of vanilla would grow, by itself or by bone meal, this one does once
     * @param onSand   whether it stands on sand as well as on soil
     */
    static GielinorSaplingBlock of(String tree, int slowness, boolean onSand, Properties properties) {
        ResourceKey<ConfiguredFeature<?, ?>> planted =
                ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id("planted_" + tree));
        //? if >=1.21 {
        TreeGrower grower = new TreeGrower(WildycraftMod.id(tree).toString(), Optional.empty(), Optional.of(planted), Optional.empty());
        //?} else {
        /*AbstractTreeGrower grower = new AbstractTreeGrower() {
            @Override
            protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
                return planted;
            }
        };
        *///?}
        return new GielinorSaplingBlock(grower, slowness, onSand, properties);
    }
    //? if >=1.21 {

    @Override
    public MapCodec<GielinorSaplingBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(ground, level, pos) || onSand && ground.is(BlockTags.SAND);
    }

    /** Both random ticks and bone meal end up here once they have succeeded: twice, the second time for the tree itself. */
    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (slowness == 1 || random.nextInt(slowness) == 0) {
            super.advanceTree(level, pos, state, random);
        }
    }
}
