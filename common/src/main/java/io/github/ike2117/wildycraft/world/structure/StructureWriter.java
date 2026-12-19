package io.github.ike2117.wildycraft.world.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=26.1 {
import net.minecraft.world.entity.EntitySpawnReason;
//?} else {
/*import net.minecraft.world.entity.MobSpawnType;
*///?}

/**
 * Where a Gielinor structure writes its blocks, block entities and mobs. {@link #clipped} keeps every write inside one
 * chunk under generation, so a structure spread over many chunks is built piece by piece as each chunk decorates;
 * reads outside that chunk report {@link #inside} false and structures skip those columns. {@link #direct} writes a
 * whole structure into a loaded level (QA and commands).
 */
public abstract class StructureWriter {
    protected final ServerLevelAccessor level;
    private final int minY, maxY;
    protected final List<BlockPos> shapes = new ArrayList<>();

    private StructureWriter(ServerLevelAccessor level) {
        this.level = level;
        //? if >=26.1 {
        this.minY = level.getMinY();
        //?} else {
        /*this.minY = level.getMinBuildHeight();
        *///?}
        this.maxY = this.minY + level.getHeight() - 1;
    }

    /** Writes limited to {@code [minX..minX+15, minZ..minZ+15]} of the chunk under generation. */
    public static StructureWriter clipped(WorldGenLevel level, ChunkPos chunk) {
        return new Clipped(level, chunk);
    }

    /** Unclipped writes into a loaded level. */
    public static StructureWriter direct(ServerLevel level) {
        return new Direct(level);
    }

    public abstract boolean inside(int x, int z);

    public boolean inside(int x, int y, int z) {
        return y >= minY && y <= maxY && inside(x, z);
    }

    public ServerLevelAccessor level() {
        return level;
    }

    public RegistryAccess registries() {
        return level.registryAccess();
    }

    /** The block at a position inside this writer, or bedrock-like {@code null} outside it. */
    public BlockState get(int x, int y, int z) {
        return inside(x, y, z) ? level.getBlockState(new BlockPos(x, y, z)) : null;
    }

    /** 1.7.10 {@code isAirBlock}; false outside this writer, which ends the structures' fill loops. */
    public boolean isAir(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state != null && state.isAir();
    }

    public boolean is(int x, int y, int z, Block block) {
        BlockState state = get(x, y, z);
        return state != null && state.is(block);
    }

    public void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    public void set(int x, int y, int z, BlockState state) {
        if (!inside(x, y, z)) return;
        BlockPos pos = new BlockPos(x, y, z);
        level.setBlock(pos, state, flags());
        if (!state.getFluidState().isEmpty()) {
            level.scheduleTick(pos, state.getFluidState().getType(), state.getFluidState().getType().getTickDelay(level));
        }
        Block block = state.getBlock();
        if (block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof StairBlock
                || block instanceof RedStoneWireBlock || block instanceof TripWireBlock || block instanceof FenceGateBlock
                || state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.SNOWY)) {
            shapes.add(pos);
        }
    }

    /** Block.UPDATE_CLIENTS, so attached blocks never pop off while the structure is half built. */
    protected int flags() {
        return Block.UPDATE_CLIENTS;
    }

    /** The block entity at a position inside this writer. */
    public BlockEntity blockEntity(int x, int y, int z) {
        return inside(x, y, z) ? level.getBlockEntity(new BlockPos(x, y, z)) : null;
    }

    /**
     * Adds a new mob at a position inside this writer, after {@code setup}. {@code spawnEgg} also runs 1.7.10's
     * {@code onSpawnWithEgg} (finalizeSpawn).
     */
    public <T extends Entity> T spawn(EntityType<T> type, double x, double y, double z, float yaw, boolean spawnEgg,
                                      Consumer<T> setup) {
        if (!inside((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))) return null;
        //? if >=26.1 {
        T entity = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        //?} else {
        /*T entity = type.create(level.getLevel());
        *///?}
        if (entity == null) return null;
        entity.setPos(x, y, z);
        entity.setYRot(yaw);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        if (spawnEgg && entity instanceof Mob mob) {
            //? if >=26.1 {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.STRUCTURE, null);
            //?} elif >=1.21 {
            /*mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.STRUCTURE, null);
            *///?} else {
            /*mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.STRUCTURE, null, null);
            *///?}
        }
        setup.accept(entity);
        level.addFreshEntity(entity);
        return entity;
    }

    /** Joins fences, panes, walls, stairs, wires and snowy grass to their neighbors once the structure is written. */
    public abstract void finish();

    private static final class Clipped extends StructureWriter {
        private final int minX, minZ;

        Clipped(WorldGenLevel level, ChunkPos chunk) {
            super(level);
            minX = chunk.getMinBlockX();
            minZ = chunk.getMinBlockZ();
        }

        @Override
        public boolean inside(int x, int z) {
            return x >= minX && x <= minX + 15 && z >= minZ && z <= minZ + 15;
        }

        @Override
        public void finish() {
            // Neighbors in other chunks may not be built yet; the chunk joins these when it becomes a full chunk.
            for (BlockPos pos : shapes) level.getChunk(pos).markPosForPostprocessing(pos);
            shapes.clear();
        }
    }

    private static final class Direct extends StructureWriter {
        Direct(ServerLevel level) {
            super(level);
        }

        @Override
        public boolean inside(int x, int z) {
            return true;
        }

        @Override
        protected int flags() {
            // A loaded level would otherwise update neighbor shapes while the structure is half built.
            return Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        }

        @Override
        public void finish() {
            for (BlockPos pos : shapes) {
                BlockState state = level.getBlockState(pos);
                BlockState joined = Block.updateFromNeighbourShapes(state, level, pos);
                if (joined != state) level.setBlock(pos, joined, Block.UPDATE_CLIENTS);
            }
            shapes.clear();
        }
    }
}
