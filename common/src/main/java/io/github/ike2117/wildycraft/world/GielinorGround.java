package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorVolcanoes.Cone;
import io.github.ike2117.wildycraft.world.LandPlace.Measure;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * What the ground of each region is like: how high it is, and which steps, dunes, mounds and pools it has. All of it fades out towards the region's
 * borders, the coasts and the rivers, so that no two lands meet at a step. Pure functions of a {@link LandPlace}, called from many threads.
 */
final class GielinorGround {
    private static final GielinorRegion[] REGIONS = GielinorRegion.values();
    /** The highest erosion before land breaks up. */
    private static final double UNBROKEN = 0.36;
    /** By how much the weirdness beside Tirannwn's rivers grows, and at which weirdness it has half of that. */
    private static final double NARROWS = 0.024;
    private static final double NARROWS_NEAR = 0.015;
    /** Weirdness on the dry ground of Fossil Island and of a volcano's crater, where no river runs. */
    private static final double DRY_ISLAND = 0.22;
    private static final double DRY_CRATER = 0.3;
    /** The weirdness between which the land goes over from a river's bank to what it is like away from rivers. */
    private static final double BANK = 0.07;
    private static final double AWAY = 0.2;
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
    private static final double MOUND = 5;
    /** The values of their noise between which mounds rise from nothing to that height. */
    private static final double MOUND_FOOT = 0.035;
    private static final double MOUND_TOP = 0.115;
    /** Mounds begin this far from the sea. */
    private static final double MOUND_SHORE = 40;
    /** Troll Country goes up in steps of this height, from the first of these heights on and fully from the second. */
    private static final double TERRACE = 15;
    private static final double TERRACE_FOOT = 72;
    private static final double TERRACE_FULL = 82;
    /** How much of the steps' shape the land takes on. The rest is its own slope. */
    private static final double TERRACE_SHARE = 0.9;
    /** Troll Country above this height is stretched by this much of what is above it, and by less on the first of its slopes. */
    private static final double ALPINE_FOOT = 95;
    private static final double ALPINE_STRETCH = 0.7;
    private static final double ALPINE_EASE = 20;
    /** Above this height peaks grow less and less, by no more than so many blocks. The world's top would cut higher ones off. */
    private static final double SUMMIT = 270;
    private static final double SUMMIT_ROOM = 45;
    /**
     * The Fremennik lands are low at the coast. Farther than the first of these from it their erosion falls, and what is above the
     * last is stretched, both fully from the second on. Any less erosion than this would lift their rivers out of their beds.
     */
    private static final double FJELL_FROM = 90;
    private static final double FJELL_TO = 220;
    private static final double FJELL_EROSION = -0.36;
    private static final double FJELL_STRETCH = 0.6;
    private static final double FJELL_FOOT = 78;
    /** The same in the Fremennik's mountains, which go up without steps from the passes between them. Their rivers do run dry. */
    private static final double HORN_EROSION = -0.8;
    private static final double HORN_VARIETY = 0.18;
    private static final double HORN_STRETCH = 1.9;
    /** The larger this is, the more a slope steepens towards the top. */
    private static final double HORN_EASE = 60;
    /** Sharp edges of rock between two hollows, on what is higher than the first of these heights and fully from the second on. */
    private static final double ARETE = 44;
    private static final double ARETE_FROM = 105;
    private static final double ARETE_TO = 185;
    private static final double ARETE_WIDE = 1 / 105.0;
    /** About as much of an edge's height as it has on average, so that a mountain is as high with them as without. */
    private static final double ARETE_MEAN = 0.45;
    private static final SimplexNoise ARETES = new SimplexNoise(RandomSource.create(20_040_308));
    private static final double HORN_FOOT = 88;
    /** They reach their height where the noise's erosion is so far below that at their foot. */
    private static final double HORN_EDGE = 0.16;
    /** Erosion on volcanoes. Elsewhere on its scale, the 3D noise fills craters and raises spires in many worlds. */
    private static final double CONE_EROSION = 0;
    /** What the Wilderness is like on its volcanic ground. */
    private static final double VOLCANIC_EROSION = -0.45;
    private static final double VOLCANIC_VARIETY = 0.3;
    private static final double VOLCANIC_UPLIFT = 0.06;
    /** And Morytania in its swamp. */
    private static final double SWAMP_EROSION = 0.8;
    private static final double SWAMP_VARIETY = 0.1;
    /** In radii of a volcano's crater: there is no river closer to its middle than the first, nor any trace of it. */
    private static final double CRATER_WALL = 1.5;
    private static final double CRATER_FOOT = 2.5;
    /** The tar swamp's height, how much of its own hills and hollows it loses, and how deep its pools and runs are. */
    private static final double TAR = 62.9;
    private static final double TAR_FLATNESS = 0.93;
    private static final double TAR_DEPTH = 3.6;
    /** The land falls to the swamp over so many blocks around it, and its pools begin so many blocks inside it. */
    private static final double TAR_BANKS = 60;
    private static final double TAR_EDGE = 24;
    /** Runs follow the lines on which their noise is 0, up to the first of these, and pools fill its peaks from the last. */
    private static final double TAR_RUN = 0.035;
    private static final double TAR_RUN_BANK = 0.075;
    private static final double TAR_POOL_BANK = 0.5;
    private static final double TAR_POOL = 0.58;
    /** Mounds begin where so much of a position is Fossil Island's. */
    private static final double MOUNDS_FROM = 0.5;

    private final GielinorLands lands;

    GielinorGround(GielinorLands lands) {
        this.lands = lands;
    }

    // ---- Erosion ----

    double erosion(LandPlace place) {
        double noise = place.get(Measure.EROSION);
        // Well inside the bog, which is levelled anyway, and on Fossil Island, which only has sea around it, the ground may be
        // flatter than the broken land is.
        double bog = smoothstep(0.6, 0.9, Math.max(swamp(place), place.share(GielinorRegion.FOSSIL_ISLAND)));
        double mapped = unshattered(Math.min(regional(place, noise), Mth.lerp(bog, UNBROKEN, 1)));
        double fjell = place.get(Measure.FJELL);
        if (fjell > 0) {
            double alpine = Mth.lerp(horns(place), FJELL_EROSION, HORN_EROSION + HORN_VARIETY * noise);
            mapped = Mth.lerp(fjell, mapped, Math.min(mapped, alpine));
        }
        Cone cone = lands.cone(place);
        if (cone != null) {
            mapped = Mth.lerp(1 - smoothstep(cone.craterRadius(), cone.radius(), place.distanceTo(cone.x(), cone.z())), mapped, CONE_EROSION);
        }
        return mapped;
    }

    /** The regions' own, blended across their borders. */
    private double regional(LandPlace place, double noise) {
        double[] shares = place.shares();
        double sum = 0;
        for (GielinorRegion region : REGIONS) {
            sum += shares[region.ordinal()] * region.erosion(noise);
        }
        double wild = place.share(GielinorRegion.WILDERNESS);
        if (wild > 0) {
            sum += wild * lands.volcanicShare(place) * (VOLCANIC_EROSION + VOLCANIC_VARIETY * noise - GielinorRegion.WILDERNESS.erosion(noise));
        }
        return sum + swamp(place) * (SWAMP_EROSION + SWAMP_VARIETY * noise - GielinorRegion.MORYTANIA.erosion(noise));
    }

    private double uplift(LandPlace place) {
        double[] shares = place.shares();
        double sum = 0;
        for (GielinorRegion region : REGIONS) {
            sum += shares[region.ordinal()] * region.uplift();
        }
        double wild = place.share(GielinorRegion.WILDERNESS);
        return wild <= 0 ? sum : sum + wild * lands.volcanicShare(place) * (VOLCANIC_UPLIFT - GielinorRegion.WILDERNESS.uplift());
    }

    private double swamp(LandPlace place) {
        double own = place.share(GielinorRegion.MORYTANIA);
        return own <= 0 ? 0 : own * lands.swampShare(place);
    }

    /**
     * Vanilla breaks up the land where erosion is between about 0.4 and 0.6, into overhangs and floating rocks. This
     * keeps it below or above, but for a narrow step between the two. The step is a wall of rock, so only the bog has it.
     */
    private static double unshattered(double erosion) {
        // The step is centred on 0.48, halfway from 0.36 to 0.6, so both branches meet there.
        double step = Mth.lerp(smoothstep(0.465, 0.495, erosion), UNBROKEN, 0.6);
        return erosion < 0.48 ? Math.min(erosion, step) : Math.max(erosion, step);
    }

    // ---- Rivers ----

    /** The size of the weirdness: rivers run where it is zero, and the ground rises with the distance from it. */
    double height(LandPlace place, double noise) {
        double wide = narrowed(place, Math.abs(noise));
        double dryness = dryness(place);
        return dryness <= 0 ? wide : Math.sqrt(wide * wide + dryness * dryness);
    }

    /** What keeps rivers off a place. */
    double dryness(LandPlace place) {
        double island = DRY_ISLAND * place.share(GielinorRegion.FOSSIL_ISLAND);
        Cone cone = lands.cone(place);
        if (cone == null) {
            return island;
        }
        // A river that comes upon a volcano ends at its slopes, or it would break through the crater's wall.
        double off = smoothstep(CRATER_WALL, CRATER_FOOT, place.distanceTo(cone.x(), cone.z()) / cone.craterRadius());
        return Math.max(island, DRY_CRATER * (1 - off));
    }

    /**
     * The same where Tirannwn's forest closes in on its rivers: the banks come closer from both sides, and the middle of the river
     * stays where and what it is. So it never runs dry, as it would with more dryness.
     */
    private double narrowed(LandPlace place, double height) {
        double share = place.share(GielinorRegion.TIRANNWN);
        return share <= 0 ? height : height + share * NARROWS * height / (height + NARROWS_NEAR);
    }

    /** 0 on a river's banks, 1 away from it. */
    private double besideRiver(LandPlace place) {
        return smoothstep(BANK, AWAY, place.get(Measure.HEIGHT));
    }

    // ---- Heights ----

    /** The terrain's height offset, in units of 128 blocks, from the one the terrain parameters give. */
    double offset(LandPlace place, double offset) {
        double beside = besideRiver(place);
        double mapped = offset + uplift(place) * beside;
        double swamp = swamp(place);
        if (swamp > 0) {
            swamp *= BOG_FLATNESS * beside * smoothstep(0, SHORE_STRIP, place.inland());
            mapped = Mth.lerp(swamp, mapped, GielinorClimate.offsetOf(BOG));
        }
        mapped = levelTar(place, mapped);
        mapped += fells(place, mapped);
        Cone cone = lands.cone(place);
        double distance = cone == null ? 0 : place.distanceTo(cone.x(), cone.z());
        if (cone != null && distance < cone.radius()) {
            mapped = cone.shape(distance, mapped);
        }
        LavaRivers.River lava = lands.lavaRiver(place);
        return lava == null ? mapped : LavaRivers.shape(lava, place.blockX(), place.blockZ(), mapped);
    }

    /**
     * What makes the Fremennik's high ground inland higher still, and high mountains of the ridges in their {@link GielinorLands#peaks peaks}. Their
     * valleys, fjords and borders stay as they are, and the passes between the mountains as low as the valleys.
     */
    private double fells(LandPlace place, double offset) {
        double height = GielinorClimate.heightOf(offset);
        double fjell = height <= FJELL_FOOT ? 0 : place.get(Measure.FJELL) * place.get(Measure.OPEN_LAND);
        if (fjell <= 0) {
            return 0;
        }
        double horns = horns(place);
        double raised = height + fjell * Mth.lerp(horns, FJELL_STRETCH * eased(height - FJELL_FOOT, ALPINE_EASE),
                HORN_STRETCH * eased(Math.max(0, height - HORN_FOOT), HORN_EASE));
        raised += fjell * horns * aretes(place, raised);
        return GielinorClimate.offsets((raised <= SUMMIT ? raised : summit(raised)) - height);
    }

    private static double aretes(LandPlace place, double height) {
        double high = smoothstep(ARETE_FROM, ARETE_TO, height);
        if (high <= 0) {
            return 0;
        }
        double edge = 1 - Math.abs(ARETES.getValue(place.blockX() * ARETE_WIDE, place.blockZ() * ARETE_WIDE));
        return ARETE * high * (edge * edge - ARETE_MEAN);
    }

    /** 0 to 1 for how far a position is inside the Fremennik's mountains, wherever that is on land. */
    private double horns(LandPlace place) {
        return smoothstep(0, HORN_EDGE, lands.peaks(place));
    }

    private static double summit(double height) {
        return SUMMIT + SUMMIT_ROOM * (1 - Math.exp((SUMMIT - height) / SUMMIT_ROOM));
    }

    /** Close to nothing at first, and then about as much as a height. */
    private static double eased(double height, double ease) {
        return height * height / (height + ease);
    }

    /** 0 to 1 for how far a position is inside the Fremennik lands, away from their fjords and other lands. */
    double measureFjell(LandPlace place) {
        double inland = smoothstep(FJELL_FROM, FJELL_TO, place.inland());
        return inland <= 0 ? 0 : inland * place.within(GielinorRegion.FREMENNIK);
    }

    private double dryLand(LandPlace place) {
        return place.get(Measure.OPEN_LAND) * besideRiver(place);
    }

    /** What the desert's dunes add to the offset. Their crests run where the noise is zero. */
    double dunes(LandPlace place, double noise) {
        double desert = place.share(GielinorRegion.DESERT);
        if (desert <= 0) {
            return 0;
        }
        double crest = Math.max(0, 1 - 2.5 * Math.abs(noise));
        return GielinorClimate.offsets(desert * dryLand(place) * DUNE * crest * crest);
    }

    /** What the tables of rock in the desert and the savannah add to the offset: two steps with cliffs between them. */
    double mesas(LandPlace place, double noise) {
        double blocks = DESERT_CLIFF * place.share(GielinorRegion.DESERT)
                + SAVANNAH_CLIFF * place.share(GielinorRegion.VARLAMORE);
        if (blocks <= 0) {
            return 0;
        }
        double steps = smoothstep(0.08, 0.12, noise) + 0.8 * smoothstep(0.32, 0.37, noise);
        return GielinorClimate.offsets(blocks * dryLand(place) * steps);
    }

    /** What Fossil Island's mounds add to the offset. Each is a peak of the noise, so they differ in height and in shape. */
    double mounds(LandPlace place, double noise) {
        if (noise <= MOUND_FOOT) {
            return 0;
        }
        if (place.get(Measure.TAR) > -TAR_BANKS) {
            return 0;
        }
        double island = smoothstep(MOUNDS_FROM, 0.9, place.share(GielinorRegion.FOSSIL_ISLAND));
        double open = smoothstep(0, MOUND_SHORE, place.inland());
        return GielinorClimate.offsets(island * open * MOUND * smoothstep(MOUND_FOOT, MOUND_TOP, noise));
    }

    /**
     * What makes Troll Country's slopes go up like stairs, as Trollheim does: a wall of rock, a broad ledge, and the next wall.
     * Then all of that is stretched upwards, which makes the walls of the high mountains higher and leaves the ledges as broad as
     * they are. No other land changes at all: both fade out before Troll Country ends.
     *
     * @param offset the land's own offset
     */
    double terraces(LandPlace place, double offset) {
        double height = GielinorClimate.heightOf(offset);
        if (height <= TERRACE_FOOT) {
            return 0;
        }
        double troll = place.within(GielinorRegion.TROLL_COUNTRY);
        if (troll <= 0) {
            return 0;
        }
        double step = Math.floor(height / TERRACE);
        double part = height / TERRACE - step;
        double moved = (smoothstep(0.32, 0.68, part) - part) * TERRACE * TERRACE_SHARE;
        double strength = troll * place.get(Measure.OPEN_LAND);
        double stepped = strength * smoothstep(TERRACE_FOOT, TERRACE_FULL, height) * moved;
        double excess = Math.max(0, height + stepped - ALPINE_FOOT);
        double raised = height + stepped + strength * ALPINE_STRETCH * eased(excess, ALPINE_EASE);
        return GielinorClimate.offsets((raised <= SUMMIT ? raised : summit(raised)) - height);
    }

    /** 0 at the sea and in a crater, 1 elsewhere. */
    double measureOpenLand(LandPlace place) {
        double open = smoothstep(0, SHORE_STRIP, place.inland());
        Cone cone = open <= 0 ? null : lands.cone(place);
        return cone == null ? open : open * smoothstep(cone.craterRadius(), cone.radius(), place.distanceTo(cone.x(), cone.z()));
    }

    /** Lowers or raises the ground of the tar swamp to just above the water. */
    private double levelTar(LandPlace place, double offset) {
        double inside = place.get(Measure.TAR);
        if (inside == Double.NEGATIVE_INFINITY) {
            return offset;
        }
        double level = TAR_FLATNESS * smoothstep(-TAR_BANKS, 0, inside) * smoothstep(0, MOUND_SHORE, place.inland());
        return Mth.lerp(level, offset, GielinorClimate.offsetOf(TAR));
    }

    /**
     * What the pools and winding runs in the tar swamp take off the offset. Their beds are below the level of the sea, and so
     * is the water in them, which has nowhere to flow.
     */
    double tar(LandPlace place, double noise) {
        double run = 1 - smoothstep(TAR_RUN, TAR_RUN_BANK, Math.abs(noise));
        double pool = smoothstep(TAR_POOL_BANK, TAR_POOL, Math.abs(noise));
        double deep = Math.max(run, pool);
        if (deep <= 0) {
            return 0;
        }
        double inside = place.get(Measure.TAR);
        if (inside <= 0) {
            return 0;
        }
        double open = smoothstep(0, TAR_EDGE, inside) * smoothstep(MOUND_SHORE / 2, MOUND_SHORE, place.inland());
        return GielinorClimate.offsets(-TAR_DEPTH * deep * open);
    }

    private static double smoothstep(double from, double to, double value) {
        return GielinorClimate.smoothstep(from, to, value);
    }
}
