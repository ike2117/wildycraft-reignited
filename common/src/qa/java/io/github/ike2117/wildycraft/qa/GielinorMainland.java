package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;

/** The land that hangs together with the origin, on a coarse grid: which lands border on Misthalin, and how far it all goes. */
final class GielinorMainland {
    private static final int STEP = 50;
    private static final int REACH = 2600;
    private static final int SIZE = 2 * REACH / STEP + 1;
    /** The fewest places at which two samples lie on either side of a border that is more than a touch. */
    private static final int BORDER = 3;
    /** Smaller waters than this many samples are lakes. */
    private static final int SEA = 60;
    /** A circle well behind Misthalin's neighbours, and how many sides it has. */
    private static final double RIM = 2500;
    private static final int RIM_PLACES = 96;
    private static final int SIDES = 8;
    /** Regions that belong together, by one of them. */
    private static final Map<GielinorBiome, GielinorBiome> PART_OF = Map.of(
            GielinorBiome.MISTHALIN_WOODS, GielinorBiome.MISTHALIN_PLAINS,
            GielinorBiome.WILDERNESS_VOLCANIC, GielinorBiome.WILDERNESS,
            GielinorBiome.MORYTANIA_FOREST, GielinorBiome.MORYTANIA_SWAMP,
            GielinorBiome.KHARIDIAN_OASIS, GielinorBiome.KHARIDIAN_DESERT,
            GielinorBiome.KARAMJA_VOLCANO, GielinorBiome.KARAMJA_JUNGLE,
            GielinorBiome.FREMENNIK_PEAKS, GielinorBiome.FREMENNIK_ICELANDS,
            GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_MUSHROOM_FOREST,
            GielinorBiome.FOSSIL_VALLEY, GielinorBiome.FOSSIL_MUSHROOM_FOREST);

    private final GielinorBiome[] lands = new GielinorBiome[SIZE * SIZE];
    private final boolean[] misthalin;
    private final boolean[] mainland;
    private final Map<GielinorBiome, Double> neighbours = new EnumMap<>(GielinorBiome.class);
    private int coast;

    private GielinorMainland(Climate.Sampler sampler) {
        for (int place = 0; place < lands.length; place++) {
            lands[place] = land(block(place / SIZE), block(place % SIZE), sampler);
        }
        int origin = place(0, 0);
        misthalin = spread(origin, land -> land == GielinorBiome.MISTHALIN_PLAINS);
        mainland = spread(origin, land -> land != GielinorBiome.GIELINOR_OCEAN);
        borders();
    }

    static GielinorMainland of(Climate.Sampler sampler) {
        return new GielinorMainland(sampler);
    }

    /** The lands with a border to the Misthalin around the origin, and the directions from the origin to those borders. */
    Map<GielinorBiome, Double> neighbours() {
        return neighbours;
    }

    /** How long Misthalin's own coast is, roughly and in blocks. */
    int coast() {
        return coast * STEP;
    }

    /** On how many of eight sides one gets from the origin to far behind Misthalin's neighbours without crossing the sea. */
    int openSides() {
        boolean[] open = new boolean[SIDES];
        for (int i = 0; i < RIM_PLACES; i++) {
            double angle = 2 * Math.PI * i / RIM_PLACES;
            open[i * SIDES / RIM_PLACES] |= mainland[place(RIM * Math.cos(angle), RIM * Math.sin(angle))];
        }
        int count = 0;
        for (boolean side : open) {
            count += side ? 1 : 0;
        }
        return count;
    }

    private static int block(int index) {
        return index * STEP - REACH;
    }

    private static int place(double x, double z) {
        return (int) Math.round((x + REACH) / STEP) * SIZE + (int) Math.round((z + REACH) / STEP);
    }

    /** The group of regions that a place belongs to, or the sea. */
    static GielinorBiome land(int x, int z, Climate.Sampler sampler) {
        if (GielinorMap.biome(x, z, sampler) == GielinorBiome.GIELINOR_OCEAN) {
            return GielinorBiome.GIELINOR_OCEAN;
        }
        GielinorBiome region = GielinorBiomeSource.region(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler);
        return group(region);
    }

    /** The one that stands for all regions that belong together with one. */
    static GielinorBiome group(GielinorBiome region) {
        return PART_OF.getOrDefault(region, region);
    }

    /** The place beside another one on a square grid, or -1 off the grid. */
    static int beside(int place, int side, int size) {
        int column = place / size + (side == 0 ? 1 : side == 1 ? -1 : 0);
        int row = place % size + (side == 2 ? 1 : side == 3 ? -1 : 0);
        return column < 0 || row < 0 || column >= size || row >= size ? -1 : column * size + row;
    }

    /** All places that hang together with one. */
    private boolean[] spread(int from, Predicate<GielinorBiome> through) {
        boolean[] seen = new boolean[SIZE * SIZE];
        int[] queue = new int[SIZE * SIZE];
        int end = 0;
        queue[end++] = from;
        seen[from] = true;
        for (int next = 0; next < end; next++) {
            for (int side = 0; side < 4; side++) {
                int place = beside(queue[next], side, SIZE);
                if (place >= 0 && !seen[place] && through.test(lands[place])) {
                    seen[place] = true;
                    queue[end++] = place;
                }
            }
        }
        return seen;
    }

    private void borders() {
        Map<GielinorBiome, double[]> sums = new EnumMap<>(GielinorBiome.class);
        boolean[] sea = new boolean[SIZE * SIZE];
        for (int place = 0; place < lands.length; place++) {
            for (int side = 0; side < 4 && misthalin[place]; side++) {
                int other = beside(place, side, SIZE);
                if (other < 0 || misthalin[other]) {
                    continue;
                }
                if (lands[other] == GielinorBiome.GIELINOR_OCEAN) {
                    sea = sea[other] ? sea : join(sea, spread(other, land -> land == GielinorBiome.GIELINOR_OCEAN));
                    coast += sea[other] ? 1 : 0;
                    continue;
                }
                double[] sum = sums.computeIfAbsent(lands[other], any -> new double[3]);
                sum[0] += block(place / SIZE);
                sum[1] += block(place % SIZE);
                sum[2]++;
            }
        }
        sums.forEach((biome, sum) -> {
            if (sum[2] >= BORDER) {
                neighbours.put(biome, (Math.atan2(sum[1], sum[0]) + 2 * Math.PI) % (2 * Math.PI));
            }
        });
    }

    /** Adds a water to the known sea if it is no lake. */
    private static boolean[] join(boolean[] sea, boolean[] water) {
        int size = 0;
        for (boolean wet : water) {
            size += wet ? 1 : 0;
        }
        for (int i = 0; i < sea.length && size > SEA; i++) {
            sea[i] |= water[i];
        }
        return sea;
    }
}
