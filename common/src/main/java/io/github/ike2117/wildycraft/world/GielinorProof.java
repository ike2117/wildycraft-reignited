package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Anchor;
import io.github.ike2117.wildycraft.world.GielinorLayout.Cone;
import io.github.ike2117.wildycraft.world.GielinorLayout.Land;
import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import io.github.ike2117.wildycraft.world.GielinorLayout.Reach;
import io.github.ike2117.wildycraft.world.GielinorSites.Site;
import java.util.List;

/** Looks at a layout as if from above, on a coarse grid, and tells whether it keeps to the rules of Gielinor. */
final class GielinorProof {
    /** All regions are within this distance. */
    static final int REACH = 2700;
    private static final int GRID = 90;
    private static final int CELLS = 2 * REACH / GRID + 1;
    /** Two sites meet where one is closer by no more than this, in radii, and a third is not. */
    private static final double MEETING = 0.12;
    /** Snow and heat keep apart by this. Where the warp stretches a border they would meet otherwise. */
    private static final double APART = 0.16;
    /** Farther from land than this many blocks, neighbours do not matter. */
    private static final double SHALLOWS = -260;
    /** The least land that each region has, in cells: about half a square kilometre for a group and less for a part of one. */
    private static final int LEAST_LAND = 40;
    private static final int LEAST_PART = 18;
    private static final int MOST_NEIGHBOURS = 5;
    private static final int LEAST_NEIGHBOURS = 2;
    /** A border of fewer cells than this may or may not be there in the world. */
    private static final int BORDER = 4;
    /** Nor may a land that is this close to Misthalin, in radii. */
    private static final double TOUCH = 0.1;
    /** The origin has Misthalin around it up to here. */
    private static final double HEART = 400;
    private static final int DIRECTIONS = 12;

    private static final int NO_LAND = -1;
    private static final int[] GROUP_OF = groups();
    private static final int MISTHALIN = GielinorBiome.MISTHALIN_PLAINS.ordinal();

    private final GielinorLayout layout;
    /** The biome of each cell's land by its number, or {@link #NO_LAND}. */
    private final int[][] cells = new int[CELLS][CELLS];
    private final int[] land = new int[GielinorBiome.ALL.size()];
    private final int[] borders = new int[GielinorBiome.ALL.size()];
    private final boolean[] close = new boolean[GielinorBiome.ALL.size()];

    private GielinorProof(GielinorLayout layout) {
        this.layout = layout;
    }

    private static int[] groups() {
        int[] groups = new int[GielinorBiome.ALL.size()];
        for (GielinorBiome biome : GielinorBiome.ALL) {
            groups[biome.ordinal()] = switch (biome) {
                case WILDERNESS_VOLCANIC -> GielinorBiome.WILDERNESS.ordinal();
                case MORYTANIA_FOREST -> GielinorBiome.MORYTANIA_SWAMP.ordinal();
                default -> biome.ordinal();
            };
        }
        return groups;
    }

    static boolean holds(GielinorLayout layout) {
        GielinorProof proof = new GielinorProof(layout);
        return proof.heart() && proof.volcanoes() && proof.climates() && proof.sizes() && proof.neighbours();
    }

    /** Which of the sites meet each other somewhere on the map. */
    static boolean[][] meetings(GielinorSites sites) {
        List<Site> all = sites.sites();
        boolean[][] meet = new boolean[all.size()][all.size()];
        double[] distances = new double[all.size()];
        for (int x = -REACH; x <= REACH; x += GRID) {
            for (int z = -REACH; z <= REACH; z += GRID) {
                double nearest = GielinorSites.distance(sites.home(), x, z);
                for (int i = 0; i < distances.length; i++) {
                    distances[i] = all.get(i).distanceTo(x, z);
                    nearest = Math.min(nearest, distances[i]);
                }
                meet(meet, distances, nearest + MEETING);
            }
        }
        return meet;
    }

    private static void meet(boolean[][] meet, double[] distances, double within) {
        for (int i = 1; i < distances.length; i++) {
            for (int j = 0; j < i && distances[i] < within; j++) {
                meet[i][j] |= distances[j] < within;
            }
        }
    }

    private boolean heart() {
        for (int i = 0; i < DIRECTIONS; i++) {
            double angle = 2 * Math.PI * i / DIRECTIONS;
            double x = HEART * StrictMath.cos(angle);
            double z = HEART * StrictMath.sin(angle);
            if (nearest(x, z).biome() != GielinorBiome.MISTHALIN_PLAINS || inland(x, z) < 0) {
                return false;
            }
        }
        return true;
    }

    /** Volcanoes stand on dry land of their own region, away from each other and from rivers. */
    private boolean volcanoes() {
        for (Cone cone : layout.cones()) {
            boolean karamja = cone.equals(layout.volcano());
            for (int i = 0; i < DIRECTIONS; i++) {
                double angle = 2 * Math.PI * i / DIRECTIONS;
                double x = cone.x() + cone.radius() * StrictMath.cos(angle);
                double z = cone.z() + cone.radius() * StrictMath.sin(angle);
                GielinorBiome biome = nearest(x, z).biome();
                boolean own = karamja ? biome == GielinorBiome.KARAMJA_JUNGLE
                        : biome == GielinorBiome.WILDERNESS || biome == GielinorBiome.WILDERNESS_VOLCANIC;
                if (!own || inland(x, z) < 40) {
                    return false;
                }
            }
            for (Reach river : layout.rivers()) {
                if (river.distanceTo(cone.x(), cone.z()) < cone.radius()) {
                    return false;
                }
            }
        }
        return true;
    }

    private Anchor nearest(double x, double z) {
        Anchor nearest = layout.anchors().get(0);
        double least = Double.MAX_VALUE;
        for (Anchor anchor : layout.anchors()) {
            double distance = anchor.distanceTo(x, z);
            if (distance < least) {
                least = distance;
                nearest = anchor;
            }
        }
        return nearest;
    }

    /** Roughly how far a position is from the closest shore; negative at sea. */
    private double inland(double x, double z) {
        double inland = Double.NEGATIVE_INFINITY;
        double island = Double.NEGATIVE_INFINITY;
        for (Land land : layout.lands()) {
            if (land.island()) {
                island = Math.max(island, land.inland(x, z));
            } else {
                inland = Math.max(inland, land.inland(x, z));
            }
        }
        for (Oval sea : layout.seas()) {
            inland = Math.min(inland, -sea.inside(x, z));
        }
        return Math.max(inland, island);
    }

    /** Fills in the cells. False if snow meets a hot land or a volcano's. */
    private boolean climates() {
        for (int column = 0; column < CELLS; column++) {
            for (int row = 0; row < CELLS; row++) {
                double x = column * GRID - REACH;
                double z = row * GRID - REACH;
                cells[column][row] = NO_LAND;
                double inland = x * x + z * z > (double) REACH * REACH ? Double.NEGATIVE_INFINITY : inland(x, z);
                if (inland > SHALLOWS && !climate(column, row, x, z, inland > 0)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean climate(int column, int row, double x, double z, boolean dry) {
        double cold = Double.MAX_VALUE;
        double hot = Double.MAX_VALUE;
        double nearest = Double.MAX_VALUE;
        double home = Double.MAX_VALUE;
        GielinorBiome biome = GielinorBiome.MISTHALIN_PLAINS;
        for (Anchor anchor : layout.anchors()) {
            double distance = anchor.distanceTo(x, z);
            if (distance < nearest) {
                nearest = distance;
                biome = anchor.biome();
            }
            switch (anchor.biome()) {
                case TROLL_COUNTRY, FREMENNIK_ICELANDS -> cold = Math.min(cold, distance);
                case KHARIDIAN_DESERT, KARAMJA_JUNGLE, VARLAMORE_SAVANNAH, WILDERNESS_VOLCANIC -> hot = Math.min(hot, distance);
                case MISTHALIN_PLAINS -> home = Math.min(home, distance);
                default -> {
                    // Goes with both.
                }
            }
        }
        if (home < nearest + TOUCH) {
            touch(x, z, nearest + TOUCH);
        }
        if (dry) {
            cells[column][row] = biome.ordinal();
            land[biome.ordinal()]++;
        }
        return Math.max(cold, hot) > nearest + APART;
    }

    /** Notes whose land may meet Misthalin's. */
    private void touch(double x, double z, double within) {
        for (Anchor anchor : layout.anchors()) {
            if (anchor.distanceTo(x, z) < within) {
                close[GROUP_OF[anchor.biome().ordinal()]] = true;
            }
        }
    }

    private boolean sizes() {
        for (Anchor anchor : layout.anchors()) {
            int biome = anchor.biome().ordinal();
            boolean part = switch (anchor.biome()) {
                case WILDERNESS, WILDERNESS_VOLCANIC, MORYTANIA_FOREST, MORYTANIA_SWAMP -> true;
                default -> false;
            };
            if (land[biome] < (part ? LEAST_PART : LEAST_LAND)) {
                return false;
            }
        }
        return true;
    }

    /** Whether the right number of groups border on Misthalin, however the warp bends the borders. */
    private boolean neighbours() {
        for (int column = 1; column < CELLS; column++) {
            for (int row = 1; row < CELLS; row++) {
                border(cells[column][row], cells[column - 1][row]);
                border(cells[column][row], cells[column][row - 1]);
            }
        }
        int least = 0;
        int most = 0;
        for (int group = 0; group < borders.length; group++) {
            least += borders[group] >= BORDER ? 1 : 0;
            most += close[group] && group != MISTHALIN ? 1 : 0;
        }
        return least >= LEAST_NEIGHBOURS && most <= MOST_NEIGHBOURS;
    }

    private void border(int one, int other) {
        if (one == NO_LAND || other == NO_LAND || GROUP_OF[one] == GROUP_OF[other]) {
            return;
        }
        if (one == MISTHALIN || other == MISTHALIN) {
            borders[GROUP_OF[one == MISTHALIN ? other : one]]++;
        }
    }
}
