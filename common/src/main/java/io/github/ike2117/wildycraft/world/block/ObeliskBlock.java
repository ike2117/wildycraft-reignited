package io.github.ike2117.wildycraft.world.block;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A stone of the Wilderness's obelisks. From one that shines, a violet spark rises now and then. */
public final class ObeliskBlock extends Block {
    /** A foot, what is between its four posts, and a roof. */
    public static final VoxelShape LANTERN = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(1, 3, 1, 15, 13, 15), Block.box(0, 13, 0, 16, 16, 16));
    /** A point in three steps. */
    public static final VoxelShape CAPSTONE = Shapes.or(Block.box(0, 0, 0, 16, 6, 16), Block.box(3, 6, 3, 13, 11, 13), Block.box(5, 11, 5, 11, 16, 11));
    /** The client asks some of the blocks around the player at every tick, and one in so many times there is a spark. */
    private static final int SPARK_CHANCE = 6;
    private static final double SPARK_HEIGHT = 1.05;
    private static final double SPARK_SPEED = 0.015;

    private final VoxelShape shape;
    private final boolean sparks;

    public ObeliskBlock(Properties properties, VoxelShape shape, boolean sparks) {
        super(properties);
        this.shape = Objects.requireNonNull(shape, "shape");
        this.sparks = sparks;
    }

    //? if >=1.21 {
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
    //?} else {
    /*@Override
    @SuppressWarnings("deprecation") // Block#getShape is the shape hook on 1.20.1.
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
    *///?}

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (sparks && random.nextInt(SPARK_CHANCE) == 0) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, pos.getX() + random.nextDouble(), pos.getY() + SPARK_HEIGHT,
                    pos.getZ() + random.nextDouble(), 0, SPARK_SPEED, 0);
        }
    }
}
