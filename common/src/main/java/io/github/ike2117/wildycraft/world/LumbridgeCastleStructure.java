package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
//? if >=1.21 {
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
//?}
import org.jetbrains.annotations.Nullable;

/**
 * Lumbridge Castle, a single template on the {@link LumbridgeSite ground} that every world keeps free for it. Its quay faces the river and
 * stands in the water, so the castle is as much closer to that than the middle of the ground as the bank is wide.
 *
 * <p>Positions in the template count from its jigsaw block "anchor", which is one of the ground's highest blocks. The river is towards +X there,
 * see {@code tools/gielinor/lumbridge_castle.py}.
 */
public final class LumbridgeCastleStructure extends Structure {
    static final MapCodec<LumbridgeCastleStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool)).apply(instance, LumbridgeCastleStructure::new));
    //? if >=1.21 {
    static final StructureType<LumbridgeCastleStructure> TYPE = () -> CODEC;
    //?} else {
    /*private static final com.mojang.serialization.Codec<LumbridgeCastleStructure> WHOLE = CODEC.codec();
    static final StructureType<LumbridgeCastleStructure> TYPE = () -> WHOLE;
    *///?}

    /** In the template: the outer face of the quay, the posts of the landing before it, and how far both reach along the river. */
    private static final int QUAY = 22;
    private static final int POSTS = 25;
    private static final int QUAY_END = 15;
    private static final int LANDING_FROM = -15;
    private static final int LANDING_TO = -9;
    /** How far the anchor may be from the middle of the ground. Even then it is inside of the square, and the gate still on level ground. */
    private static final int CLOSEST = 12;
    private static final int MOST = 22;
    /** The farthest that the castle may reach from the middle of the ground. */
    static final int FARTHEST = MOST + POSTS;
    /** The Y of the river's highest block, and a cell boundary just below it for height queries that only distinguish wet from dry. */
    private static final int WATER = 62;
    private static final int WATER_FLOOR = 56;
    /** The bank is looked at in every third column, and for so many blocks beyond the square. */
    private static final int STEP = 3;
    private static final int LONGEST_BANK = 24;
    /** As much belongs to other structures, whose ground the game shapes that far out. Lakes and trees stay away from it, and monsters. */
    private static final int AROUND = 12;

    /** Where the Chronicle sets players down, the first free block in the middle of the court's paving: in the template, and from its anchor. */
    private static final BlockPos ARRIVAL = new BlockPos(17, 10, 19);
    private static final int ARRIVAL_FROM_ANCHOR = -5;

    private final Holder<StructureTemplatePool> startPool;

    private LumbridgeCastleStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool) {
        super(settings);
        this.startPool = startPool;
    }

    /** How the template is turned for a river on one side. */
    public static Rotation rotation(Direction river) {
        return switch (river) {
            case SOUTH -> Rotation.CLOCKWISE_90;
            case WEST -> Rotation.CLOCKWISE_180;
            case NORTH -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** The place for those who arrive, or null if this world has no castle, as it is older or a data pack took it away. Loads no more than the chunk's structures. */
    public static @Nullable BlockPos arrival(ServerLevel level, LumbridgeSite site) {
        ChunkPos at = LumbridgePlacement.chunk(site);
        ChunkAccess chunk = level.getChunk(at.getMinBlockX() >> 4, at.getMinBlockZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
        for (Map.Entry<Structure, StructureStart> each : chunk.getAllStarts().entrySet()) {
            List<StructurePiece> pieces = each.getValue().getPieces();
            if (each.getKey() instanceof LumbridgeCastleStructure && !pieces.isEmpty() && pieces.get(0) instanceof PoolElementStructurePiece castle) {
                return StructureTemplate.transform(ARRIVAL, Mirror.NONE, castle.getRotation(), BlockPos.ZERO).offset(castle.getPosition());
            }
        }
        return null;
    }

    /** No more than 5 blocks from that place, without asking whether there is a castle. */
    public static BlockPos aroundArrival(LumbridgeSite site) {
        return site.middle().relative(site.river(), (CLOSEST + MOST) / 2 + ARRIVAL_FROM_ANCHOR);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        LumbridgeSite site = LumbridgeSite.of(context.randomState().sampler());
        if (site == null || !LumbridgePlacement.chunk(site).equals(context.chunkPos())) {
            return Optional.empty();
        }
        Rotation rotation = rotation(site.river());
        StructureTemplateManager templates = context.structureTemplateManager();
        StructurePoolElement castle = startPool.value().getRandomTemplate(context.random());
        BlockPos inside = anchor(castle, templates, rotation, context.random());
        if (inside == null) {
            WildycraftMod.LOGGER.error("Lumbridge Castle is missing, as the first piece of its pool has no jigsaw block {}", WildycraftMod.id(GielinorStructure.ANCHOR));
            return Optional.empty();
        }
        BlockPos place = anchor(context, site);
        BlockPos corner = place.subtract(inside);
        BoundingBox box = castle.getBoundingBox(templates, corner, rotation);
        //? if >=1.21 {
        return Optional.of(new GenerationStub(place, builder -> builder.addPiece(new PoolElementStructurePiece(templates, castle, corner,
                castle.getGroundLevelDelta(), rotation, box, LiquidSettings.IGNORE_WATERLOGGING))));
        //?} else {
        /*return Optional.of(new GenerationStub(place, builder -> builder.addPiece(new PoolElementStructurePiece(templates, castle, corner,
                castle.getGroundLevelDelta(), rotation, box))));
        *///?}
    }

    /** Where the anchor is in the world. The bridge beside the castle counts from it, too. */
    static BlockPos anchor(GenerationContext context, LumbridgeSite site) {
        return new BlockPos(site.x(), LumbridgeSite.SURFACE, site.z()).relative(site.river(), shift(context, site));
    }

    /** Where the anchor is, from the corner of the turned template. */
    private static @Nullable BlockPos anchor(StructurePoolElement castle, StructureTemplateManager templates, Rotation rotation, RandomSource random) {
        //? if >=26.1 {
        List<StructureTemplate.JigsawBlockInfo> jigsaws = castle.getShuffledJigsawBlocks(templates, BlockPos.ZERO, rotation, random);
        for (StructureTemplate.JigsawBlockInfo jigsaw : jigsaws) {
            if (jigsaw.name().equals(WildycraftMod.id(GielinorStructure.ANCHOR))) {
                return jigsaw.info().pos();
            }
        }
        //?} else {
        /*String name = WildycraftMod.id(GielinorStructure.ANCHOR).toString();
        List<StructureTemplate.StructureBlockInfo> jigsaws = castle.getShuffledJigsawBlocks(templates, BlockPos.ZERO, rotation, random);
        for (StructureTemplate.StructureBlockInfo jigsaw : jigsaws) {
            if (jigsaw.nbt() != null && name.equals(jigsaw.nbt().getString("name"))) {
                return jigsaw.pos();
            }
        }
        *///?}
        return null;
    }

    /** How many blocks closer to the river than the middle of the ground the anchor lies, so that the quay stands in the water and so do the landing's posts. */
    private static int shift(GenerationContext context, LumbridgeSite site) {
        int[] quay = shores(context, site, -QUAY_END, QUAY_END);
        // The landing's columns (-15..-9) are the first part of the quay's (-15..15), so no column is measured twice.
        int[] landing = Arrays.copyOfRange(quay, (LANDING_FROM + QUAY_END) / STEP, (LANDING_TO + QUAY_END) / STEP + 1);
        Arrays.sort(quay);
        Arrays.sort(landing);
        int shore = Math.max(quay[quay.length / 2], landing[landing.length / 2]);
        return Mth.clamp(shore + 1 - QUAY, CLOSEST, MOST);
    }

    /** How far from the middle of the ground the water begins in each sampled column along the river. */
    private static int[] shores(GenerationContext context, LumbridgeSite site, int from, int to) {
        Direction river = site.river();
        Direction along = river.getClockWise();
        LevelHeightAccessor height = aboveWater(context.heightAccessor());
        int[] shores = new int[(to - from) / STEP + 1];
        for (int i = 0; i < shores.length; i++) {
            int aside = from + i * STEP;
            int out = LumbridgeSite.HALF;
            while (out < LumbridgeSite.HALF + LONGEST_BANK && !isWet(context, height,
                    site.x() + river.getStepX() * out + along.getStepX() * aside,
                    site.z() + river.getStepZ() * out + along.getStepZ() * aside)) {
                out++;
            }
            shores[i] = out;
        }
        return shores;
    }

    private static boolean isWet(GenerationContext context, LevelHeightAccessor height, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, context.randomState()) < WATER;
    }

    /** Cuts off cells below the riverbed for terrain queries that only care about water level and above. */
    static LevelHeightAccessor aboveWater(LevelHeightAccessor level) {
        //? if >=26.1 {
        int min = level.getMinY();
        //?} else {
        /*int min = level.getMinBuildHeight();
        *///?}
        int top = min + level.getHeight();
        int floor = Math.max(min, WATER_FLOOR);
        return floor >= top ? level : LevelHeightAccessor.create(floor, top - floor);
    }

    /** The game does this for structures whose ground it shapes. Here that would fill up the river, but {@link NearbyStructures} relies on it. */
    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return super.adjustBoundingBox(box).inflatedBy(AROUND);
    }

    /** Finishes what the template has placed in one chunk. */
    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox chunkBox, ChunkPos chunkPos, PiecesContainer pieces) {
        ChunkAccess chunk = level.getChunk(chunkPos.getWorldPosition());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (StructurePiece piece : pieces.pieces()) {
            BoundingBox box = piece.getBoundingBox();
            for (int x = Math.max(box.minX(), chunkBox.minX()); x <= Math.min(box.maxX(), chunkBox.maxX()); x++) {
                for (int z = Math.max(box.minZ(), chunkBox.minZ()); z <= Math.min(box.maxZ(), chunkBox.maxZ()); z++) {
                    support(level, pos.set(x, box.minY(), z));
                    GielinorStructure.join(chunk, pos.set(x, box.minY(), z), box.maxY());
                }
            }
        }
    }

    /**
     * The template has the foundations of all that stands on the ground, down to its lowest layer. This leads them on to the bed of the river. Where the
     * castle only hangs over that, the lowest layer has nothing.
     */
    private static void support(WorldGenLevel level, BlockPos.MutableBlockPos pos) {
        BlockState lowest = level.getBlockState(pos);
        if (!GroundBlocks.isSolid(lowest)) {
            return;
        }
        int bottom = Math.max(level.dimensionType().minY(), pos.getY() - GielinorStructure.FOUNDATION);
        BlockState more = lowest.is(Blocks.SPRUCE_LOG) || lowest.is(Blocks.DIRT) || lowest.is(Blocks.MOSSY_COBBLESTONE) ? lowest
                : Blocks.COBBLESTONE.defaultBlockState();
        for (int y = pos.getY() - 1; y >= bottom && !GroundBlocks.isEarth(level.getBlockState(pos.setY(y))); y--) {
            level.setBlock(pos, more, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
