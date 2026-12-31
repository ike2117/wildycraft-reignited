package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
//? if >=26.1
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * How many landmarks one Wilderness has. That is one land without a gap, as a player sees it on a map, about as wide as they are meant to be, with its rivers
 * and the patches at its borders. In many worlds, as chance gives one Wilderness more than another. The game itself places the structures, but no chunk is made.
 */
final class WildernessDensityTests {
    private static final int REACH = 6000;
    private static final int STEP = 80;
    private static final double MEANT = 1470;
    /** Wildernesses of these widths are looked at. */
    private static final double SMALLEST = 1200;
    private static final double LARGEST = 1750;

    private static final long WORLDS = 48;
    private static final int ENOUGH = 60;
    /**
     * What there is on an average Wilderness: at most some 3 obelisks and 5 to 7 keeps, as the owner wants it, and a chaos temple on every second or third one.
     * These are measured over many Wildernesses, so chance has little to say. A single one may have none or some more.
     */
    private static final double[] OBELISKS = {2, 3.1};
    private static final double[] KEEPS = {5, 7};
    private static final double[] TEMPLES = {0.3, 0.5};
    /** So many obelisks on a single Wilderness are a crowd, which one in so many may have. */
    private static final int CROWD = 5;
    private static final int RARE = 10;

    /** The land of one Wilderness, as part of an average one, and what stands there. */
    record Count(double land, int obelisks, int keeps, int temples) {
    }

    private WildernessDensityTests() {
    }

    static void density(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = GielinorMap.level(q);
        HolderLookup<StructureSet> sets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        List<Count> all = new ArrayList<>();
        QaWork.inOrder(q, LongStream.range(0, WORLDS).boxed().toList(), seed -> counts(level, sets, worlds.apply(seed), seed), all::addAll);
        double land = all.stream().mapToDouble(Count::land).sum();
        double obelisks = all.stream().mapToInt(Count::obelisks).sum() / land;
        double keeps = all.stream().mapToInt(Count::keeps).sum() / land;
        double temples = all.stream().mapToInt(Count::temples).sum() / land;
        long crowded = all.stream().filter(count -> count.obelisks() >= CROWD).count();
        q.note(String.format(Locale.ROOT, "in %d worlds, %d Wildernesses with the land of %.1f average ones: %.2f obelisks, %.2f keeps and %.2f temples on each, %d with a crowd of obelisks",
                WORLDS, all.size(), land, obelisks, keeps, temples, crowded));
        QaServerContext.check(all.size() >= ENOUGH, "only " + all.size() + " Wildernesses");
        within("obelisks", obelisks, OBELISKS);
        within("keeps", keeps, KEEPS);
        within("temples", temples, TEMPLES);
        QaServerContext.check(crowded * RARE <= all.size(), crowded + " of " + all.size() + " Wildernesses have " + CROWD + " obelisks or more");
    }

    private static void within(String what, double average, double[] range) {
        QaServerContext.check(average >= range[0] && average <= range[1], average + " " + what + " on an average Wilderness");
    }

    /** One world, and what it takes to place structures in it. */
    private record World(ServerLevel level, ChunkGenerator generator, RandomState random, ChunkGeneratorStructureState structures) {
        static World of(ServerLevel level, HolderLookup<StructureSet> sets, RandomState random, long seed) {
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            return new World(level, generator, random, generator.createState(sets, random, seed));
        }

        /** What the game has start in a chunk. */
        List<StructureStart> starts(ChunkPos at) {
            RegistryAccess registries = level.registryAccess();
            //? if >=26.1 {
            ProtoChunk chunk = new ProtoChunk(at, UpgradeData.EMPTY, level, PalettedContainerFactory.create(registries), null);
            generator.createStructures(registries, structures, level.structureManager(), chunk, level.getStructureManager(), level.dimension());
            //?} else {
            /*ProtoChunk chunk = new ProtoChunk(at, UpgradeData.EMPTY, level, registries.registryOrThrow(Registries.BIOME), null);
            generator.createStructures(registries, structures, level.structureManager(), chunk, level.getStructureManager());
            *///?}
            return chunk.getAllStarts().values().stream().filter(StructureStart::isValid).toList();
        }

        /** All that starts in the squares of a kind's grid that a box touches. */
        List<StructureStart> starts(WildernessLandmark.Kind kind, BoundingBox box) {
            StructurePlacement placement = WildernessLandmark.placement(level, kind);
            int width = 16 * WildernessLandmark.spacing(placement);
            List<StructureStart> found = new ArrayList<>();
            for (int x = Math.floorDiv(box.minX(), width); x <= Math.floorDiv(box.maxX(), width); x++) {
                for (int z = Math.floorDiv(box.minZ(), width); z <= Math.floorDiv(box.maxZ(), width); z++) {
                    ChunkPos chunk = WildernessLandmark.chosen(placement, structures, x, z);
                    if (chunk != null && box.isInside(chunk.getMinBlockX(), 0, chunk.getMinBlockZ())) {
                        found.addAll(starts(chunk));
                    }
                }
            }
            return found;
        }
    }

    private static List<Count> counts(ServerLevel level, HolderLookup<StructureSet> sets, RandomState random, long seed) {
        World world = World.of(level, sets, random, seed);
        LandGrid grid = LandGrid.of(random.sampler(), REACH, STEP);
        return grid.areas().stream().filter(area -> area.land() == GielinorBiome.WILDERNESS && !area.open()
                && grid.width(area) > SMALLEST && grid.width(area) < LARGEST).map(area -> count(world, grid, area)).toList();
    }

    private static Count count(World world, LandGrid grid, LandGrid.Area area) {
        Set<Integer> places = new HashSet<>(area.places());
        int minX = places.stream().mapToInt(grid::x).min().orElseThrow() - STEP;
        int maxX = places.stream().mapToInt(grid::x).max().orElseThrow() + STEP;
        int minZ = places.stream().mapToInt(grid::z).min().orElseThrow() - STEP;
        int maxZ = places.stream().mapToInt(grid::z).max().orElseThrow() + STEP;
        BoundingBox box = new BoundingBox(minX, 0, minZ, maxX, 0, maxZ);
        int[] counts = new int[3];
        for (WildernessLandmark.Kind kind : WildernessLandmark.Kind.values()) {
            for (StructureStart start : world.starts(kind, box)) {
                if (isIn(grid, places, start.getBoundingBox())) {
                    counts[index(world.level(), start.getStructure())]++;
                }
            }
        }
        return new Count(Math.pow(grid.width(area) / MEANT, 2), counts[0], counts[1], counts[2]);
    }

    private static int index(ServerLevel level, Structure structure) {
        return structure == WildernessLandmark.Kind.OBELISK.holder(level).value() ? 0 : structure == WildernessLandmark.Kind.KEEP.holder(level).value() ? 1 : 2;
    }

    /** Whether the middle of a structure is on the land, or in its patches in the next one. */
    private static boolean isIn(LandGrid grid, Set<Integer> places, BoundingBox box) {
        int x = (box.minX() + box.maxX()) / 2;
        int z = (box.minZ() + box.maxZ()) / 2;
        for (int side = 0; side < 9; side++) {
            if (places.contains(grid.place(x + (side % 3 - 1) * STEP / 2, z + (side / 3 - 1) * STEP / 2))) {
                return true;
            }
        }
        return false;
    }
}
