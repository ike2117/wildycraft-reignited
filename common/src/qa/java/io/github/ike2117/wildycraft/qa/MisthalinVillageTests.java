package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Where Misthalin's villages are and what they consist of, by the game's plans for them in many worlds. No chunk is made. */
final class MisthalinVillageTests {
    private static final int SEEDS = 48;
    private static final int QUICK_SEEDS = 16;
    /** Squares of their grid to each side of the origin: some 3,300 blocks. */
    private static final int SQUARES = 6;
    private static final int OFF_LUMBRIDGE = 320;
    private static final String CHURCH_NAME = "church";
    private static final int FEWEST_HOUSES = 6;
    private static final int KINDS = 8;

    private record World(long seed, List<MisthalinVillage> villages, List<MisthalinVillage> vanilla, List<String> flaws, double land, int places) {
    }

    private MisthalinVillageTests() {
    }

    static void plans(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        q.server(() -> MisthalinVillage.prepare(level));
        List<Long> seeds = LongStream.range(0, q.spec.exhaustive() ? SEEDS : QUICK_SEEDS).boxed().toList();
        List<MisthalinVillage> villages = new ArrayList<>();
        List<MisthalinVillage> vanilla = new ArrayList<>();
        double[] land = new double[2];
        int[] none = new int[1];
        QaWork.inOrder(q, seeds, seed -> look(level, worlds.apply(seed), seed), world -> {
            QaServerContext.check(world.flaws().isEmpty(), "with seed " + world.seed() + ": " + world.flaws());
            villages.addAll(world.villages());
            vanilla.addAll(world.vanilla());
            none[0] += world.villages().isEmpty() ? 1 : 0;
            land[0] += world.land();
            land[1] += world.places();
        });
        q.note(String.format(Locale.ROOT, "%d villages at %.0f places in Misthalin's plains in %d worlds, %.2f for each square kilometer of the plains", villages.size(), land[1],
                seeds.size(), villages.size() / land[0]));
        q.note(none[0] + " of the worlds have none within " + SQUARES * 34 * 16 + " blocks of the middle");
        q.note("ours: " + sizes(villages, CHURCH_NAME));
        q.note("vanilla's of the plains on the same ground: " + sizes(vanilla, "temple"));
        Map<String, Integer> kinds = kinds(villages);
        q.note("houses: " + kinds);
        QaServerContext.check(villages.size() >= seeds.size() / 2, "only " + villages.size() + " villages in " + seeds.size() + " worlds");
        long churches = villages.stream().filter(village -> village.church().isPresent()).count();
        QaServerContext.check(churches > 0 && churches < villages.size() / 2, churches + " of " + villages.size() + " villages have a church");
        QaServerContext.equal(kinds.size(), KINDS, "kinds of houses");
    }

    private static World look(ServerLevel level, RandomState state, long seed) {
        RandomSpreadStructurePlacement placement = MisthalinVillage.placement(level);
        Holder<Structure> plains = vanillaPlains(level);
        LumbridgeSite lumbridge = Objects.requireNonNull(LumbridgeSite.of(state.sampler()));
        List<MisthalinVillage> villages = new ArrayList<>();
        List<MisthalinVillage> vanilla = new ArrayList<>();
        List<String> flaws = new ArrayList<>();
        int places = 0;
        for (int i = 0; i < 4 * SQUARES * SQUARES; i++) {
            ChunkPos chunk = placement.getPotentialStructureChunk(seed, (i % (2 * SQUARES) - SQUARES) * placement.spacing(), (i / (2 * SQUARES) - SQUARES) * placement.spacing());
            boolean isPlains = GielinorMap.biome(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), state.sampler()) == GielinorBiome.MISTHALIN_PLAINS;
            places += isPlains ? 1 : 0;
            MisthalinVillage village = isPlains ? MisthalinVillage.plan(level, state, seed, chunk) : null;
            if (village == null) {
                continue;
            }
            villages.add(village);
            if (Math.hypot(village.spot().x() - lumbridge.x(), village.spot().z() - lumbridge.z()) < OFF_LUMBRIDGE - 1) {
                flaws.add("a village at " + village.spot() + " is too close to Lumbridge");
            }
            if (village.houses().size() < FEWEST_HOUSES) {
                flaws.add("a village at " + village.spot() + " has only " + village.houses().size() + " houses");
            }
            village.touching().forEach(pair -> flaws.add("in the village at " + village.spot() + ", " + pair));
            MisthalinVillage other = MisthalinVillage.plan(level, state, seed, chunk, plains, any -> true);
            if (other != null) {
                vanilla.add(other);
            }
        }
        return new World(seed, villages, vanilla, flaws, plainsLand(state), places);
    }

    /** In square kilometers, all over the squares that are searched. */
    private static double plainsLand(RandomState state) {
        int reach = SQUARES * 34 * 16;
        int step = 48;
        int inside = 0;
        for (int x = -reach; x < reach; x += step) {
            for (int z = -reach; z < reach; z += step) {
                inside += GielinorMap.biome(x, z, state.sampler()) == GielinorBiome.MISTHALIN_PLAINS ? 1 : 0;
            }
        }
        return inside * (double) step * step / 1_000_000;
    }

    static Holder<Structure> vanillaPlains(ServerLevel level) {
        ResourceKey<Structure> key = BuiltinStructures.VILLAGE_PLAINS;
        //? if >=26.1 {
        return level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
        //?} else {
        /*return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key);
        *///?}
    }

    private static String sizes(List<MisthalinVillage> villages, String church) {
        List<Integer> houses = villages.stream().map(village -> village.houses().size()).sorted().toList();
        List<Integer> lanes = villages.stream().map(village -> village.lanes().size()).sorted().toList();
        List<Integer> reach = villages.stream().map(MisthalinVillage::reach).sorted().toList();
        long with = villages.stream().filter(village -> count(village, church) > 0).count();
        long all = villages.stream().mapToLong(village -> count(village, church)).sum();
        return String.format(Locale.ROOT, "houses %s, lanes %s, reach %s, %d of %d have a %s, %d in all", spread(houses), spread(lanes), spread(reach), with, villages.size(), church, all);
    }

    private static long count(MisthalinVillage village, String kind) {
        return village.houses().stream().filter(house -> house.name().contains(kind)).count();
    }

    private static String spread(List<Integer> values) {
        int n = values.size();
        return n == 0 ? "none" : values.get(0) + "/" + values.get(n / 4) + "/" + values.get(n / 2) + "/" + values.get(3 * n / 4) + "/" + values.get(n - 1);
    }

    private static Map<String, Integer> kinds(List<MisthalinVillage> villages) {
        Map<String, Integer> kinds = new TreeMap<>();
        villages.forEach(village -> village.houses().forEach(house -> kinds.merge(house.name(), 1, Integer::sum)));
        return kinds;
    }
}
