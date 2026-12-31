package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;

/** Whose land there is on a square grid around the origin of one world, and how it hangs together. Rivers belong to the land they run through. */
final class LandGrid {
    /** Biomes that are parts of one land, by the one that stands for it. */
    private static final Map<GielinorBiome, GielinorBiome> PART_OF = Map.of(
            GielinorBiome.MISTHALIN_WOODS, GielinorBiome.MISTHALIN_PLAINS,
            GielinorBiome.WILDERNESS_VOLCANIC, GielinorBiome.WILDERNESS,
            GielinorBiome.MORYTANIA_FOREST, GielinorBiome.MORYTANIA_SWAMP,
            GielinorBiome.KHARIDIAN_OASIS, GielinorBiome.KHARIDIAN_DESERT,
            GielinorBiome.KARAMJA_VOLCANO, GielinorBiome.KARAMJA_JUNGLE,
            GielinorBiome.FREMENNIK_PEAKS, GielinorBiome.FREMENNIK_ICELANDS,
            GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_MUSHROOM_FOREST,
            GielinorBiome.FOSSIL_VALLEY, GielinorBiome.FOSSIL_MUSHROOM_FOREST);

    private final int reach;
    private final int step;
    private final int size;
    private final GielinorBiome[] lands;

    /** One land without a gap, or one sea. {@code open} is whether it goes on beyond the grid. */
    record Area(GielinorBiome land, List<Integer> places, double nearest, boolean open) {
    }

    private LandGrid(int reach, int step) {
        this.reach = reach;
        this.step = step;
        this.size = 2 * reach / step + 1;
        this.lands = new GielinorBiome[size * size];
    }

    static LandGrid of(Climate.Sampler sampler, int reach, int step) {
        LandGrid grid = new LandGrid(reach, step);
        for (int place = 0; place < grid.lands.length; place++) {
            grid.lands[place] = land(grid.x(place), grid.z(place), sampler);
        }
        return grid;
    }

    /** The land that a place belongs to, or the sea. */
    static GielinorBiome land(int x, int z, Climate.Sampler sampler) {
        int quartX = QuartPos.fromBlock(x);
        int quartZ = QuartPos.fromBlock(z);
        return GielinorBiomeSource.isSea(quartX, quartZ, sampler) ? GielinorBiome.GIELINOR_OCEAN
                : group(GielinorBiomeSource.region(quartX, quartZ, sampler));
    }

    /** The biome that stands for all parts of the land that one belongs to. */
    static GielinorBiome group(GielinorBiome region) {
        return PART_OF.getOrDefault(region, region);
    }

    /** The place beside another one on a square grid, or -1 off the grid. */
    static int beside(int place, int side, int size) {
        int column = place / size + (side == 0 ? 1 : side == 1 ? -1 : 0);
        int row = place % size + (side == 2 ? 1 : side == 3 ? -1 : 0);
        return column < 0 || row < 0 || column >= size || row >= size ? -1 : column * size + row;
    }

    int x(int place) {
        return place / size * step - reach;
    }

    int z(int place) {
        return place % size * step - reach;
    }

    GielinorBiome at(int place) {
        return lands[place];
    }

    /** The land or sea on the other side of an area's edge at a place, or null if the place is inside it. */
    GielinorBiome beyond(int place) {
        for (int side = 0; side < 4; side++) {
            int beside = beside(place, side, size);
            if (beside >= 0 && lands[beside] != lands[place]) {
                return lands[beside];
            }
        }
        return null;
    }

    /** How wide an area is: the side of a square that is as large. */
    double width(Area area) {
        return step * Math.sqrt(area.places().size());
    }

    /** The place of the sample that is the closest to a column, or -1 off the grid. */
    int place(int x, int z) {
        int column = Math.floorDiv(x + reach + step / 2, step);
        int row = Math.floorDiv(z + reach + step / 2, step);
        return column < 0 || row < 0 || column >= size || row >= size ? -1 : column * size + row;
    }

    /** How many samples of an area are no more than so many blocks from the origin along X and Z. */
    long within(Area area, int blocks) {
        return area.places().stream().filter(place -> Math.abs(x(place)) <= blocks && Math.abs(z(place)) <= blocks).count();
    }

    /** All areas of the grid. */
    List<Area> areas() {
        List<Area> areas = new ArrayList<>();
        boolean[] seen = new boolean[lands.length];
        for (int place = 0; place < lands.length; place++) {
            if (!seen[place]) {
                areas.add(area(place, seen));
            }
        }
        return areas;
    }

    private Area area(int from, boolean[] seen) {
        List<Integer> places = new ArrayList<>(List.of(from));
        seen[from] = true;
        double nearest = Double.MAX_VALUE;
        boolean open = false;
        for (int next = 0; next < places.size(); next++) {
            int place = places.get(next);
            nearest = Math.min(nearest, Math.hypot(x(place), z(place)));
            for (int side = 0; side < 4; side++) {
                int beside = beside(place, side, size);
                open |= beside < 0;
                if (beside >= 0 && !seen[beside] && lands[beside] == lands[from]) {
                    seen[beside] = true;
                    places.add(beside);
                }
            }
        }
        return new Area(lands[from], places, nearest, open);
    }

    /** By land, how wide the area is that a place of that land is in, on average over all of them. So a sliver counts for little, as few players ever stand in one. */
    static final class Widths {
        private final Map<GielinorBiome, double[]> sums = new EnumMap<>(GielinorBiome.class);

        void add(GielinorBiome land, double width, long places) {
            double[] sum = sums.computeIfAbsent(land, any -> new double[2]);
            sum[0] += width * places;
            sum[1] += places;
        }

        double of(GielinorBiome land) {
            double[] sum = sums.get(land);
            return sum == null ? 0 : sum[0] / sum[1];
        }
    }
}
