package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
//? if >=1.21 {
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
//?}
//? if >=26.1 {
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
//?}

/**
 * A structure of Gielinor. Its pieces are joined like those of vanilla's jigsaw structures. But it looks for level ground around
 * the place that chance gave it, gets a foundation where a cave is below it, and may have {@link StructureGuards guards}.
 *
 * <p>The lowest layer of the first piece replaces the ground's highest block. That piece has a jigsaw block with the name "anchor", which
 * comes to lie in the middle of the place.
 */
public final class GielinorStructure extends Structure {
    static final String ANCHOR = "anchor";
    private static final int MOST_PIECES_DEEP = 7;
    static final int WIDEST = 16;
    /** How far pieces may be from the first, in blocks. */
    private static final int REACH = 80;
    /** How deep a hole below a structure is filled up. */
    static final int FOUNDATION = 24;
    static final MapCodec<GielinorStructure> CODEC = RecordCodecBuilder.<GielinorStructure>mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool),
            Codec.intRange(0, MOST_PIECES_DEEP).fieldOf("size").forGetter(structure -> structure.size),
            Codec.intRange(1, WIDEST).fieldOf("room").forGetter(structure -> structure.room),
            Codec.BOOL.optionalFieldOf("off_lava", false).forGetter(structure -> structure.offLava),
            Guards.CODEC.optionalFieldOf("guards").forGetter(structure -> structure.guards)).apply(instance, GielinorStructure::new))
            // Here and not in the codec of the guards: 1.20.1 takes an optional field with an error for one that is not there.
            .flatXmap(GielinorStructure::check, DataResult::success);
    //? if >=1.21 {
    static final StructureType<GielinorStructure> TYPE = () -> CODEC;
    //?} else {
    /*private static final Codec<GielinorStructure> WHOLE = CODEC.codec();
    static final StructureType<GielinorStructure> TYPE = () -> WHOLE;
    *///?}

    /**
     * Who guards a structure, and in which part of its first piece they appear: from one corner to the other, as positions in the template.
     */
    public record Guards(EntityType<?> entity, BlockPos from, BlockPos to) {
        /** The most that a corner may be from that of the template, and the part's most layers. */
        private static final int FARTHEST = 63;
        static final int HIGHEST = 16;
        private static final Codec<Guards> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(Guards::entity),
                BlockPos.CODEC.fieldOf("from").forGetter(Guards::from),
                BlockPos.CODEC.fieldOf("to").forGetter(Guards::to)).apply(instance, Guards::new));

        private boolean isBounded() {
            return isOrdered(from.getX(), to.getX()) && isOrdered(from.getY(), to.getY()) && isOrdered(from.getZ(), to.getZ())
                    && to.getY() - from.getY() < HIGHEST;
        }

        private static boolean isOrdered(int from, int to) {
            return from >= 0 && from <= to && to <= FARTHEST;
        }
    }

    private final Holder<StructureTemplatePool> startPool;
    private final int size;
    private final int room;
    private final boolean offLava;
    private final Optional<Guards> guards;

    private GielinorStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool, int size, int room, boolean offLava,
            Optional<Guards> guards) {
        super(settings);
        this.startPool = startPool;
        this.size = size;
        this.room = room;
        this.offLava = offLava;
        this.guards = guards;
    }

    private static DataResult<GielinorStructure> check(GielinorStructure structure) {
        Guards guards = structure.guards.orElse(null);
        if (guards == null || guards.isBounded()) {
            return DataResult.success(structure);
        }
        return DataResult.error(() -> "Guards need a part of the first piece, from its lowest corner to its highest, with no number above "
                + Guards.FARTHEST + " and at most " + Guards.HIGHEST + " layers: not " + guards.from().toShortString() + " to " + guards.to().toShortString());
    }

    public Optional<Guards> guards() {
        return guards;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        BlockPos site = StructureSites.of(context, room, offLava).find(context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ());
        if (site == null) {
            return Optional.empty();
        }
        //? if >=26.1 {
        return JigsawPlacement.addPieces(context, startPool, Optional.of(WildycraftMod.id(ANCHOR)), size, site, false, Optional.empty(),
                new JigsawStructure.MaxDistance(REACH), PoolAliasLookup.EMPTY, DimensionPadding.ZERO, LiquidSettings.IGNORE_WATERLOGGING);
        //?} elif >=1.21 {
        /*return JigsawPlacement.addPieces(context, startPool, Optional.of(WildycraftMod.id(ANCHOR)), size, site, false, Optional.empty(),
                REACH, PoolAliasLookup.EMPTY, DimensionPadding.ZERO, LiquidSettings.IGNORE_WATERLOGGING);
        *///?} else {
        /*return JigsawPlacement.addPieces(context, startPool, Optional.of(WildycraftMod.id(ANCHOR)), size, site, false, Optional.empty(),
                REACH);
        *///?}
    }

    /** Finishes what the pieces have placed in one chunk. */
    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox chunkBox, ChunkPos chunkPos, PiecesContainer pieces) {
        ChunkAccess chunk = level.getChunk(chunkPos.getWorldPosition());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (StructurePiece piece : pieces.pieces()) {
            BoundingBox box = piece.getBoundingBox();
            if (!box.intersects(chunkBox)) {
                continue;
            }
            for (int x = Math.max(box.minX(), chunkBox.minX()); x <= Math.min(box.maxX(), chunkBox.maxX()); x++) {
                for (int z = Math.max(box.minZ(), chunkBox.minZ()); z <= Math.min(box.maxZ(), chunkBox.maxZ()); z++) {
                    support(level, pos, x, box.minY(), z);
                    join(chunk, pos.set(x, box.minY(), z), box.maxY());
                }
            }
        }
    }

    /** Caves and ravines know nothing of structures, so one may be open right below. */
    private static void support(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int lowest, int z) {
        if (!GroundBlocks.isSolid(level.getBlockState(pos.set(x, lowest, z)))) {
            return;
        }
        int bottom = Math.max(level.dimensionType().minY(), lowest - FOUNDATION);
        for (int y = lowest - 1; y >= bottom && !GroundBlocks.isSolid(level.getBlockState(pos.set(x, y, z))); y--) {
            level.setBlock(pos, GroundBlocks.SCORCHED.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Lets the game join walls, bars, fences and stairs of a column to what is beside them once the chunks around are there. Templates
     * do not know which way they are joined, as the blocks of a structure do not look at each other when they are placed.
     */
    static void join(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int top) {
        for (int y = pos.getY(); y <= top; y++) {
            BlockState state = chunk.getBlockState(pos.setY(y));
            Block block = state.getBlock();
            if (block instanceof StairBlock || block instanceof WallBlock || block instanceof CrossCollisionBlock) {
                chunk.markPosForPostprocessing(pos);
            }
        }
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
