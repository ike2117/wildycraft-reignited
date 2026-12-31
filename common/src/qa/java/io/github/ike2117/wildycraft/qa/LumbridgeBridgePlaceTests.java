package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.LumbridgeBridgePlacement;
import io.github.ike2117.wildycraft.world.LumbridgeBridgePlan;
import io.github.ike2117.wildycraft.world.LumbridgeBridgeStructure;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/** Which way over the river many worlds get beside Lumbridge Castle, without generating any of their chunks. */
final class LumbridgeBridgePlaceTests {
    private static final long RANDOM = 20_261_231L;
    private static final int SEEDS = 200;
    private static final int QUICK_SEEDS = 40;
    private static final long[] BRIDGES = {LumbridgeBridgeServer.USUAL};
    private static final long[] DOCKS = {LumbridgeBridgeServer.WIDE};
    private static final int MID = LumbridgeBridge.MID;
    private static final int HALF = 3;
    /** Chunks from the origin in which there may only be one. */
    private static final int CHUNKS = 120;
    /** Chunks that a chunk may be away from a structure that reaches into it. */
    private static final int FARTHEST = 8;
    private static final int AROUND = 12;
    /** Of 100 worlds, so many get a dock. It is meant to be one in five. */
    private static final int LEAST_DOCKS = 7;
    private static final int MOST_DOCKS = 35;

    private record Place(long seed, LumbridgeBridgePlan plan, int far, List<String> flaws) {
    }

    private LumbridgeBridgePlaceTests() {
    }

    static void places(QaServerContext q) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        q.server(() -> {
            isOnlyOne(level);
            QaServerContext.check(q.level().getChunkSource().getGeneratorState().getPlacementsForStructure(LumbridgeBridge.holder(q.level())).isEmpty(),
                    "the Overworld has a place for the bridge");
        });
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        List<Long> seeds = LongStream.concat(LongStream.concat(LongStream.of(BRIDGES), LongStream.of(DOCKS)),
                new Random(RANDOM).longs(q.spec.exhaustive() ? SEEDS : QUICK_SEEDS)).boxed().toList();
        Map<Direction, Long> rivers = new EnumMap<>(Direction.class);
        Map<String, Integer> kinds = new TreeMap<>();
        Map<Integer, Integer> banks = new TreeMap<>();
        Set<Long> docks = new TreeSet<>();
        List<Integer> far = new ArrayList<>();
        QaWork.inOrder(q, seeds, seed -> look(level, worlds.apply(seed), seed), place -> {
            QaServerContext.check(place.flaws().isEmpty(), "with seed " + place.seed() + ", " + place.plan() + ": " + place.flaws());
            LumbridgeBridgePlan plan = place.plan();
            rivers.putIfAbsent(plan.river(), place.seed());
            kinds.merge(plan.isDock() ? "dock" + (plan.isDeep() ? "" : " without the goods' boat") : plan.count() + " spans", 1, Integer::sum);
            if (plan.isDock()) {
                docks.add(place.seed());
            } else {
                banks.merge(plan.goal(), 1, Integer::sum);
            }
            far.add(place.far());
        });
        q.note("in " + seeds.size() + " worlds: " + kinds + "; heights of the other bank: " + banks + "; seeds by the way to the river: " + rivers
                + "; at most " + far.stream().mapToInt(each -> each).max().orElse(0) + " chunks from where it starts; docks with " + docks.stream().limit(12).toList());
        QaServerContext.equal(rivers.keySet(), Set.of(Direction.EAST), "ways that it is turned in some world");
        for (long seed : DOCKS) {
            QaServerContext.check(docks.contains(seed), "a bridge with seed " + seed);
        }
        for (long seed : BRIDGES) {
            QaServerContext.check(!docks.contains(seed), "a dock with seed " + seed);
        }
        int share = 100 * docks.size() / seeds.size();
        QaServerContext.check(share >= LEAST_DOCKS && share <= MOST_DOCKS, "a dock in " + share + " % of the worlds");
    }

    private static void isOnlyOne(ServerLevel level) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        List<StructurePlacement> placements = state.getPlacementsForStructure(LumbridgeBridge.holder(level));
        QaServerContext.equal(placements.size(), 1, "placements of the bridge");
        List<ChunkPos> chunks = new ArrayList<>();
        for (int i = 0; i < 4 * CHUNKS * CHUNKS; i++) {
            int x = i % (2 * CHUNKS) - CHUNKS;
            int z = i / (2 * CHUNKS) - CHUNKS;
            if (placements.get(0).isStructureChunk(state, x, z)) {
                chunks.add(new ChunkPos(x, z));
            }
        }
        QaServerContext.equal(chunks, List.of(LumbridgeBridgePlacement.chunk(Objects.requireNonNull(LumbridgeSite.find(level)))), "the chunks where a bridge starts");
    }

    /** What the game would build in a world that is not open. */
    private static Place look(ServerLevel level, RandomState state, long seed) {
        LumbridgeSite site = Objects.requireNonNull(LumbridgeSite.of(state.sampler()));
        ChunkPos start = LumbridgeBridgePlacement.chunk(site);
        LumbridgeBridge bridge = LumbridgeBridge.of(LumbridgePlaceTests.pieces(level, state, seed, LumbridgeBridge.holder(level), start));
        LumbridgeCastle castle = LumbridgePlaceTests.castle(level, state, seed, site);
        LumbridgeBridgePlan plan = bridge.plan();
        List<String> flaws = new ArrayList<>();
        if (!plan.anchor().equals(castle.at(0, 0, 0)) || !plan.at(30, -3, 26).equals(castle.at(30, -3, 26))) {
            flaws.add("it is not where the castle counts from: " + castle.at(30, -3, 26) + " is " + plan.at(30, -3, 26));
        }
        int far = 0;
        for (int i = 0; i < bridge.boxes().size(); i++) {
            BoundingBox box = bridge.boxes().get(i);
            far = Math.max(far, far(box.inflatedBy(AROUND), start));
            for (int j = 0; j < i; j++) {
                if (box.intersects(bridge.boxes().get(j))) {
                    flaws.add("two pieces overlap: " + box + " and " + bridge.boxes().get(j));
                }
            }
            if (box.intersects(castle.box())) {
                flaws.add(box + " reaches into the castle");
            }
        }
        if (far > FARTHEST) {
            flaws.add("it reaches " + far + " chunks from where it starts");
        }
        spans(plan, new Land(level, state, plan), flaws);
        return new Place(seed, plan, far, flaws);
    }

    private static int far(BoundingBox box, ChunkPos start) {
        int startX = SectionPos.blockToSectionCoord(start.getMinBlockX());
        int startZ = SectionPos.blockToSectionCoord(start.getMinBlockZ());
        return Math.max(Math.max(startX - SectionPos.blockToSectionCoord(box.minX()), SectionPos.blockToSectionCoord(box.maxX()) - startX),
                Math.max(startZ - SectionPos.blockToSectionCoord(box.minZ()), SectionPos.blockToSectionCoord(box.maxZ()) - startZ));
    }

    /** A bridge goes from bank to bank with whole spans, and a dock is only where that cannot be. */
    private static void spans(LumbridgeBridgePlan plan, Land land, List<String> flaws) {
        int wet = 0;
        for (int x = plan.near(); x <= plan.near() + LumbridgeBridgeStructure.WIDEST; x++) {
            wet += land.isWet(x) ? 1 : 0;
        }
        if (plan.isDock()) {
            if (wet <= LumbridgeBridgeStructure.WIDEST - 30) {
                flaws.add("a dock at a river with only " + wet + " blocks of water");
            }
            return;
        }
        if (plan.count() % 2 != 0 || plan.span() < 8 || plan.span() > 13) {
            flaws.add(plan.count() + " spans of " + plan.span());
        }
        for (int x : new int[] {plan.near() - 4, plan.far() + 4, plan.far() + 9, plan.far() + 20, plan.far() + 31}) {
            for (int z = MID - HALF; z <= MID + HALF; z++) {
                if (land.height(x, z) < LumbridgeBridge.WATER) {
                    flaws.add("water at " + x + ", " + z);
                }
            }
        }
    }

    private static final class Land {
        private static final int UNKNOWN = Integer.MIN_VALUE;

        private final LevelHeightAccessor heightAccessor;
        private final ChunkGenerator generator;
        private final RandomState state;
        private final LumbridgeBridgePlan plan;
        private final Long2IntMap heights = new Long2IntOpenHashMap();

        Land(ServerLevel level, RandomState state, LumbridgeBridgePlan plan) {
            this.heightAccessor = QaServerCompat.fromY(level, 56);
            this.generator = level.getChunkSource().getGenerator();
            this.state = state;
            this.plan = plan;
            this.heights.defaultReturnValue(UNKNOWN);
        }

        int height(int x, int z) {
            long key = BlockPos.asLong(x, 0, z);
            int cached = heights.get(key);
            if (cached != UNKNOWN) {
                return cached;
            }
            BlockPos pos = plan.at(x, 0, z);
            int found = generator.getFirstOccupiedHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, state) - LumbridgeSite.SURFACE;
            heights.put(key, found);
            return found;
        }

        boolean isWet(int x) {
            return height(x, MID) < LumbridgeBridge.WATER;
        }
    }
}
