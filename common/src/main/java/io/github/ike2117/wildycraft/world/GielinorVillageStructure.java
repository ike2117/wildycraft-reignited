package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.compat.VillageWaystones;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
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
 * A village of Gielinor. Its pieces are joined at random like those of vanilla's villages, but it only begins where the land is dry and even enough for
 * a square and some lanes, away from Lumbridge. {@link VillagePlan} says where each piece may be, and {@link VillageGround} finishes what the pieces have placed.
 */
public final class GielinorVillageStructure extends Structure {
    /** From the middle to where a piece may end. With the 12 blocks around it that the game shapes, this has to stay within 8 chunks. */
    private static final int MOST_DISTANCE = 112;
    private static final int MOST_PIECES_DEEP = 7;
    static final MapCodec<GielinorVillageStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool),
            Codec.intRange(0, MOST_PIECES_DEEP).fieldOf("size").forGetter(structure -> structure.size),
            Codec.intRange(1, MOST_DISTANCE).fieldOf("max_distance_from_center").forGetter(structure -> structure.reach),
            VillageStyle.CODEC.optionalFieldOf("style", VillageStyle.MISTHALIN).forGetter(structure -> structure.style))
            .apply(instance, GielinorVillageStructure::new));
    //? if >=1.21 {
    static final StructureType<GielinorVillageStructure> TYPE = () -> CODEC;
    //?} else {
    /*private static final Codec<GielinorVillageStructure> WHOLE = CODEC.codec();
    static final StructureType<GielinorVillageStructure> TYPE = () -> WHOLE;
    *///?}

    /** So far from the middle of Lumbridge's ground. The castle, its bridge and its paths reach up to 170 blocks, and a village 108. */
    private static final int OFF_LUMBRIDGE = 320;
    /** The square begins at the place that chance picked, so its middle may be this much closer. */
    private static final int SQUARE_ASIDE = 13;
    /** The ground of the square: a grid of 5 x 5 places so many blocks apart, which differ by no more than this. */
    private static final int SQUARE_APART = 4;
    private static final int SQUARE_UNEVEN = 5;
    /** Rings around it, in blocks, on which 8 places each are looked at. So many of the 16 have to be dry and close to the square's height. */
    private static final int[] RINGS = {28, 56};
    private static final int GOOD_AROUND = 12;
    /** Of the outer ring's 8 places, so many have to be in the village's own land. */
    private static final int BIOME_AROUND = 5;
    private static final int OFF_WILDERNESS = 100;
    private static final int AROUND_UNEVEN = 9;
    private static final int SAMPLES = 5;
    private static final int FEWEST_HOUSES = 6;
    /** How often the pieces are drawn at most until there are enough houses. */
    private static final int DRAWS = 4;
    /** In the names that the pieces of an abandoned village print. Each of them has it, as they only join each other. */
    private static final String ABANDONED = "_village/zombie/";
    /** Pieces that are not wider are villagers and animals. */
    private static final int SMALL = 3;

    private final Holder<StructureTemplatePool> startPool;
    private final int size;
    private final int reach;
    private final VillageStyle style;

    private GielinorVillageStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool, int size, int reach, VillageStyle style) {
        super(settings);
        this.startPool = startPool;
        this.size = size;
        this.reach = reach;
        this.style = style;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        LumbridgeSite lumbridge = LumbridgeSite.of(context.randomState().sampler());
        if (lumbridge != null && Math.hypot(x - lumbridge.x(), z - lumbridge.z()) < OFF_LUMBRIDGE + SQUARE_ASIDE || !isInBiome(context, x, z)) {
            return Optional.empty();
        }
        GroundCells land = new GroundCells(context.chunkGenerator(), context.randomState(), context.heightAccessor());
        int sea = context.chunkGenerator().getSeaLevel();
        if (!isGood(land, sea, x, z)) {
            return Optional.empty();
        }
        BlockPos middle = new BlockPos(x, 0, z);
        return pieces(context, middle).map(stub -> new GenerationStub(stub.position(), builder -> build(context, middle, land, sea, stub, builder)));
    }

    /**
     * Joins the pieces as {@link VillagePlan} lets the game do it. If few houses found a place, all is drawn again. The game draws from the same row of random
     * numbers, which goes on, so a world always gets the same villages.
     */
    private void build(GenerationContext context, BlockPos middle, GroundCells land, int sea, GenerationStub first, StructurePiecesBuilder builder) {
        Optional<GenerationStub> stub = Optional.of(first);
        for (int draw = 1; draw <= DRAWS && stub.isPresent(); draw++) {
            GenerationStub drawn = stub.get();
            BlockPos start = drawn.position();
            List<StructurePiece> joined = new VillagePlan(land, sea, style.onlyOnce(), size, start, reach).during(() -> drawn.getPiecesBuilder().build().pieces());
            List<StructurePiece> pieces = VillageEnds.trimmed(context.structureTemplateManager(), without(joined, besideWaystones(joined)));
            if (IntStream.range(0, pieces.size()).filter(i -> isHouse(pieces, i)).count() >= FEWEST_HOUSES) {
                pieces.forEach(builder::addPiece);
                return;
            }
            stub = draw < DRAWS ? pieces(context, middle) : Optional.empty();
        }
    }

    private Optional<GenerationStub> pieces(GenerationContext context, BlockPos middle) {
        Optional<Heightmap.Types> surface = Optional.of(Heightmap.Types.WORLD_SURFACE_WG);
        //? if >=26.1 {
        return JigsawPlacement.addPieces(context, startPool, Optional.empty(), size, middle, true, surface,
                new JigsawStructure.MaxDistance(reach), PoolAliasLookup.EMPTY, DimensionPadding.ZERO, LiquidSettings.IGNORE_WATERLOGGING);
        //?} elif >=1.21 {
        /*return JigsawPlacement.addPieces(context, startPool, Optional.empty(), size, middle, true, surface,
                reach, PoolAliasLookup.EMPTY, DimensionPadding.ZERO, LiquidSettings.IGNORE_WATERLOGGING);
        *///?} else {
        /*return JigsawPlacement.addPieces(context, startPool, Optional.empty(), size, middle, true, surface, reach);
        *///?}
    }

    /**
     * The middle, and most of 8 places around it: the game itself only asks about the middle, but lands such as Misthalin's plains are often narrow. The Wilderness, with
     * its lava and its scorched ground, has to be farther away than any house.
     */
    private static boolean isInBiome(GenerationContext context, int x, int z) {
        if (!context.validBiome().test(biome(context, x, z))) {
            return false;
        }
        int inside = 0;
        for (int i = 0; i < 8; i++) {
            Holder<Biome> near = biome(context, around(x, RINGS[1], i, true), around(z, RINGS[1], i, false));
            if (isWilderness(near) || isWilderness(biome(context, around(x, OFF_WILDERNESS, i, true), around(z, OFF_WILDERNESS, i, false)))) {
                return false;
            }
            inside += context.validBiome().test(near) ? 1 : 0;
        }
        return inside >= BIOME_AROUND;
    }

    private static Holder<Biome> biome(GenerationContext context, int x, int z) {
        return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(context.chunkGenerator().getSeaLevel()), QuartPos.fromBlock(z),
                context.randomState().sampler());
    }

    private static boolean isWilderness(Holder<Biome> biome) {
        return biome.is(GielinorBiome.WILDERNESS.key()) || biome.is(GielinorBiome.WILDERNESS_VOLCANIC.key());
    }

    /** One of 8 places on a ring, along X or Z. */
    private static int around(int middle, int ring, int index, boolean alongX) {
        double angle = Math.PI * index / 4;
        return middle + (int) Math.round(ring * (alongX ? StrictMath.cos(angle) : StrictMath.sin(angle)));
    }

    private static boolean isGood(GroundCells land, int sea, int x, int z) {
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int i = 0; i < SAMPLES * SAMPLES; i++) {
            int height = land.height(x + (i % SAMPLES - SAMPLES / 2) * SQUARE_APART, z + (i / SAMPLES - SAMPLES / 2) * SQUARE_APART);
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
            if (lowest <= sea || highest - lowest > SQUARE_UNEVEN) {
                return false;
            }
        }
        int middle = (lowest + highest) / 2;
        int good = 0;
        for (int i = 0; i < 8 * RINGS.length; i++) {
            int height = land.height(around(x, RINGS[i / 8], i % 8, true), around(z, RINGS[i / 8], i % 8, false));
            good += height > sea && Math.abs(height - middle) <= AROUND_UNEVEN ? 1 : 0;
        }
        return good >= GOOD_AROUND;
    }

    /**
     * The pieces of a village but for some houses, and whoever would have appeared in those. The building of the Waystones mod is always kept, as in
     * vanilla's villages, and is not one of the houses.
     */
    private static List<StructurePiece> without(List<StructurePiece> pieces, List<StructurePiece> houses) {
        return pieces.stream().filter(piece -> {
            BoundingBox box = piece.getBoundingBox();
            return houses.stream().noneMatch(house -> house.getBoundingBox().isInside(box.minX(), box.minY(), box.minZ()));
        }).toList();
    }

    /**
     * The houses that touch a waystone's building, be it only at their corners. Each house is only open at its own edge, so a player could get shut in between
     * them. {@link VillagePlan} sees to the houses themselves, but does not hear of what other mods add.
     */
    private static List<StructurePiece> besideWaystones(List<StructurePiece> pieces) {
        List<BoundingBox> waystones = pieces.stream().filter(GielinorVillageStructure::isWaystone).map(StructurePiece::getBoundingBox).toList();
        return IntStream.range(0, pieces.size()).filter(i -> isHouse(pieces, i)).mapToObj(pieces::get)
                .filter(house -> waystones.stream().anyMatch(waystone -> touches(house.getBoundingBox(), waystone))).toList();
    }

    /** Whether no free block is between two buildings, be it only at their corners, however high they stand. */
    private static boolean touches(BoundingBox one, BoundingBox other) {
        return one.intersects(other.minX() - 1, other.minZ() - 1, other.maxX() + 1, other.maxZ() + 1);
    }

    /** The first piece is the square. */
    private static boolean isHouse(List<StructurePiece> pieces, int index) {
        return index > 0 && isBuilding(pieces.get(index)) && !isWaystone(pieces.get(index));
    }

    private static boolean isBuilding(StructurePiece piece) {
        return isRigid(piece) && !isSmall(piece.getBoundingBox());
    }

    /** A villager or an animal. A camel's piece is longer than it is wide, whichever way it lies. */
    private static boolean isSmall(BoundingBox box) {
        return Math.max(box.getXSpan(), box.getZSpan()) <= SMALL;
    }

    /** Whether a piece stands level, like houses do. Lanes take the height of the ground in every column. */
    static boolean isRigid(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece part && part.getElement().getProjection() == StructureTemplatePool.Projection.RIGID;
    }

    /** Whether only zombies live there, by the square, which is the first piece. */
    private static boolean isAbandoned(List<StructurePiece> pieces) {
        return !pieces.isEmpty() && pieces.get(0) instanceof PoolElementStructurePiece part && part.getElement().toString().contains(ABANDONED);
    }

    private static boolean isWaystone(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece part && VillageWaystones.isWaystone(part.getElement());
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox chunkBox, ChunkPos chunkPos, PiecesContainer pieces) {
        VillageGround ground = new VillageGround(level, level.getChunk(chunkPos.getWorldPosition()), chunkBox,
                new VillageLanes(level, pieces.pieces(), chunkBox, style), style, isAbandoned(pieces.pieces()));
        for (StructurePiece piece : pieces.pieces()) {
            BoundingBox box = piece.getBoundingBox();
            if (box.intersects(chunkBox) && !isSmall(box)) {
                ground.finish(box, isRigid(piece));
            }
        }
        if (!style.hasPowderTrack()) {
            return;
        }
        GroundCells natural = new GroundCells(generator, level.getLevel().getChunkSource().randomState(), level);
        for (StructurePiece piece : pieces.pieces()) {
            BoundingBox box = piece.getBoundingBox();
            if (box.intersects(chunkBox) && !isSmall(box)) {
                ground.settle(box, isRigid(piece), natural);
            }
        }
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
