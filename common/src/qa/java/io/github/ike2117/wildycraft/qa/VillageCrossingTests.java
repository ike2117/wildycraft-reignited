package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
//? if >=1.21 {
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
//?}
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * A lane of Morytania's villages that goes down a slope, over water and up again, where two chunks meet. The land is made up, high over the test arena, so that
 * the same lane can be laid twice, with either chunk first. All of it is gone before anything can flow or fall. Server-safe.
 */
final class VillageCrossingTests {
    private static final VillageKind KIND = VillageKind.MORYTANIA;
    private static final Block PATH = Blocks.GRAY_CONCRETE_POWDER;
    private static final String LANE = "streets/straight_01";
    private static final int LONG = 17;
    private static final int WIDE = 7;
    /** Where the lane lies in its first chunk. Its row 8 is the first of the second chunk. */
    private static final int ASIDE = 4;
    private static final int BEFORE = 8;
    private static final int FIRST_CHUNK = 40;
    private static final int APART = 5;
    /** The first free block over the water, and what is built and looked at around that. */
    private static final int SHORE = 40;
    private static final int DEEP = 2;
    private static final int THICK = 8;
    private static final int HIGH = 20;
    private static final int RIM = 3;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** The rows of the lane that are water, from the first to the last. */
    private record Pond(int first, int last) {
        boolean has(int row) {
            return row >= first && row <= last;
        }

        /** The first free block over a row. The shore is level for three rows, and from there the land rises by one in two. */
        int top(int row) {
            int away = Math.max(first - row, row - last);
            return SHORE + Math.max(0, (away - 2) / 2);
        }
    }

    /** One lane on land of its own. */
    private record Site(ServerLevel level, int chunkX, Pond pond) {
        int x() {
            return (chunkX << 4) + ASIDE;
        }

        int z() {
            return (FIRST_CHUNK << 4) + BEFORE;
        }

        Iterable<BlockPos> around() {
            return BlockPos.betweenClosed(x() - RIM, SHORE - THICK, z() - RIM, x() + WIDE + RIM, SHORE + HIGH, z() + LONG + RIM);
        }

        void build() {
            for (BlockPos pos : around()) {
                int row = pos.getZ() - z();
                int top = pond.top(row);
                if (pos.getY() < top) {
                    boolean isWater = pond.has(row) && pos.getY() >= top - DEEP;
                    set(pos, (isWater ? Blocks.WATER : pos.getY() == top - 1 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
                }
            }
            // As before any feature: the land's heights stay what they are now.
            for (int i = 0; i < 12; i++) {
                Heightmap.primeHeightmaps(level.getChunk(chunkX - 1 + i % 3, FIRST_CHUNK - 1 + i / 3), EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG));
            }
        }

        void clear() {
            around().forEach(pos -> set(pos, Blocks.AIR.defaultBlockState()));
        }

        /** The game also says no to a block that is there already. */
        private void set(BlockPos pos, BlockState state) {
            boolean isSet = level.setBlock(pos, state, QUIET);
            QaServerContext.check(isSet || level.getBlockState(pos).equals(state), "cannot set " + state + " at " + pos.toShortString());
        }

        void lay(Structure village, StructurePoolElement lane, boolean isReversed) {
            BlockPos corner = new BlockPos(x(), pond.top(0) - 1, z());
            BoundingBox box = lane.getBoundingBox(level.getStructureManager(), corner, Rotation.NONE);
            //? if >=1.21 {
            PoolElementStructurePiece piece = new PoolElementStructurePiece(level.getStructureManager(), lane, corner, 1, Rotation.NONE, box, LiquidSettings.IGNORE_WATERLOGGING);
            //?} else {
            /*PoolElementStructurePiece piece = new PoolElementStructurePiece(level.getStructureManager(), lane, corner, 1, Rotation.NONE, box);
            *///?}
            StructureStart start = new StructureStart(village, new ChunkPos(chunkX, FIRST_CHUNK), 0, new PiecesContainer(List.of(piece)));
            int lowest = level.dimensionType().minY();
            int highest = lowest + level.dimensionType().height() - 1;
            for (int i = 0; i < 2; i++) {
                ChunkPos chunk = new ChunkPos(chunkX, FIRST_CHUNK + (isReversed ? 1 - i : i));
                start.placeInChunk(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(i),
                        new BoundingBox(chunk.getMinBlockX(), lowest, chunk.getMinBlockZ(), chunk.getMaxBlockX(), highest, chunk.getMaxBlockZ()), chunk);
            }
        }

        List<BlockState> blocks() {
            List<BlockState> blocks = new ArrayList<>();
            around().forEach(pos -> blocks.add(level.getBlockState(pos)));
            return blocks;
        }
    }

    private VillageCrossingTests() {
    }

    static void morytania(QaServerContext q) {
        ServerLevel gielinor = q.server(() -> GielinorMap.level(q));
        StructurePoolElement lane = q.server(() -> GielinorVillage.closest(gielinor, KIND, village -> village.lanes().stream().anyMatch(VillageCrossingTests::isOurs)))
                .lanes().stream().filter(VillageCrossingTests::isOurs).findFirst().orElseThrow().getElement();
        // Water from the border on, up to the border, and across it.
        List<Pond> ponds = List.of(new Pond(BEFORE, 11), new Pond(4, BEFORE - 1), new Pond(6, 9));
        q.server(() -> {
            Structure village = LumbridgeCastle.structure(gielinor, KIND.id).value();
            for (int i = 0; i < ponds.size(); i++) {
                Site site = new Site(q.level(), FIRST_CHUNK + 2 * i * APART, ponds.get(i));
                Site other = new Site(q.level(), site.chunkX() + APART, ponds.get(i));
                List<BlockState> blocks = laid(q, site, village, lane, false);
                List<BlockState> reversed = laid(q, other, village, lane, true);
                isSame(site, blocks, reversed);
            }
        });
    }

    private static boolean isOurs(PoolElementStructurePiece piece) {
        return GielinorVillage.name(piece).equals(LANE);
    }

    private static List<BlockState> laid(QaServerContext q, Site site, Structure village, StructurePoolElement lane, boolean isReversed) {
        try {
            site.build();
            site.lay(village, lane, isReversed);
            String what = "over " + site.pond() + (isReversed ? " with the second chunk first" : "");
            q.note(crosses(site, what) + " columns of boards " + what);
            staysDry(site, what);
            return site.blocks();
        } finally {
            site.clear();
        }
    }

    /** Every column of track over water is of boards, at the height of the water and not at that of the piece. Returns how many there are. */
    private static int crosses(Site site, String what) {
        StructureTemplate template = site.level().getStructureManager().getOrCreate(WildycraftMod.id(KIND.id + "/" + LANE));
        List<String> wrong = new ArrayList<>();
        int boards = 0;
        for (StructureTemplate.StructureBlockInfo found : template.filterBlocks(new BlockPos(site.x(), 0, site.z()), new StructurePlaceSettings(), PATH)) {
            if (!site.pond().has(found.pos().getZ() - site.z())) {
                continue;
            }
            BlockState state = site.level().getBlockState(found.pos().atY(SHORE - 1));
            boards++;
            if (!state.is(KIND.lanes.boards().get())) {
                wrong.add(found.pos().toShortString() + " " + QaServerContext.id(state));
            }
        }
        QaServerContext.check(boards >= WIDE, "only " + boards + " columns of the lane are " + what);
        QaServerContext.check(wrong.isEmpty(), wrong.size() + " of " + boards + " columns " + what + " have no boards: " + wrong);
        return boards;
    }

    /** No path touches water or has hardened, but it goes on right up to the boards, also where those are in the other chunk. */
    private static void staysDry(Site site, String what) {
        List<String> wet = new ArrayList<>();
        Set<Integer> rows = new HashSet<>();
        for (BlockPos pos : site.around()) {
            BlockState state = site.level().getBlockState(pos);
            QaServerContext.check(!state.is(Blocks.GRAY_CONCRETE), "the path has hardened " + what + " at " + pos.toShortString());
            if (!state.is(PATH)) {
                continue;
            }
            rows.add(pos.getZ() - site.z());
            for (Direction way : Direction.values()) {
                if (way != Direction.DOWN && site.level().getFluidState(pos.relative(way)).is(FluidTags.WATER)) {
                    wet.add(pos.toShortString() + " " + way);
                }
            }
        }
        QaServerContext.check(wet.isEmpty(), wet.size() + " blocks of path touch water " + what + ": " + wet);
        QaServerContext.check(rows.contains(site.pond().first() - 1) && rows.contains(site.pond().last() + 1), "the path does not reach the boards " + what + ", only rows " + rows);
    }

    private static void isSame(Site site, List<BlockState> blocks, List<BlockState> reversed) {
        List<String> different = new ArrayList<>();
        int i = 0;
        for (BlockPos pos : site.around()) {
            if (!blocks.get(i).equals(reversed.get(i))) {
                different.add(pos.toShortString() + " " + blocks.get(i) + " or " + reversed.get(i));
            }
            i++;
        }
        QaServerContext.check(different.isEmpty(), different.size() + " blocks over " + site.pond() + " depend on which chunk comes first: " + different);
    }
}
