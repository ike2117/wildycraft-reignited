package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import io.github.ike2117.wildycraft.world.GielinorLayout.Reach;
import io.github.ike2117.wildycraft.world.GielinorLayout.River;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * Walks over a finished map before anyone else does, and tells whether what was planned is there. {@link GielinorProof} and
 * {@link GielinorFrontier} only know the plan. This asks {@link GielinorAtlas} itself, at positions in the world, so after the
 * warp and with the coasts where the terrain will have them.
 *
 * <p>It does not ask for the game's own noises, which other mods and data packs may change, but expects the worst of them, or
 * the same seed would have other regions with such a mod than without it. The one noise it needs is the borders', which is
 * this mod's own. Its last digits may differ with a mod that computes noises faster. That could only matter for a map that
 * passes or fails by as little.
 */
final class GielinorSurvey {
    private static final int GRID = 40;
    private static final int REACH = 2800;
    private static final int CELLS = 2 * REACH / GRID + 1;
    /** Between dry land on both sides, a border has at least so many places. */
    private static final int BORDER = 4;
    /** The least dry land of each region, in cells. */
    private static final int LEAST_LAND = 40;
    /** The same for each part of Fossil Island: some 300 by 300 blocks. */
    private static final int LEAST_DISTRICT = 60;
    /** And for the mountains of the Fremennik: some 160 by 160 blocks. */
    private static final int LEAST_RANGE = 16;
    /** So many cells of sea are no pond. */
    private static final int LEAST_SEA = 60;
    /** The part of the Salve that has to be on land. Its mouths are in the sea, and in some worlds the border is short. */
    private static final double INLAND = 0.4;
    /** The part of it that may be in a third land, and of Morytania's border that may be farther from it than so many blocks. */
    private static final double STRAY = 0.1;
    private static final double BANKS = 110;
    /** Snow is no closer to heat than this, in cells. */
    private static final int APART = 2;
    /** No other land is closer to Karamja or Fossil Island than this, in cells. */
    private static final int STRAIT = 4;
    /** The middle of an island and of White Wolf Mountain, in their radii. */
    private static final double MIDDLE = 0.4;
    /** The least there is of an island's middle, in cells. */
    private static final int LEAST_ISLE = 2;
    /** The part of the mountain's middle that has to be on dry land in Troll Country. */
    private static final double MOST = 0.7;
    /** One side of that has to be this close to Misthalin, in cells. */
    private static final int SPUR = 7;

    /** The Lum is followed at every biome position within this many of the origin, along each axis. */
    private static final int COURSE = 1000;
    private static final int COURSE_SIZE = 2 * COURSE + 1;
    private static final int QUART = 4;
    /** On the way it looks for the sea at one in so many of them. */
    private static final int LOOKOUT = 40;
    /** From places this close to the origin, in blocks. */
    private static final double PASSING = 700;
    private static final int UNSEEN = 0;
    private static final int MISTHALIN = 1;
    private static final int SEA = 2;

    private final NormalNoise borders;
    /** The warp at each cell, which all maps for these borders share. */
    private final double[] bendX = new double[CELLS * CELLS];
    private final double[] bendZ = new double[CELLS * CELLS];

    GielinorSurvey(NormalNoise borders) {
        this.borders = borders;
        for (int cell = 0; cell < bendX.length; cell++) {
            bendX[cell] = GielinorAtlas.bendX(borders, blockX(cell), blockZ(cell));
            bendZ[cell] = GielinorAtlas.bendZ(borders, blockX(cell), blockZ(cell));
        }
    }

    GielinorAtlas map(GielinorLayout layout) {
        return new GielinorAtlas(layout, borders);
    }

    /**
     * Whether a map has these lands around Misthalin, land for every region and island, a strait around
     * Karamja and Fossil Island, no snow beside a hot land, both
     * rivers and White Wolf Mountain.
     */
    boolean holds(GielinorAtlas atlas, Set<GielinorBiome> neighbours) {
        Walk walk = new Walk(atlas);
        return walk.sizes() && walk.climates() && walk.isles() && walk.overseas() && walk.neighbours(neighbours) && walk.salve() && walk.whiteWolf()
                && walk.lum();
    }

    /** The region that another one is a part of, or itself. */
    static GielinorBiome whole(GielinorBiome biome) {
        return switch (biome) {
            case WILDERNESS_VOLCANIC -> GielinorBiome.WILDERNESS;
            case MORYTANIA_FOREST -> GielinorBiome.MORYTANIA_SWAMP;
            case KARAMJA_VOLCANO -> GielinorBiome.KARAMJA_JUNGLE;
            case FREMENNIK_PEAKS -> GielinorBiome.FREMENNIK_ICELANDS;
            case FOSSIL_TAR_SWAMP, FOSSIL_VALLEY -> GielinorBiome.FOSSIL_MUSHROOM_FOREST;
            default -> biome;
        };
    }

    private static boolean isCold(GielinorBiome biome) {
        return biome == GielinorBiome.TROLL_COUNTRY || whole(biome) == GielinorBiome.FREMENNIK_ICELANDS;
    }

    private static boolean isHot(GielinorBiome biome) {
        return switch (biome) {
            case KHARIDIAN_DESERT, KARAMJA_JUNGLE, KARAMJA_VOLCANO, VARLAMORE_SAVANNAH, WILDERNESS_VOLCANIC -> true;
            default -> false;
        };
    }

    private static int blockX(int cell) {
        return cell / CELLS * GRID - REACH;
    }

    private static int blockZ(int cell) {
        return cell % CELLS * GRID - REACH;
    }

    private static int cell(double x, double z) {
        int column = Mth.clamp(Mth.floor((x + REACH) / GRID + 0.5), 0, CELLS - 1);
        return column * CELLS + Mth.clamp(Mth.floor((z + REACH) / GRID + 0.5), 0, CELLS - 1);
    }

    /** The place beside another one on a square grid, or -1 off the grid. */
    private static int beside(int place, int side, int size) {
        int column = place / size + (side == 0 ? 1 : side == 1 ? -1 : 0);
        int row = place % size + (side == 2 ? 1 : side == 3 ? -1 : 0);
        return column < 0 || row < 0 || column >= size || row >= size ? -1 : column * size + row;
    }

    private static double distance(List<Reach> rivers, double wx, double wz) {
        double nearest = Double.MAX_VALUE;
        for (Reach reach : rivers) {
            nearest = Math.min(nearest, reach.distanceTo(wx, wz));
        }
        return nearest;
    }

    /** One look at one map. */
    private final class Walk {
        private final GielinorAtlas atlas;
        private final List<Reach> lum;
        private final List<Reach> salve;
        /** Where the warp takes each cell. */
        private final double[] warpedX = new double[CELLS * CELLS];
        private final double[] warpedZ = new double[CELLS * CELLS];
        /** The region of each cell that may be land, and null elsewhere. */
        private final GielinorBiome[] land = new GielinorBiome[CELLS * CELLS];
        /** The same for each cell that is sure to be. */
        private final GielinorBiome[] dry = new GielinorBiome[CELLS * CELLS];
        /** What is known about each cell. */
        private final int[] marks = new int[CELLS * CELLS];
        private final IntArrayList queue = new IntArrayList();

        Walk(GielinorAtlas atlas) {
            this.atlas = atlas;
            this.lum = atlas.rivers().stream().filter(reach -> reach.river() == River.LUM).toList();
            this.salve = atlas.rivers().stream().filter(reach -> reach.river() == River.SALVE).toList();
            for (int cell = 0; cell < dry.length; cell++) {
                double x = blockX(cell);
                double z = blockZ(cell);
                double most = atlas.most(x, z);
                warpedX[cell] = x + most * bendX[cell];
                warpedZ[cell] = z + most * bendZ[cell];
                if (atlas.isShoal(x, z, warpedX[cell], warpedZ[cell])) {
                    land[cell] = atlas.region(warpedX[cell], warpedZ[cell]);
                    dry[cell] = atlas.isInland(x, z, warpedX[cell], warpedZ[cell]) ? land[cell] : null;
                }
            }
        }

        boolean sizes() {
            int[] sizes = new int[GielinorBiome.ALL.size()];
            int[] parts = new int[sizes.length];
            for (GielinorBiome biome : dry) {
                if (biome != null) {
                    sizes[whole(biome).ordinal()]++;
                    parts[biome.ordinal()]++;
                }
            }
            if (Math.min(parts[GielinorBiome.FOSSIL_MUSHROOM_FOREST.ordinal()], Math.min(parts[GielinorBiome.FOSSIL_TAR_SWAMP.ordinal()],
                    parts[GielinorBiome.FOSSIL_VALLEY.ordinal()])) < LEAST_DISTRICT
                    || parts[GielinorBiome.FREMENNIK_PEAKS.ordinal()] < LEAST_RANGE) {
                return false;
            }
            for (GielinorBiome biome : atlas.regions()) {
                if (whole(biome) == biome && sizes[biome.ordinal()] < LEAST_LAND) {
                    return false;
                }
            }
            return true;
        }

        /** Whether snow keeps its distance from the hot lands and the volcanoes. */
        boolean climates() {
            for (int cell = 0; cell < land.length; cell++) {
                if (land[cell] != null && isCold(land[cell]) && isNearHeat(cell)) {
                    return false;
                }
            }
            return true;
        }

        private boolean isNearHeat(int cell) {
            for (int column = Math.max(cell / CELLS - APART, 0); column <= Math.min(cell / CELLS + APART, CELLS - 1); column++) {
                for (int row = Math.max(cell % CELLS - APART, 0); row <= Math.min(cell % CELLS + APART, CELLS - 1); row++) {
                    GielinorBiome biome = land[column * CELLS + row];
                    if (biome != null && isHot(biome)) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** Whether the warp has left something of the middle of every island. */
        boolean isles() {
            Map<Integer, Oval> isles = new TreeMap<>();
            atlas.islands().forEach(land -> isles.putIfAbsent(land.isle(), land.oval()));
            for (Oval isle : isles.values()) {
                int found = 0;
                for (int cell = 0; cell < dry.length; cell++) {
                    found += isle.distanceTo(warpedX[cell], warpedZ[cell]) < MIDDLE ? 1 : 0;
                }
                if (found < LEAST_ISLE) {
                    return false;
                }
            }
            return true;
        }

        /** Whether there is a wide strait between Karamja, Fossil Island and all other land, however high the noise raises it. */
        boolean overseas() {
            for (int cell = 0; cell < dry.length; cell++) {
                GielinorBiome own = land[cell] == null ? null : whole(land[cell]);
                if ((own == GielinorBiome.KARAMJA_JUNGLE || own == GielinorBiome.FOSSIL_MUSHROOM_FOREST) && !isAlone(cell, own)) {
                    return false;
                }
            }
            return true;
        }

        private boolean isAlone(int middle, GielinorBiome own) {
            for (int i = 0; i < (2 * STRAIT + 1) * (2 * STRAIT + 1); i++) {
                int dx = i / (2 * STRAIT + 1) - STRAIT;
                int dz = i % (2 * STRAIT + 1) - STRAIT;
                int column = middle / CELLS + dx;
                int row = middle % CELLS + dz;
                if (dx * dx + dz * dz <= STRAIT * STRAIT && column >= 0 && row >= 0 && column < CELLS && row < CELLS) {
                    GielinorBiome other = land[column * CELLS + row];
                    if (other != null && whole(other) != own) {
                        return false;
                    }
                }
            }
            return true;
        }

        /** Marks the Misthalin around the origin, and counts the places where one steps from there into another land. */
        boolean neighbours(Set<GielinorBiome> expected) {
            Map<GielinorBiome, Integer> lengths = new EnumMap<>(GielinorBiome.class);
            mark(cell(0, 0), MISTHALIN);
            for (int next = 0; next < queue.size(); next++) {
                for (int side = 0; side < 4; side++) {
                    int cell = beside(queue.getInt(next), side, CELLS);
                    if (cell < 0 || dry[cell] == null) {
                        continue;
                    }
                    if (dry[cell] != GielinorBiome.MISTHALIN_PLAINS) {
                        lengths.merge(whole(dry[cell]), 1, Integer::sum);
                    } else if (marks[cell] == UNSEEN) {
                        mark(cell, MISTHALIN);
                    }
                }
            }
            queue.clear();
            return lengths.keySet().equals(expected) && lengths.values().stream().allMatch(length -> length >= BORDER);
        }

        /** Whether the river is wherever Morytania borders on Misthalin. */
        private boolean hasSalve() {
            int border = 0;
            int strays = 0;
            for (int cell = 0; cell < land.length; cell++) {
                if (land[cell] != null && whole(land[cell]) == GielinorBiome.MORYTANIA_SWAMP && isBesideHome(cell)) {
                    border++;
                    strays += distance(salve, warpedX[cell], warpedZ[cell]) > BANKS ? 1 : 0;
                }
            }
            return strays <= STRAY * border;
        }

        private boolean isBesideHome(int cell) {
            for (int side = 0; side < 4; side++) {
                int next = beside(cell, side, CELLS);
                if (next >= 0 && land[next] == GielinorBiome.MISTHALIN_PLAINS) {
                    return true;
                }
            }
            return false;
        }

        private void mark(int cell, int mark) {
            marks[cell] = mark;
            queue.add(cell);
        }

        /** Whether the Salve is a river, not a strait, along its whole border and in no third land. */
        boolean salve() {
            int found = 0;
            int good = 0;
            int strays = 0;
            for (int cell = 0; cell < dry.length; cell++) {
                if (distance(salve, warpedX[cell], warpedZ[cell]) < GRID) {
                    found++;
                    good += dry[cell] == null ? 0 : 1;
                    strays += dry[cell] == null || isBesideSalve(whole(dry[cell])) ? 0 : 1;
                }
            }
            return good >= INLAND * found && strays <= STRAY * found && hasSalve();
        }

        private boolean isBesideSalve(GielinorBiome biome) {
            return biome == GielinorBiome.MORYTANIA_SWAMP || biome == GielinorBiome.MISTHALIN_PLAINS;
        }

        boolean whiteWolf() {
            Oval mountain = atlas.whiteWolf();
            if (mountain == null) {
                return true;
            }
            int found = 0;
            int good = 0;
            boolean close = false;
            for (int cell = 0; cell < dry.length; cell++) {
                if (mountain.distanceTo(warpedX[cell], warpedZ[cell]) < MIDDLE) {
                    found++;
                    good += dry[cell] == GielinorBiome.TROLL_COUNTRY ? 1 : 0;
                    close |= isByMisthalin(cell);
                }
            }
            return found > 0 && close && good >= MOST * found;
        }

        private boolean isByMisthalin(int cell) {
            for (int side = 0; side < 4; side++) {
                int next = cell;
                for (int i = 0; i < SPUR && next >= 0; i++) {
                    next = beside(next, side, CELLS);
                    if (next >= 0 && marks[next] == MISTHALIN) {
                        return true;
                    }
                }
            }
            return false;
        }

        // ---- Down the Lum ----

        /** Whether its water goes on from where it passes the origin to the sea. */
        boolean lum() {
            BitSet seen = new BitSet(COURSE_SIZE * COURSE_SIZE);
            for (int cell = 0; cell < dry.length; cell++) {
                double x = blockX(cell);
                double z = blockZ(cell);
                if (x * x + z * z < PASSING * PASSING && distance(lum, warpedX[cell], warpedZ[cell]) < GRID && down(cell, seen)) {
                    return true;
                }
            }
            return false;
        }

        /** The same for the water in a cell. */
        private boolean down(int cell, BitSet seen) {
            for (int i = 0; i < GRID / QUART * (GRID / QUART); i++) {
                int column = blockX(cell) / QUART + i % (GRID / QUART) + COURSE;
                int row = blockZ(cell) / QUART + i / (GRID / QUART) + COURSE;
                int place = column * COURSE_SIZE + row;
                if (!seen.get(place) && isWater(place)) {
                    seen.set(place);
                    if (reachesSea(place, seen)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean reachesSea(int start, BitSet seen) {
            queue.clear();
            queue.add(start);
            for (int next = 0; next < queue.size(); next++) {
                if (next % LOOKOUT == 0 && isOpenSea(queue.getInt(next))) {
                    return true;
                }
                for (int side = 0; side < 4; side++) {
                    int place = beside(queue.getInt(next), side, COURSE_SIZE);
                    if (place >= 0 && !seen.get(place) && isWater(place)) {
                        seen.set(place);
                        queue.add(place);
                    }
                }
            }
            return false;
        }

        /** Whether a biome position is in the river's channel, where the bed is deep whatever the land around it is. */
        private boolean isWater(int place) {
            double x = (place / COURSE_SIZE - COURSE) * QUART;
            double z = (place % COURSE_SIZE - COURSE) * QUART;
            return distance(lum, atlas.warpX(x, z), atlas.warpZ(x, z)) < GielinorAtlas.RIVER_CHANNEL * GielinorAtlas.RIVER_VALLEY;
        }

        /** Whether a biome position is in the sea, and that is a large one. */
        private boolean isOpenSea(int place) {
            int start = cell((place / COURSE_SIZE - COURSE) * QUART, (place % COURSE_SIZE - COURSE) * QUART);
            if (!isSea(start)) {
                return false;
            }
            Arrays.setAll(marks, cell -> marks[cell] == SEA ? UNSEEN : marks[cell]);
            IntArrayList water = new IntArrayList();
            water.add(start);
            marks[start] = SEA;
            for (int next = 0; next < water.size() && water.size() < LEAST_SEA; next++) {
                for (int side = 0; side < 4; side++) {
                    int cell = beside(water.getInt(next), side, CELLS);
                    if (cell >= 0 && marks[cell] != SEA && isSea(cell)) {
                        marks[cell] = SEA;
                        water.add(cell);
                    }
                }
            }
            return water.size() >= LEAST_SEA;
        }

        private boolean isSea(int cell) {
            return atlas.isSea(blockX(cell), blockZ(cell), warpedX[cell], warpedZ[cell]);
        }
    }
}
