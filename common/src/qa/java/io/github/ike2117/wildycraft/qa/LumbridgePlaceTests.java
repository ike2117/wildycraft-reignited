package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.LumbridgeCastleStructure;
import io.github.ike2117.wildycraft.world.LumbridgePlacement;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/** Where Lumbridge Castle stands: once in every world, with its gate on level ground and its quay in the river. */
final class LumbridgePlaceTests {
    private static final long RANDOM = 20_261_230L;
    private static final int SEEDS = 200;
    private static final int QUICK_SEEDS = 40;
    private static final int WATER = 62;
    /** Chunks from the origin in which there may only be one castle. */
    private static final int CHUNKS = 120;
    private static final int FAR = 6000;
    /** So many squares of their grid are searched for temples, from so many places on the way to one, and from this height. */
    private static final int TEMPLES = 10;
    private static final int STEPS = 24;
    private static final int HIGH = 1000;
    /** The boards of the landing, before the quay. */
    private static final int DECK_FROM = 23;
    private static final int DECK_TO = 25;
    private static final int DECK_NORTH = -15;
    private static final int DECK_SOUTH = -9;
    /** In every world, so many columns of 21 below them are water, and so many blocks of the river are left beyond the landing. */
    private static final int LEAST_WET = 11;
    private static final int RIVER = 10;
    private static final int WIDEST = 80;
    /** The quay's front stands in water in so many of its columns, of 31. */
    private static final int LEAST_QUAY = 13;

    /** Of the castle's own coordinates, the origin. */
    private static final BlockPos COURT = new BlockPos(5, 0, 0);

    private record Place(long seed, LumbridgeCastle castle, int shift, int wet, int quay, int river, List<String> flaws) {
    }

    private LumbridgePlaceTests() {
    }

    static void places(QaServerContext q) {
        q.server(() -> {
            isOnlyOne(GielinorMap.level(q));
            isLocated(GielinorMap.level(q));
            isClosest(q, GielinorMap.level(q));
            isMapped(GielinorMap.level(q));
            Holder<Structure> castle = LumbridgeCastle.holder(q.level());
            QaServerContext.check(q.level().getChunkSource().getGenerator().findNearestMapStructure(q.level(), HolderSet.direct(castle), BlockPos.ZERO, 1, false)
                    == null, "the castle is found in the Overworld");
            QaServerContext.check(q.level().getChunkSource().getGeneratorState().getPlacementsForStructure(castle).isEmpty(),
                    "the Overworld has a place for the castle");
        });
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        List<Long> seeds = LongStream.concat(LongStream.range(0, 8), new Random(RANDOM).longs(q.spec.exhaustive() ? SEEDS : QUICK_SEEDS)).boxed().toList();
        Map<Direction, Long> rivers = new EnumMap<>(Direction.class);
        List<Integer> shifts = new ArrayList<>();
        List<Integer> wet = new ArrayList<>();
        List<Integer> quays = new ArrayList<>();
        List<Integer> widths = new ArrayList<>();
        QaWork.inOrder(q, seeds, seed -> look(level, worlds.apply(seed), seed), place -> {
            QaServerContext.check(place.flaws().isEmpty(), "with seed " + place.seed() + " at " + place.castle().site() + ": " + place.flaws());
            rivers.putIfAbsent(place.castle().site().river(), place.seed());
            shifts.add(place.shift());
            wet.add(place.wet());
            quays.add(place.quay());
            widths.add(place.river());
        });
        q.note("in " + seeds.size() + " worlds (least, median, most): the castle is " + spread(shifts) + " blocks closer to the river than its ground, water is below "
                + spread(wet) + " of the landing's 21 columns and before " + spread(quays) + " of the quay's 31, and " + spread(widths) + " blocks of river are left; seeds by the way to the river: " + rivers);
        QaServerContext.equal(rivers.keySet(), Set.of(Direction.EAST), "ways that the castle is turned in some world");
    }

    private static String spread(List<Integer> values) {
        List<Integer> sorted = values.stream().sorted().toList();
        return sorted.get(0) + ", " + sorted.get(sorted.size() / 2) + ", " + sorted.get(sorted.size() - 1);
    }

    /** Looks at the placement alone, for all chunks around the origin. */
    private static void isOnlyOne(ServerLevel level) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        List<StructurePlacement> placements = state.getPlacementsForStructure(LumbridgeCastle.holder(level));
        QaServerContext.equal(placements.size(), 1, "placements of the castle");
        List<ChunkPos> chunks = new ArrayList<>();
        for (int i = 0; i < 4 * CHUNKS * CHUNKS; i++) {
            int x = i % (2 * CHUNKS) - CHUNKS;
            int z = i / (2 * CHUNKS) - CHUNKS;
            if (placements.get(0).isStructureChunk(state, x, z)) {
                chunks.add(new ChunkPos(x, z));
            }
        }
        QaServerContext.equal(chunks, List.of(LumbridgePlacement.chunk(Objects.requireNonNull(LumbridgeSite.find(level)))), "the chunks where a castle starts");
    }

    /** What /locate asks for, from close by and from farther away than it searches for other structures. */
    private static void isLocated(ServerLevel level) {
        LumbridgeCastle castle = LumbridgeCastle.find(level);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        for (BlockPos from : List.of(BlockPos.ZERO, new BlockPos(FAR, 0, -FAR), castle.at(0, 0, 0))) {
            var found = generator.findNearestMapStructure(level, HolderSet.direct(LumbridgeCastle.holder(level)), from, 1, false);
            QaServerContext.check(found != null && castle.box().isInside(found.getFirst()), "from " + from.toShortString() + " the castle is at " + found);
            QaServerContext.check(found.getSecond().equals(LumbridgeCastle.holder(level)), "another structure was found: " + found);
        }
        var both = HolderSet.direct(LumbridgeCastle.holder(level), LumbridgeCastle.structure(level, "chaos_temple"));
        var closest = generator.findNearestMapStructure(level, both, castle.at(0, 0, 0), 2, false);
        QaServerContext.check(closest != null && closest.getSecond().equals(LumbridgeCastle.holder(level)), "in its court, the closest structure is " + closest);
    }

    /**
     * On the way from the castle to a temple, whichever is closer is found when looking for both. That is so from any height, although the game
     * gives no height for the places it finds.
     */
    private static void isClosest(QaServerContext q, ServerLevel level) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        var temples = HolderSet.direct(LumbridgeCastle.structure(level, "chaos_temple"));
        var both = HolderSet.direct(LumbridgeCastle.holder(level), LumbridgeCastle.structure(level, "chaos_temple"));
        BlockPos castle = Objects.requireNonNull(LumbridgeSite.find(level)).middle().atY(0);
        var first = Objects.requireNonNull(generator.findNearestMapStructure(level, temples, castle, TEMPLES, false), "no temple around the castle");
        int castles = 0;
        for (int i = 0; i <= STEPS; i++) {
            BlockPos from = castle.offset((first.getFirst().getX() - castle.getX()) * i / STEPS, 0, (first.getFirst().getZ() - castle.getZ()) * i / STEPS);
            BlockPos temple = Objects.requireNonNull(generator.findNearestMapStructure(level, temples, from, TEMPLES, false), "no temple").getFirst();
            boolean isTemple = temple.atY(0).distSqr(from) <= castle.distSqr(from);
            castles += isTemple ? 0 : 1;
            for (int y : new int[] {0, LumbridgeSite.SURFACE, HIGH}) {
                var found = Objects.requireNonNull(generator.findNearestMapStructure(level, both, from.atY(y), TEMPLES, false), "nothing found");
                QaServerContext.equal(found.getFirst().atY(0), isTemple ? temple.atY(0) : castle, "the closest structure to " + from.atY(y).toShortString());
            }
        }
        q.note("on the way to the temple at " + first.getFirst().toShortString() + " the castle is closer in " + castles + " of " + (STEPS + 1) + " places");
        QaServerContext.check(castles > 0 && castles <= STEPS, "only one of the two is ever the closest");
    }

    /** Like other structures, it goes on one explorer's map only. */
    private static void isMapped(ServerLevel level) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        var castle = HolderSet.direct(LumbridgeCastle.holder(level));
        ChunkPos at = LumbridgePlacement.chunk(Objects.requireNonNull(LumbridgeSite.find(level)));
        StructureStart start = level.getChunk(at.getMinBlockX() >> 4, at.getMinBlockZ() >> 4, ChunkStatus.STRUCTURE_STARTS)
                .getStartForStructure(LumbridgeCastle.holder(level).value());
        // Not so if this has been tested in the same world before.
        boolean isNew = Objects.requireNonNull(start, "no castle").canBeReferenced();
        var found = generator.findNearestMapStructure(level, castle, BlockPos.ZERO, 1, true);
        QaServerContext.equal(found != null, isNew, "whether the first map leads to the castle");
        QaServerContext.check(generator.findNearestMapStructure(level, castle, BlockPos.ZERO, 1, true) == null, "a second map leads to the castle");
        QaServerContext.check(generator.findNearestMapStructure(level, castle, BlockPos.ZERO, 1, false) != null, "the castle on a map is not found any more");
    }

    /** What the game would build in a world that is not open. */
    private static Place look(ServerLevel level, RandomState state, long seed) {
        LumbridgeSite site = Objects.requireNonNull(LumbridgeSite.of(state.sampler()));
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        LumbridgeCastle castle = castle(level, state, seed, site);
        List<String> flaws = new ArrayList<>();
        if (castle.rotation().rotate(Direction.EAST) != site.river() || castle.rotation() != LumbridgeCastleStructure.rotation(site.river())) {
            flaws.add("it is turned by " + castle.rotation());
        }
        Ground ground = new Ground(QaServerCompat.fromY(level, 56), generator, state, castle);
        gate(ground, flaws);
        for (int z : new int[] {LumbridgeCastle.NORTH, 0, LumbridgeCastle.SOUTH}) {
            BlockPos gate = castle.at(LumbridgeCastle.WEST, 0, z);
            BlockPos posts = castle.at(LumbridgeCastle.EAST, 0, z);
            if (far(gate, site) > 8 || far(posts, site) > 8) {
                flaws.add("it is too many chunks from where it starts");
            }
        }
        int wet = 0;
        for (int x = DECK_FROM; x <= DECK_TO; x++) {
            wet += ground.wet(x, DECK_NORTH, DECK_SOUTH);
        }
        int quay = ground.wet(DECK_FROM, DECK_NORTH, -DECK_NORTH);
        int river = 0;
        while (river < WIDEST && ground.wet(DECK_TO + 1 + river, -12, -12) == 1) {
            river++;
        }
        if (wet < LEAST_WET || quay < LEAST_QUAY || river < RIVER) {
            flaws.add("water below " + wet + " columns of the landing and before " + quay + " of the quay, and " + river + " blocks of river beyond");
        }
        BlockPos anchor = castle.at(0, 0, 0);
        if (!anchor.atY(0).equals(COURT)) {
            flaws.add("its court is at " + anchor.toShortString());
        }
        return new Place(seed, castle, Math.abs(anchor.getX() - site.x()) + Math.abs(anchor.getZ() - site.z()), wet, quay, river, flaws);
    }

    /** The castle of a world that is not open. */
    static LumbridgeCastle castle(ServerLevel level, RandomState state, long seed, LumbridgeSite site) {
        return new LumbridgeCastle(site, (PoolElementStructurePiece) pieces(level, state, seed, LumbridgeCastle.holder(level), LumbridgePlacement.chunk(site)).get(0));
    }

    static List<StructurePiece> pieces(ServerLevel level, RandomState state, long seed, Holder<Structure> holder, ChunkPos chunk) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        Structure structure = holder.value();
        Optional<Structure.GenerationStub> stub = structure.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), generator,
                generator.getBiomeSource(), state, level.getStructureManager(), seed, chunk, level, structure.biomes()::contains));
        QaServerContext.check(stub.isPresent(), "nothing in the chunk " + chunk + " with seed " + seed);
        return stub.get().getPiecesBuilder().build().pieces();
    }

    private static int far(BlockPos pos, LumbridgeSite site) {
        return Math.max(Math.abs(SectionPos.blockToSectionCoord(pos.getX()) - SectionPos.blockToSectionCoord(site.x())),
                Math.abs(SectionPos.blockToSectionCoord(pos.getZ()) - SectionPos.blockToSectionCoord(site.z())));
    }

    private static void gate(Ground ground, List<String> flaws) {
        for (int z = LumbridgeCastle.NORTH; z <= LumbridgeCastle.SOUTH; z++) {
            for (int x = LumbridgeCastle.WEST - 1; x <= 0; x++) {
                int height = ground.height(x, z);
                if (height != LumbridgeSite.SURFACE) {
                    flaws.add("the ground is at " + height + " at " + x + ", " + z);
                }
            }
        }
    }

    /** The bare terrain around a castle. */
    private record Ground(LevelHeightAccessor level, ChunkGenerator generator, RandomState state, LumbridgeCastle castle) {
        int height(int x, int z) {
            BlockPos pos = castle.at(x, 0, z);
            return generator.getFirstOccupiedHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, state);
        }

        int wet(int x, int from, int to) {
            int wet = 0;
            for (int z = from; z <= to; z++) {
                wet += height(x, z) < WATER ? 1 : 0;
            }
            return wet;
        }
    }
}
