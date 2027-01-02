package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Where the villages of Gielinor are and what they consist of, by the game's plans for them in many worlds. No chunk is made. */
final class GielinorVillageTests {
    private static final int SEEDS = 48;
    private static final int QUICK_SEEDS = 16;
    /** So many blocks to each side of the origin are searched at least: whole squares of their grid. */
    private static final int REACH = 3584;
    /** From the middle of the map, in blocks: how many worlds have a village within these is counted. */
    private static final int[] AWAY = {2000, 3300};
    private static final int OFF_LUMBRIDGE = 320;
    private static final int FEWEST_HOUSES = 6;

    private record World(long seed, List<GielinorVillage> villages, List<GielinorVillage> vanilla, List<String> flaws, double land, int places) {
    }

    private GielinorVillageTests() {
    }

    static void misthalin(QaServerContext q) {
        plans(q, VillageKind.MISTHALIN);
    }

    static void kharidian(QaServerContext q) {
        plans(q, VillageKind.KHARIDIAN);
    }

    static void fremennik(QaServerContext q) {
        plans(q, VillageKind.FREMENNIK);
    }

    static void morytania(QaServerContext q) {
        plans(q, VillageKind.MORYTANIA);
    }

    private static void plans(QaServerContext q, VillageKind kind) {
        String shrine = kind.shrine.name();
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        q.server(() -> GielinorVillage.prepare(level));
        List<Long> seeds = LongStream.range(0, q.spec.exhaustive() ? SEEDS : QUICK_SEEDS).boxed().toList();
        List<GielinorVillage> villages = new ArrayList<>();
        List<GielinorVillage> vanilla = new ArrayList<>();
        double[] land = new double[2];
        int[] worldsWith = new int[AWAY.length];
        QaWork.inOrder(q, seeds, seed -> look(level, worlds.apply(seed), seed, kind), world -> {
            QaServerContext.check(world.flaws().isEmpty(), "with seed " + world.seed() + ": " + world.flaws());
            villages.addAll(world.villages());
            vanilla.addAll(world.vanilla());
            world.villages().stream().filter(GielinorVillage::hasAllHouses).forEach(village -> q.note("seed " + world.seed() + " has every house at " + village.spot()));
            world.villages().stream().filter(GielinorVillageServer::isLost).forEach(village -> q.note("seed " + world.seed() + " has an abandoned village at " + village.spot()));
            for (int i = 0; i < AWAY.length; i++) {
                worldsWith[i] += closest(world.villages()) <= AWAY[i] ? 1 : 0;
            }
            land[0] += world.land();
            land[1] += world.places();
        });
        q.note(String.format(Locale.ROOT, "%d villages at %.0f places in %s in %d worlds, %.2f for each square kilometer of it", villages.size(), land[1], kind.land,
                seeds.size(), villages.size() / land[0]));
        q.note(worldsWith[0] + " of the worlds have one within " + AWAY[0] + " blocks of the middle, and " + worldsWith[1] + " within " + AWAY[1]);
        q.note("ours: " + sizes(villages, shrine));
        q.note("vanilla's on the same ground: " + sizes(vanilla, "temple"));
        abandoned(q, villages, vanilla, kind);
        Map<String, Integer> kinds = kinds(villages);
        q.note("houses: " + kinds);
        QaServerContext.check(villages.size() >= seeds.size() / 2, "only " + villages.size() + " villages in " + seeds.size() + " worlds");
        QaServerContext.check(villages.stream().allMatch(village -> count(village, shrine) <= 1), "a village has more than one " + shrine);
        long shrines = villages.stream().filter(village -> village.shrine().isPresent()).count();
        QaServerContext.check(shrines > villages.size() / 4 && shrines < villages.size() * 4 / 5, shrines + " of " + villages.size() + " villages have a " + shrine);
        QaServerContext.equal(kinds.size(), VillageKind.HOUSES, "kinds of houses");
    }

    /** One in fifty is, in the desert and the north as in vanilla. Of so few villages there may be none, but not many. The tests of their waystones plan more of them. */
    private static void abandoned(QaServerContext q, List<GielinorVillage> villages, List<GielinorVillage> vanilla, VillageKind kind) {
        long ours = villages.stream().filter(GielinorVillage::isAbandoned).count();
        long theirs = vanilla.stream().filter(GielinorVillage::isAbandoned).count();
        q.note(String.format(Locale.ROOT, "abandoned: %d of ours (%.1f%%) and %d of vanilla's (%.1f%%)", ours, 100.0 * ours / villages.size(), theirs,
                100.0 * theirs / Math.max(1, vanilla.size())));
        QaServerContext.check(ours <= (kind.canBeAbandoned() ? 2 + villages.size() / 10 : 0), ours + " of " + villages.size() + " villages are abandoned");
    }

    private static World look(ServerLevel level, RandomState state, long seed, VillageKind kind) {
        RandomSpreadStructurePlacement placement = GielinorVillage.placement(level, kind);
        LumbridgeSite lumbridge = Objects.requireNonNull(LumbridgeSite.of(state.sampler()));
        List<GielinorVillage> villages = new ArrayList<>();
        List<GielinorVillage> vanilla = new ArrayList<>();
        List<String> flaws = new ArrayList<>();
        int places = 0;
        int square = placement.spacing() * 16;
        int squares = (REACH + square - 1) / square;
        for (int i = 0; i < 4 * squares * squares; i++) {
            ChunkPos chunk = placement.getPotentialStructureChunk(seed, (i % (2 * squares) - squares) * placement.spacing(), (i / (2 * squares) - squares) * placement.spacing());
            boolean isInLand = GielinorMap.biome(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), state.sampler()) == kind.land;
            places += isInLand ? 1 : 0;
            GielinorVillage village = isInLand ? GielinorVillage.plan(level, state, seed, chunk, kind) : null;
            if (village == null) {
                continue;
            }
            villages.add(village);
            if (village.waystones().size() > 0 && village.isAbandoned()) {
                flaws.add("the abandoned village at " + village.spot() + " has a waystone");
            }
            if (Math.hypot(village.spot().x() - lumbridge.x(), village.spot().z() - lumbridge.z()) < OFF_LUMBRIDGE - 1) {
                flaws.add("a village at " + village.spot() + " is too close to Lumbridge");
            }
            if (village.houses().size() < FEWEST_HOUSES) {
                flaws.add("a village at " + village.spot() + " has only " + village.houses().size() + " houses");
            }
            villages.stream().filter(before -> before != village && overlap(before, village))
                    .forEach(before -> flaws.add("the villages at " + before.spot() + " and " + village.spot() + " are in each other"));
            village.touching().forEach(pair -> flaws.add("in the village at " + village.spot() + ", " + pair));
            village.idle().forEach(lane -> flaws.add("in the village at " + village.spot() + ", " + lane));
            village.crowded().forEach(lane -> flaws.add("in the village at " + village.spot() + ", " + lane));
            GielinorVillage other = GielinorVillage.vanilla(level, state, seed, chunk, kind);
            if (other != null) {
                vanilla.add(other);
            }
        }
        return new World(seed, villages, vanilla, flaws, land(state, kind, squares * square), places);
    }

    /** From the middle of the map to the closest village. */
    private static double closest(List<GielinorVillage> villages) {
        return villages.stream().mapToDouble(village -> Math.hypot(village.spot().x(), village.spot().z())).min().orElse(Double.MAX_VALUE);
    }

    /** Whether a piece of one village is where the other has one. */
    private static boolean overlap(GielinorVillage one, GielinorVillage other) {
        return one.pieces().stream().map(StructurePiece::getBoundingBox).anyMatch(box -> other.pieces().stream().anyMatch(piece -> box.intersects(piece.getBoundingBox())));
    }

    /** In square kilometers, all over the squares that are searched. */
    private static double land(RandomState state, VillageKind kind, int reach) {
        int step = 48;
        int inside = 0;
        for (int x = -reach; x < reach; x += step) {
            for (int z = -reach; z < reach; z += step) {
                inside += GielinorMap.biome(x, z, state.sampler()) == kind.land ? 1 : 0;
            }
        }
        return inside * (double) step * step / 1_000_000;
    }

    private static String sizes(List<GielinorVillage> villages, String shrine) {
        List<Integer> houses = villages.stream().map(village -> village.houses().size()).sorted().toList();
        List<Integer> lanes = villages.stream().map(village -> village.lanes().size()).sorted().toList();
        List<Integer> reach = villages.stream().map(GielinorVillage::reach).sorted().toList();
        long with = villages.stream().filter(village -> count(village, shrine) > 0).count();
        long all = villages.stream().mapToLong(village -> count(village, shrine)).sum();
        return String.format(Locale.ROOT, "houses %s (%.1f on average), lanes %s, reach %s, %d of %d have a %s, %d in all", spread(houses),
                houses.stream().mapToInt(Integer::intValue).average().orElse(0), spread(lanes), spread(reach), with, villages.size(), shrine, all);
    }

    private static long count(GielinorVillage village, String kind) {
        return village.houses().stream().filter(house -> house.name().contains(kind)).count();
    }

    private static String spread(List<Integer> values) {
        int n = values.size();
        return n == 0 ? "none" : values.get(0) + "/" + values.get(n / 4) + "/" + values.get(n / 2) + "/" + values.get(3 * n / 4) + "/" + values.get(n - 1);
    }

    private static Map<String, Integer> kinds(List<GielinorVillage> villages) {
        Map<String, Integer> kinds = new TreeMap<>();
        villages.forEach(village -> village.houses().forEach(house -> kinds.merge(house.name(), 1, Integer::sum)));
        return kinds;
    }
}
