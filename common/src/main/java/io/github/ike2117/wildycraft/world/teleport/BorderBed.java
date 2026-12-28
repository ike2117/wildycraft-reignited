package io.github.ike2117.wildycraft.world.teleport;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
//? if >=26.1 {
import net.minecraft.world.attribute.EnvironmentAttributes;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A level as somebody sees it who gets up from a bed or a respawn anchor right inside of the world's border: chunks that lie
 * beyond it are solid rock. The game looks at the blocks around a bed first and at the border last, which would load them.
 */
final class BorderBed implements CollisionGetter {
    /** How far from a bed or an anchor the game looks for a place to stand. */
    private static final int REACH = 2;

    private final ServerLevel level;

    private BorderBed(ServerLevel level) {
        this.level = level;
    }

    /** Whether the game would look into a chunk beyond the border from here. Those are the only beds and anchors that need this. */
    static boolean isAt(ServerLevel level, BlockPos block) {
        if (HomeTeleportSpots.areChunksInBounds(level, block.getX() - REACH >> 4, block.getZ() - REACH >> 4,
                block.getX() + REACH >> 4, block.getZ() + REACH >> 4)) {
            return false;
        }
        BlockState state = level.getBlockState(block);
        return state.getBlock() instanceof BedBlock || state.getBlock() instanceof RespawnAnchorBlock;
    }

    /** What the game would find by its own rules without a border nearby, but within the border. No charge is used. */
    static Optional<Vec3> standUp(ServerLevel level, BlockPos block, float yaw, boolean forced) {
        BlockState state = level.getBlockState(block);
        BorderBed view = new BorderBed(level);
        if (state.getBlock() instanceof BedBlock && isBedAllowed(level, block)) {
            return BedBlock.findStandUpPosition(EntityType.PLAYER, view, block, state.getValue(BedBlock.FACING), yaw);
        }
        if (state.getBlock() instanceof RespawnAnchorBlock && (forced || state.getValue(RespawnAnchorBlock.CHARGE) > 0)
                && isAnchorAllowed(level, block)) {
            return RespawnAnchorBlock.findStandUpPosition(EntityType.PLAYER, view, block);
        }
        return Optional.empty();
    }

    private static boolean isBedAllowed(ServerLevel level, BlockPos block) {
        //? if >=26.1 {
        return level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, block).canSetSpawn(level);
        //?} else {
        /*return BedBlock.canSetSpawn(level);
        *///?}
    }

    private static boolean isAnchorAllowed(ServerLevel level, BlockPos block) {
        //? if >=26.1 {
        return RespawnAnchorBlock.canSetSpawn(level, block);
        //?} else {
        /*return RespawnAnchorBlock.canSetSpawn(level);
        *///?}
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return HomeTeleportSpots.isBlockInBounds(level, pos) ? level.getBlockState(pos) : Blocks.BEDROCK.defaultBlockState();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    @Nullable
    public BlockEntity getBlockEntity(BlockPos pos) {
        return HomeTeleportSpots.isBlockInBounds(level, pos) ? level.getBlockEntity(pos) : null;
    }

    /** This one never loads any. */
    @Override
    @Nullable
    public BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
        return level.getChunkForCollisions(chunkX, chunkZ);
    }

    @Override
    public WorldBorder getWorldBorder() {
        return level.getWorldBorder();
    }

    @Override
    public List<VoxelShape> getEntityCollisions(@Nullable Entity entity, AABB box) {
        return level.getEntityCollisions(entity, box);
    }

    @Override
    public int getHeight() {
        return level.getHeight();
    }

    //? if >=26.1 {
    @Override
    public int getMinY() {
        return level.getMinY();
    }
    //?} else {
    /*@Override
    public int getMinBuildHeight() {
        return level.getMinBuildHeight();
    }
    *///?}
}
