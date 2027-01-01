package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.compat.VillageWaystones;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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
 * a square and some lanes, away from Lumbridge, and a house is left out where the ground is too steep or too wet for it, or where it would touch another
 * building. {@link VillageGround} finishes what the pieces have placed.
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
    /** How far below or above a house's floor the ground may be at 5 x 5 places of it. */
    private static final int BELOW = 3;
    private static final int ABOVE = 5;
    private static final int SAMPLES = 5;
    private static final int FEWEST_HOUSES = 6;
    /** How often the pieces are drawn at most until no more than one house with an altar is among them. About one draw in three has more. */
    private static final int DRAWS = 12;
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
     * A village has one church or sanctuary at most. Leaving out a second one would leave a gap, so all pieces are drawn again instead. The game draws them from
     * the same row of random numbers, which goes on, so a world always gets the same villages. Only after the very last draw are they left out.
     */
    private void build(GenerationContext context, BlockPos middle, GroundCells land, int sea, GenerationStub first, StructurePiecesBuilder builder) {
        Optional<GenerationStub> stub = Optional.of(first);
        for (int draw = 1; draw <= DRAWS && stub.isPresent(); draw++) {
            List<StructurePiece> drawn = stub.get().getPiecesBuilder().build().pieces();
            List<StructurePiece> pieces = style.hasCliffs() ? VillageSlopes.reached(land, drawn) : drawn;
            List<StructurePiece> houses = houses(land, sea, pieces);
            List<StructurePiece> altars = houses.stream().filter(this::isOnlyOnce).toList();
            if (altars.size() <= 1 || draw == DRAWS) {
                altars.stream().skip(1).forEach(houses::remove);
                keep(pieces, houses, builder);
                return;
            }
            stub = pieces(context, middle);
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
     * Takes over the pieces of a village but for the houses that have no good ground or no room, and whoever would have appeared in those. None if few are
     * left. The building of the Waystones mod is always kept, as in vanilla's villages, and is not one of the houses.
     */
    private static void keep(List<StructurePiece> pieces, List<StructurePiece> houses, StructurePiecesBuilder builder) {
        if (houses.size() < FEWEST_HOUSES) {
            return;
        }
        List<BoundingBox> left = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            StructurePiece piece = pieces.get(i);
            BoundingBox box = piece.getBoundingBox();
            if (isHouse(pieces, i) && !houses.contains(piece)) {
                left.add(box);
            } else if (left.stream().noneMatch(house -> house.isInside(box.minX(), box.minY(), box.minZ()))) {
                builder.addPiece(piece);
            }
        }
    }

    /**
     * The houses that stay. The game may set two buildings wall to wall, which can shut a player in between them, as each is only open at its own edge. So
     * where there is no free block between two houses, the larger one stays, such as the one with the altar, and none stays that touches the square or a waystone's
     * building. Those two are open on all sides and may touch each other.
     */
    private List<StructurePiece> houses(GroundCells land, int sea, List<StructurePiece> pieces) {
        List<StructurePiece> asked = new ArrayList<>();
        List<BoundingBox> standing = new ArrayList<>();
        List<BoundingBox> lanes = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            StructurePiece piece = pieces.get(i);
            if (isHouse(pieces, i)) {
                asked.add(piece);
            } else if (isBuilding(piece)) {
                standing.add(piece.getBoundingBox());
            } else if (!isRigid(piece)) {
                lanes.add(piece.getBoundingBox());
            }
        }
        asked.sort(Comparator.comparingInt(house -> -house.getBoundingBox().getXSpan() * house.getBoundingBox().getZSpan()));
        List<StructurePiece> houses = new ArrayList<>();
        for (StructurePiece house : asked) {
            BoundingBox box = house.getBoundingBox();
            if (standing.stream().noneMatch(other -> touches(box, other)) && fits(land, sea, box) && !isInWay(land, lanes, house)) {
                houses.add(house);
                standing.add(box);
            }
        }
        return houses;
    }

    private boolean isInWay(GroundCells land, List<BoundingBox> lanes, StructurePiece house) {
        return style.hasCliffs() && (VillageSlopes.isOnLane(lanes, house.getBoundingBox()) || VillageSlopes.isBelowLane(land, lanes, house));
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

    private static boolean fits(GroundCells land, int sea, BoundingBox box) {
        for (int i = 0; i < SAMPLES * SAMPLES; i++) {
            int x = box.minX() + (box.getXSpan() - 1) * (i % SAMPLES) / (SAMPLES - 1);
            int z = box.minZ() + (box.getZSpan() - 1) * (i / SAMPLES) / (SAMPLES - 1);
            int height = land.height(x, z);
            if (height <= sea || height - 1 < box.minY() - BELOW || height - 1 > box.minY() + ABOVE) {
                return false;
            }
        }
        return true;
    }

    /** Whether a piece stands level, like houses do. Lanes take the height of the ground in every column. */
    static boolean isRigid(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece part && part.getElement().getProjection() == StructureTemplatePool.Projection.RIGID;
    }

    private boolean isOnlyOnce(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece part && part.getElement().toString().contains(style.onlyOnce());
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
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
