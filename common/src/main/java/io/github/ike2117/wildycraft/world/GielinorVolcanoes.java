package io.github.ike2117.wildycraft.world;

import java.util.Random;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The volcanoes of the Wilderness and of Karamja, and the river of lava that runs down from each of the former. There is room for one in each cell of a grid,
 * where that lies in the volcanic part of a Wilderness or well inside of a jungle. For one thread.
 */
final class GielinorVolcanoes {
    private static final long SALT = 0x564F4C43414E4FL;
    /** No river of lava ends farther from its volcano than two thirds of this, so those in the 9 cells around a position are all that matter there. */
    private static final int CELL = 640;
    private static final double FROM = 0.15;
    private static final int TRIES = 10;
    private static final int DIRECTIONS = 16;
    /** Behind the shore, in continentalness. */
    private static final double INLAND = -0.07;
    /** From the origin. */
    private static final double FAR = 900;
    /** Blocks of jungle that there have to be around the foot of one on Karamja. */
    private static final double JUNGLE = 50;
    /** The same for the Wilderness, whose neighbours must not have patches on the volcanic slopes. */
    private static final double WASTE = 15;
    /** In radii of two volcanoes, how far they are apart at the least. */
    private static final double APART = 1.2;
    /** The part of a crater's radius that is flat. */
    private static final double CRATER_FLOOR = 0.35;
    /** More than the 3D noise raises the floor of nearly any crater. */
    private static final int LAVA_DEPTH = 14;

    /**
     * A volcano's cone, with a crater in its top. {@code foot} is the Y it stands on, whatever the land around it does,
     * so that the lava in its crater can be level. Heights and depths are in blocks.
     */
    record Cone(double x, double z, double radius, double foot, double height, double craterRadius, double craterDepth, boolean isKaramja, long rank) {
        double distanceTo(double blockX, double blockZ) {
            return Math.sqrt(Mth.square(blockX - x) + Mth.square(blockZ - z));
        }

        /** How far the cone rises above its foot. */
        double rise(double distance) {
            if (distance >= radius) {
                return 0;
            }
            double slope = 1 - Math.max(distance, craterRadius) / radius;
            double crater = 1 - GielinorClimate.smoothstep(craterRadius * CRATER_FLOOR, craterRadius, distance);
            return height * slope * Math.sqrt(slope) - craterDepth * crater;
        }

        /** The ground's height offset, from the one it would have without the cone. */
        double shape(double distance, double offset) {
            double ground = Mth.lerp(GielinorClimate.smoothstep(craterRadius, radius, distance), GielinorClimate.offsetOf(foot), offset);
            return ground + GielinorClimate.offsets(rise(distance));
        }

        int lavaLevel() {
            return Mth.floor(foot + rise(0)) + LAVA_DEPTH;
        }
    }

    private final GielinorLands lands;
    private final LandCells<Cone> places = new LandCells<>(this::seek);
    private final LandCells<Cone> cones = new LandCells<>(this::settle);
    private final LandCells<LavaRivers.River> rivers = new LandCells<>(this::spring);

    GielinorVolcanoes(GielinorLands lands) {
        this.lands = lands;
    }

    /** The volcano closest to a position, or null if there is none about. No two reach into each other. */
    @Nullable Cone near(double x, double z) {
        return near(x, z, null);
    }

    private @Nullable Cone near(double x, double z, @Nullable Cone except) {
        int cellX = Mth.floor(x / CELL);
        int cellZ = Mth.floor(z / CELL);
        Cone nearest = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 9; i++) {
            Cone cone = cones.at(cellX + i % 3 - 1, cellZ + i / 3 - 1);
            double distance = cone == null || cone.equals(except) ? Double.MAX_VALUE : cone.distanceTo(x, z);
            if (distance < least) {
                least = distance;
                nearest = cone;
            }
        }
        return nearest;
    }

    /** The river of lava whose edge is the closest to a position, or null if none comes near. No two shape the same ground. */
    LavaRivers.@Nullable River river(double x, double z) {
        int cellX = Mth.floor(x / CELL);
        int cellZ = Mth.floor(z / CELL);
        LavaRivers.River nearest = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 9; i++) {
            LavaRivers.River river = rivers.at(cellX + i % 3 - 1, cellZ + i / 3 - 1);
            double edge = river == null || !river.isNear(x, z) ? Double.MAX_VALUE : river.edge(river.closest(x, z), x, z);
            if (edge < least) {
                least = edge;
                nearest = river;
            }
        }
        return nearest;
    }

    private LavaRivers.@Nullable River spring(int cellX, int cellZ) {
        Cone cone = cones.at(cellX, cellZ);
        return cone == null || cone.isKaramja() ? null : LavaRivers.plan(cone, (x, z) -> isWild(cone, x, z));
    }

    /** Whether lava may run there: in the Wilderness, away from water, and closer to its own volcano than to any other. */
    private boolean isWild(Cone own, double x, double z) {
        Cone other = near(x, z, own);
        return (other == null || other.distanceTo(x, z) > own.distanceTo(x, z) + LavaRivers.APART) && lands.mayHoldLava(lands.probe(x, z));
    }

    /** The volcano of a cell, unless one beside it is too close and chance has that go first. */
    private @Nullable Cone settle(int cellX, int cellZ) {
        Cone own = places.at(cellX, cellZ);
        if (own == null) {
            return null;
        }
        for (int i = 0; i < 9; i++) {
            Cone other = i == 4 ? null : places.at(cellX + i % 3 - 1, cellZ + i / 3 - 1);
            if (other != null && other.rank() < own.rank() && other.distanceTo(own.x(), own.z()) < APART * (own.radius() + other.radius())) {
                return null;
            }
        }
        return own;
    }

    private @Nullable Cone seek(int cellX, int cellZ) {
        Random random = new Random(LandCells.hash(lands.seed() ^ SALT, cellX, cellZ));
        boolean isLarge = random.nextBoolean();
        long rank = random.nextLong();
        for (int i = 0; i < TRIES; i++) {
            double x = (cellX + FROM + (1 - 2 * FROM) * random.nextDouble()) * CELL;
            double z = (cellZ + FROM + (1 - 2 * FROM) * random.nextDouble()) * CELL;
            if (x * x + z * z < FAR * FAR) {
                continue;
            }
            LandPlace middle = lands.probe(x, z);
            GielinorRegion region = lands.climateRegion(middle);
            boolean isVolcanic = region == GielinorRegion.WILDERNESS && lands.volcanic(middle) > 0;
            if (isVolcanic || region == GielinorRegion.KARAMJA) {
                Cone cone = cone(x, z, !isVolcanic, isLarge, rank);
                if (hasRoom(cone, region)) {
                    return cone;
                }
            }
        }
        return null;
    }

    private static Cone cone(double x, double z, boolean isKaramja, boolean isLarge, long rank) {
        if (isKaramja) {
            return new Cone(x, z, 270, 74, 175, 62, 46, true, rank);
        }
        return isLarge ? new Cone(x, z, 195, 96, 125, 46, 40, false, rank) : new Cone(x, z, 165, 94, 95, 38, 36, false, rank);
    }

    private boolean hasRoom(Cone cone, GielinorRegion region) {
        double away = cone.radius() + (cone.isKaramja() ? JUNGLE : WASTE);
        for (int i = 0; i < DIRECTIONS; i++) {
            double angle = i * 2 * Math.PI / DIRECTIONS;
            LandPlace place = lands.probe(cone.x() + away * StrictMath.cos(angle), cone.z() + away * StrictMath.sin(angle));
            if (place.get(LandPlace.Measure.CONTINENTS) < INLAND || lands.climateRegion(place) != region) {
                return false;
            }
        }
        return lands.probe(cone.x(), cone.z()).get(LandPlace.Measure.CONTINENTS) >= INLAND;
    }
}
