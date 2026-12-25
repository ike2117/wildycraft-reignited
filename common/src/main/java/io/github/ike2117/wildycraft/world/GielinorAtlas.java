package io.github.ike2117.wildycraft.world;

import java.util.List;
import net.minecraft.util.Mth;

/**
 * The map of Gielinor: where each region lies around the origin, and what land it lies on. Terrain
 * ({@link GielinorLandform}) and biomes ({@link GielinorBiomeSource}) both read it, so a region's mountains, swamp or
 * sea are always under the biome that belongs there.
 *
 * <p>North is -Z and east is +X. Positions are "warped" block positions: world positions shifted by the temperature and
 * humidity noise, which bends every border differently in each world. Within {@link #CORE} blocks the map decides
 * alone, and beyond {@link #RIM} the climate noise does. In between, one fades into the other.
 *
 * <p>Pure functions of their arguments. World generation calls them from many threads.
 */
final class GielinorAtlas {
    static final double CORE = 2800;
    static final double RIM = 3400;

    /** How far one unit of climate noise moves a border. */
    private static final double WARP = 420;
    /** The warp fades in between these distances, so the origin is in Misthalin in every world. */
    private static final double WARP_FROM = 100;
    private static final double WARP_TO = 1200;
    /** Closer to Karamja's volcano the warp weakens by this much, or it would pull the cone out of shape. */
    private static final double CALM = 0.88;
    private static final double CALM_TO = 300;
    private static final double CALM_FROM = 900;
    /** The heartland's land is fixed up to the first distance and free from the second. */
    private static final double HEART = 96;
    private static final double HEART_EDGE = 460;
    private static final double HEART_EROSION = 0.36;
    /** Weirdness there: gentle ground, far from the rivers at zero. */
    private static final double HEART_RIDGES = 0.3;
    /** How quickly the land changes from one region to the next. Higher is more abrupt. */
    private static final double REGION_SHARPNESS = 14;
    /** Half the width of an authored river valley. */
    private static final double RIVER_VALLEY = 150;
    /** The part of a valley's half width over which the banks rise from the river's bed. */
    private static final double RIVER_BANK = 0.3;
    private static final double RIVER_BED = 56;
    /** The narrowest range of weirdness over which {@link #crests} changes sign within the map. */
    private static final double MIN_CREST = 0.05;
    /** The bog's middle height: just above the water in some places and just below it in others. */
    private static final double BOG = 62.1;
    /** How much of its own hills and hollows the swamp loses. */
    private static final double BOG_FLATNESS = 0.88;
    /** How far from the sea dunes, cliffs and bog begin, in blocks. */
    private static final double SHORE_STRIP = 90;
    /** Heights in blocks. */
    private static final double DUNE = 9;
    private static final double DESERT_CLIFF = 15;
    private static final double SAVANNAH_CLIFF = 13;
    /** Beyond this many radii from its middle a region's {@link #share} is nothing. */
    private static final double REACH = 1.7;
    private static final double MAX_CLIMATE = 1.2;
    /** The depth function has the ground at Y = 128 + 128 * offset. */
    private static final double BLOCKS_PER_OFFSET = 128;
    /** The part of a crater's radius that is flat. */
    private static final double CRATER_FLOOR = 0.35;
    private static final int LAVA_DEPTH = 6;
    /** Where the slopes of Karamja's volcano are too high for the jungle, in blocks above its foot. */
    private static final double BARE_SLOPES = 34;
    /** {@link #craterLava} outside craters. */
    static final int NO_LAVA = Integer.MIN_VALUE;

    /** An ellipse of dry land. */
    private record Land(double x, double z, double radiusX, double radiusZ) {
        /** Roughly how many blocks inside the shore a position is; negative at sea. */
        double inland(double wx, double wz) {
            return (1 - distance(wx, wz, x, z, radiusX, radiusZ)) * Math.min(radiusX, radiusZ);
        }
    }

    /**
     * The middle of a region. {@code erosion} is the vanilla terrain parameter there (-1 is alpine, 1 is flat),
     * {@code variety} how much of the noise's own erosion is added. {@code uplift} raises the ground, in units of 128
     * blocks. {@code dryness} fills in the noise's own river valleys: from about 0.15, only mapped rivers are left.
     */
    private record Anchor(GielinorBiome biome, double x, double z, double radiusX, double radiusZ, double erosion,
                          double variety, double uplift, double dryness) {
        double distanceTo(double wx, double wz) {
            return distance(wx, wz, x, z, radiusX, radiusZ);
        }
    }

    /**
     * A volcano's cone, with a crater in its top. {@code foot} is the Y it stands on, whatever the land around it does,
     * so that the lava in its crater can be level. Heights and depths are in blocks.
     */
    private record Cone(double x, double z, double radius, double foot, double height, double craterRadius,
                        double craterDepth) {
        double distanceTo(double wx, double wz) {
            return Math.sqrt(Mth.square(wx - x) + Mth.square(wz - z));
        }

        /** How far the cone rises above its foot. */
        double rise(double distance) {
            if (distance >= radius) {
                return 0;
            }
            double slope = 1 - Math.max(distance, craterRadius) / radius;
            double crater = 1 - smoothstep(craterRadius * CRATER_FLOOR, craterRadius, distance);
            return height * slope * Math.sqrt(slope) - craterDepth * crater;
        }

        /** The ground's height offset, from the one it would have without the cone. */
        double shape(double wx, double wz, double offset) {
            double distance = distanceTo(wx, wz);
            double ground = Mth.lerp(smoothstep(craterRadius, radius, distance), offsetOf(foot), offset);
            return ground + rise(distance) / BLOCKS_PER_OFFSET;
        }

        int lavaLevel() {
            return Mth.floor(foot + rise(0)) + LAVA_DEPTH;
        }
    }

    /** A straight stretch of river. The warp bends it. */
    private record Reach(double fromX, double fromZ, double toX, double toZ) {
        double distanceTo(double wx, double wz) {
            double dx = toX - fromX;
            double dz = toZ - fromZ;
            double along = Mth.clamp(((wx - fromX) * dx + (wz - fromZ) * dz) / (dx * dx + dz * dz), 0, 1);
            return Math.sqrt(Mth.square(wx - fromX - along * dx) + Mth.square(wz - fromZ - along * dz));
        }
    }

    private static final List<Land> LANDS = List.of(
            // The mainland: heartland, north, Morytania, the desert, Kandarin and Tirannwn.
            new Land(0, -50, 1250, 900),
            new Land(-250, -1300, 1450, 620),
            new Land(650, -1500, 850, 820),
            new Land(1350, 0, 640, 850),
            new Land(1000, 1250, 850, 780),
            new Land(-1080, 100, 640, 800),
            new Land(-1420, 1050, 560, 620),
            // Karamja, Varlamore and Fossil Island lie across the sea.
            new Land(-480, 1800, 520, 420),
            new Land(-2400, 450, 430, 720),
            new Land(2280, -1300, 400, 400),
            // The Fremennik Isles.
            new Land(-1900, -1480, 190, 150),
            new Land(-2160, -1200, 160, 150),
            new Land(-1800, -1960, 210, 140));

    private static final List<Anchor> ANCHORS = List.of(
            new Anchor(GielinorBiome.MISTHALIN_PLAINS, 150, 50, 700, 620, 0.35, 0.4, 0.04, 0.16),
            new Anchor(GielinorBiome.MISTHALIN_PLAINS, -420, 200, 420, 560, 0.2, 0.4, 0.04, 0.12),
            new Anchor(GielinorBiome.KANDARIN_WOODLANDS, -1180, 50, 560, 760, 0.0, 0.5, 0.03, 0),
            // White Wolf Mountain, between Asgarnia and Kandarin.
            new Anchor(GielinorBiome.TROLL_COUNTRY, -720, -420, 170, 330, -0.6, 0.15, 0.12, 0.1),
            new Anchor(GielinorBiome.TROLL_COUNTRY, -420, -1300, 480, 520, -0.75, 0.15, 0.1, 0.1),
            new Anchor(GielinorBiome.FREMENNIK_ICELANDS, -1350, -1350, 640, 560, -0.3, 0.4, 0.02, 0),
            new Anchor(GielinorBiome.WILDERNESS, 550, -1150, 700, 480, 0.15, 0.5, 0.04, 0.22),
            new Anchor(GielinorBiome.WILDERNESS_VOLCANIC, 600, -2000, 640, 460, -0.45, 0.3, 0.06, 0.2),
            new Anchor(GielinorBiome.MORYTANIA_FOREST, 1450, -480, 520, 400, 0.05, 0.4, 0.03, 0.05),
            new Anchor(GielinorBiome.MORYTANIA_SWAMP, 1400, 330, 520, 480, 0.8, 0.1, 0.02, 0.16),
            new Anchor(GielinorBiome.KHARIDIAN_DESERT, 1000, 1400, 800, 700, 0.3, 0.4, 0.04, 0.25),
            new Anchor(GielinorBiome.KARAMJA_JUNGLE, -480, 1800, 620, 560, 0.0, 0.4, 0.02, 0.12),
            new Anchor(GielinorBiome.TIRANNWN_FOREST, -1500, 1200, 560, 560, -0.25, 0.4, 0.03, 0),
            new Anchor(GielinorBiome.VARLAMORE_SAVANNAH, -2450, 450, 560, 800, 0.1, 0.5, 0.04, 0.08),
            new Anchor(GielinorBiome.FOSSIL_MUSHROOM_FOREST, 2300, -1300, 420, 420, 0.35, 0.3, 0.01, 0.05));

    private static final Cone KARAMJA_VOLCANO = new Cone(-480, 1780, 270, 74, 109, 62, 28);
    private static final List<Cone> CONES = List.of(
            KARAMJA_VOLCANO,
            new Cone(420, -2030, 210, 98, 77, 48, 26),
            new Cone(860, -1890, 170, 96, 58, 40, 22));

    private static final List<Reach> RIVERS = List.of(
            // The Lum, past the origin to the southern sea.
            new Reach(330, -700, 290, -150),
            new Reach(290, -150, 340, 300),
            new Reach(340, 300, 250, 950),
            // The Salve, Morytania's border.
            new Reach(900, -820, 850, 0),
            new Reach(850, 0, 930, 640),
            // The Elid, through the desert.
            new Reach(1080, 800, 1020, 1400),
            new Reach(1020, 1400, 1120, 2100));

    private GielinorAtlas() {
    }

    static double warpX(double x, double z, double temperature) {
        return x + warp(x, z, temperature);
    }

    static double warpZ(double x, double z, double humidity) {
        return z + warp(x, z, humidity);
    }

    private static double warp(double x, double z, double noise) {
        double strength = smoothstep(WARP_FROM, WARP_TO, Math.sqrt(x * x + z * z));
        double volcano = KARAMJA_VOLCANO.distanceTo(x, z);
        strength *= 1 - CALM * (1 - smoothstep(CALM_TO, CALM_FROM, volcano));
        return WARP * Mth.clamp(noise, -MAX_CLIMATE, MAX_CLIMATE) * strength;
    }

    /** Whether a position is so far out that no warp can bring it back to where the map counts. */
    static boolean offTheMap(double x, double z) {
        return x * x + z * z > Mth.square(RIM + 2 * WARP * MAX_CLIMATE);
    }

    /** 1 where the map decides, 0 where the climate does. */
    static double authority(double wx, double wz) {
        return 1 - smoothstep(CORE, RIM, Math.sqrt(wx * wx + wz * wz));
    }

    /** 1 around the origin, 0 outside the heartland. */
    static double heart(double x, double z) {
        return 1 - smoothstep(HEART, HEART_EDGE, Math.sqrt(x * x + z * z));
    }

    /** Continentalness: below -0.19 is sea, -0.19 to -0.11 is coast. */
    static double continents(double x, double z, double wx, double wz, double noise) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return noise;
        }
        double mapped = Mth.clamp(-0.15 + inland(wx, wz) / 1500, -0.75, 0.42) + 0.17 * noise;
        return Mth.lerp(heart(x, z), Mth.lerp(authority, noise, mapped), 0.2);
    }

    private static double inland(double wx, double wz) {
        double inland = -4000;
        for (Land land : LANDS) {
            inland = Math.max(inland, land.inland(wx, wz));
        }
        return inland;
    }

    static double erosion(double x, double z, double wx, double wz, double noise) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return noise;
        }
        double mapped = unshattered(regional(wx, wz, Channel.EROSION, noise));
        return Mth.lerp(heart(x, z), Mth.lerp(authority, noise, mapped), HEART_EROSION);
    }

    /**
     * Vanilla breaks up the land where erosion is between about 0.4 and 0.6, into overhangs and floating rocks. This
     * keeps it below or above, but for a narrow step between the two.
     */
    private static double unshattered(double erosion) {
        // The step is centred on 0.48, halfway from 0.36 to 0.6, so both branches meet there.
        double step = Mth.lerp(smoothstep(0.465, 0.495, erosion), 0.36, 0.6);
        return erosion < 0.48 ? Math.min(erosion, step) : Math.max(erosion, step);
    }

    /**
     * Weirdness: rivers run where it is zero, and the ground rises with the distance from it. Its sign only tells woods
     * from plains and may flip from one block to the next, so terrain has to use either its size or {@link #crests}.
     */
    static double ridges(double x, double z, double wx, double wz, double noise) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return noise;
        }
        double heart = heart(x, z);
        double height = Mth.lerp(heart, height(wx, wz, authority, dryness(wx, wz, authority), noise), HEART_RIDGES);
        return heart > 0.5 ? -height : Math.copySign(height, noise);
    }

    /** The same with a smooth change of sign, where the land has no river to change it at. */
    static double crests(double x, double z, double wx, double wz, double noise) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return noise;
        }
        double dryness = dryness(wx, wz, authority);
        double softness = Math.max(dryness, authority * MIN_CREST);
        double sign = noise / Math.sqrt(noise * noise + softness * softness);
        return Mth.lerp(heart(x, z), sign * height(wx, wz, authority, dryness, noise), -HEART_RIDGES);
    }

    private static double dryness(double wx, double wz, double authority) {
        return authority * regional(wx, wz, Channel.DRYNESS, 0);
    }

    /** The size of the weirdness. */
    private static double height(double wx, double wz, double authority, double dryness, double noise) {
        double height = Math.sqrt(noise * noise + dryness * dryness);
        double across = acrossValley(wx, wz);
        double beside = Mth.lerp(smoothstep(0.35, 1, across), 0.4 * across, height);
        return Mth.lerp(authority, height, beside);
    }

    /** 0 in the middle of a mapped river, 1 at the edge of its valley and beyond. */
    private static double acrossValley(double wx, double wz) {
        double nearest = RIVER_VALLEY;
        for (Reach reach : RIVERS) {
            nearest = Math.min(nearest, reach.distanceTo(wx, wz));
        }
        return nearest / RIVER_VALLEY;
    }

    /** The terrain's height offset, in units of 128 blocks, from the one the terrain parameters give. */
    static double offset(double wx, double wz, double offset) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return offset;
        }
        double across = acrossValley(wx, wz);
        double mapped = offset + regional(wx, wz, Channel.UPLIFT, 0) * smoothstep(0, 1, across);
        double swamp = share(GielinorBiome.MORYTANIA_SWAMP, wx, wz);
        if (swamp > 0) {
            swamp *= BOG_FLATNESS * smoothstep(0, SHORE_STRIP, inland(wx, wz));
            mapped = Mth.lerp(swamp, mapped, offsetOf(BOG));
        }
        for (Cone cone : CONES) {
            if (cone.distanceTo(wx, wz) < cone.radius()) {
                mapped = cone.shape(wx, wz, mapped);
            }
        }
        // However high the land, a mapped river reaches the sea.
        double banks = Mth.lerp(smoothstep(0, RIVER_BANK, across), offsetOf(RIVER_BED), mapped);
        return Mth.lerp(authority, offset, Math.min(mapped, banks));
    }

    /** What the desert's dunes add to the offset. Their crests run where the noise is zero. */
    static double dunes(double wx, double wz, double noise) {
        double desert = share(GielinorBiome.KHARIDIAN_DESERT, wx, wz);
        if (desert <= 0) {
            return 0;
        }
        double crest = Math.max(0, 1 - 2.5 * Math.abs(noise));
        return desert * openLand(wx, wz) * DUNE * crest * crest / BLOCKS_PER_OFFSET;
    }

    /** What the tables of rock in the desert and the savannah add to the offset: two steps with cliffs between them. */
    static double mesas(double wx, double wz, double noise) {
        double blocks = DESERT_CLIFF * share(GielinorBiome.KHARIDIAN_DESERT, wx, wz)
                + SAVANNAH_CLIFF * share(GielinorBiome.VARLAMORE_SAVANNAH, wx, wz);
        if (blocks <= 0) {
            return 0;
        }
        double steps = smoothstep(0.08, 0.12, noise) + 0.8 * smoothstep(0.32, 0.37, noise);
        return blocks * openLand(wx, wz) * steps / BLOCKS_PER_OFFSET;
    }

    /** 0 at the sea, by a river and off the map, 1 elsewhere. */
    private static double openLand(double wx, double wz) {
        return authority(wx, wz) * smoothstep(0, SHORE_STRIP, inland(wx, wz)) * smoothstep(0.5, 1, acrossValley(wx, wz));
    }

    /** The Y of the highest lava in the crater a position is in, or {@link #NO_LAVA}. */
    static int craterLava(double wx, double wz) {
        for (Cone cone : CONES) {
            if (cone.distanceTo(wx, wz) < cone.craterRadius()) {
                return cone.lavaLevel();
            }
        }
        return NO_LAVA;
    }

    /** How strongly a position belongs to a biome's region: 0 in the middle, falling by 1 for each radius outwards. */
    static double affinity(GielinorBiome biome, double wx, double wz) {
        double best = -12;
        for (Anchor anchor : ANCHORS) {
            if (anchor.biome() == biome) {
                best = Math.max(best, -anchor.distanceTo(wx, wz));
            }
        }
        return best;
    }

    /** Whether a position is in the crater or on the upper slopes of Karamja's volcano. */
    static boolean onVolcano(double wx, double wz) {
        double distance = KARAMJA_VOLCANO.distanceTo(wx, wz);
        return distance < KARAMJA_VOLCANO.craterRadius() || KARAMJA_VOLCANO.rise(distance) > BARE_SLOPES;
    }

    private enum Channel { EROSION, UPLIFT, DRYNESS }

    /** A property of the regions, blended across their borders. Only erosion looks at the noise. */
    private static double regional(double wx, double wz, Channel channel, double noise) {
        double nearest = nearestAnchor(wx, wz);
        double total = 0;
        double weights = 0;
        for (Anchor anchor : ANCHORS) {
            double weight = Math.exp(REGION_SHARPNESS * (nearest - anchor.distanceTo(wx, wz)));
            weights += weight;
            total += weight * switch (channel) {
                case EROSION -> anchor.erosion() + anchor.variety() * noise;
                case UPLIFT -> anchor.uplift();
                case DRYNESS -> anchor.dryness();
            };
        }
        return total / weights;
    }

    /** How much of a position is in a biome's region: 1 inside, 0 outside, and in between around the border. */
    private static double share(GielinorBiome biome, double wx, double wz) {
        if (affinity(biome, wx, wz) < -REACH) {
            return 0;
        }
        double nearest = nearestAnchor(wx, wz);
        double own = 0;
        double weights = 0;
        for (Anchor anchor : ANCHORS) {
            double weight = Math.exp(REGION_SHARPNESS * (nearest - anchor.distanceTo(wx, wz)));
            weights += weight;
            own += anchor.biome() == biome ? weight : 0;
        }
        return own / weights;
    }

    private static double nearestAnchor(double wx, double wz) {
        double nearest = Double.MAX_VALUE;
        for (Anchor anchor : ANCHORS) {
            nearest = Math.min(nearest, anchor.distanceTo(wx, wz));
        }
        return nearest;
    }

    private static double offsetOf(double y) {
        return y / BLOCKS_PER_OFFSET - 1;
    }

    private static double distance(double wx, double wz, double x, double z, double radiusX, double radiusZ) {
        return Math.sqrt(Mth.square((wx - x) / radiusX) + Mth.square((wz - z) / radiusZ));
    }

    static double smoothstep(double from, double to, double value) {
        double t = Mth.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
