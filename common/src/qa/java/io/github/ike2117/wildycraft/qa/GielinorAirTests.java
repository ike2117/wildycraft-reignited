package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.client.world.GielinorAir;
import io.github.ike2117.wildycraft.client.world.ShoreSounds;
//? if <26.1
/*import io.github.ike2117.wildycraft.client.world.GielinorHaze;*/
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.core.Holder;
//? if >=26.1
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Climate;

/** The fog, the sky and the sounds of each land go on over the rivers in it and the sea beside it, and end only far out. */
final class GielinorAirTests {
    private static final int RANGE = 128;
    private static final int FAR_OUT = 160;
    /** A land's air is all there up to here, and what the water takes from one block to the next is never more than this. */
    private static final int CLOSE = 40;
    private static final double SMOOTH = 0.08;
    private static final List<GielinorBiome> WATERS = List.of(GielinorBiome.GIELINOR_BEACH, GielinorBiome.GIELINOR_RIVER, GielinorBiome.GIELINOR_OCEAN);
    private static final int REACH = 2800;
    private static final int GRID = 32;
    /** The lands whose rivers are visited, and where their fog ends. As in biomes.py. */
    private static final Map<GielinorBiome, Integer> FOGS = Map.of(GielinorBiome.FREMENNIK_ICELANDS, 112, GielinorBiome.WILDERNESS, 102);

    private GielinorAirTests() {
    }

    /** Every land against every kind of water, on a map of its own: a strip of water through the land, and then a coast. */
    static void everyShore(QaContext q) {
        Map<GielinorBiome, Holder<Biome>> biomes = q.server(() -> biomes(q));
        for (GielinorBiome land : GielinorBiome.ALL) {
            for (GielinorBiome water : WATERS) {
                if (!WATERS.contains(land)) {
                    strip(biomes, land, water);
                    coast(biomes, land, water);
                }
            }
        }
        // A river between two lands takes from both, and from the nearer one more.
        BiomeManager.NoiseBiomeSource border = (x, y, z) -> biomes.get(x < 0 ? GielinorBiome.MORYTANIA_SWAMP
                : x < 8 ? GielinorBiome.GIELINOR_RIVER : GielinorBiome.MISTHALIN_PLAINS);
        GielinorAir air = new GielinorAir();
        double before = 1;
        for (int x = 0; x <= 32; x += 4) {
            air.look(border, x, RANGE, x, 0);
            double share = air.share(GielinorBiome.MORYTANIA_SWAMP.ordinal());
            QaContext.check(share <= before, "Morytania's part grows away from it, at " + x);
            before = share;
        }
        QaContext.check(before > 0 && before < 0.35, "Morytania has " + before + " of the air on the far side of its river");
        q.note((GielinorBiome.ALL.size() - WATERS.size()) + " lands keep their air on " + WATERS.size() + " kinds of water");
    }

    private static Map<GielinorBiome, Holder<Biome>> biomes(QaContext q) {
        Map<GielinorBiome, Holder<Biome>> found = new EnumMap<>(GielinorBiome.class);
        for (Holder<Biome> biome : GielinorMap.level(q).getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
            for (GielinorBiome any : GielinorBiome.ALL) {
                if (biome.is(any.key())) {
                    found.put(any, biome);
                }
            }
        }
        QaContext.equal(found.size(), GielinorBiome.ALL.size(), "biomes");
        return found;
    }

    private static void strip(Map<GielinorBiome, Holder<Biome>> biomes, GielinorBiome land, GielinorBiome water) {
        GielinorAir air = new GielinorAir();
        for (int x = -20; x <= 60; x++) {
            air.look((quartX, y, z) -> biomes.get(quartX >= 0 && quartX < 10 ? water : land), x + 20, RANGE, x, 0);
            double left = 0;
            for (GielinorBiome any : WATERS) {
                left += air.change(any.ordinal());
            }
            QaContext.check(Math.abs(left + air.change(land.ordinal())) < 1e-9, "the blend no longer adds up at " + x);
            QaContext.check(x < 14 || x > 26 || air.change(land.ordinal()) > 0.99, land.path() + " has only "
                    + air.change(land.ordinal()) + " of the air in the middle of " + water.path());
        }
    }

    private static void coast(Map<GielinorBiome, Holder<Biome>> biomes, GielinorBiome land, GielinorBiome water) {
        GielinorAir air = new GielinorAir();
        double before = 1;
        for (int x = 0; x <= FAR_OUT; x++) {
            boolean any = air.look((quartX, y, z) -> biomes.get(quartX >= 0 ? water : land), x, RANGE, x, 0);
            double strength = air.strength();
            String where = land.path() + " has " + strength + " of the air of " + water.path() + " at " + x + ", after " + before;
            QaContext.check(strength <= before && before - strength < SMOOTH, where);
            QaContext.check(x > CLOSE || strength > 0.99 && any, where);
            before = strength;
        }
        QaContext.equal(before, 0.0, land.path() + "'s air far out in " + water.path());
    }

    /** Real rivers in the Fremennik lands and in the Wilderness: what the camera gets, and the sound. */
    static void rivers(QaContext q) {
        try (GielinorVisit visit = new GielinorVisit(q, 8)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            FOGS.forEach((land, end) -> {
                GielinorMap.Spot spot = q.server(() -> river(GielinorMap.level(q).getChunkSource().randomState().sampler(), land));
                visit.go(spot.x() + 0.5, 72, spot.z() + 0.5, 0, 0);
                q.ticks(5);
                double fog = q.client(() -> fogEnd(q));
                q.note("on the river at " + spot + " in " + land.path() + ", the fog ends at " + fog);
                QaContext.check(Math.abs(fog - end) < 6, "the fog ends at " + fog + " and not " + end + " on the river at " + spot);
                float volume = q.client(() -> volume(q));
                QaContext.check(volume > 0.9, land.path() + "'s sound has a volume of " + volume + " on the river at " + spot);
                q.screenshot("look-river_" + land.path() + ".png");
            });
        }
    }

    private static double fogEnd(QaContext q) {
        //? if >=26.1 {
        return q.mc.gameRenderer.getMainCamera().attributeProbe().getValue(EnvironmentAttributes.FOG_END_DISTANCE, 1);
        //?} else {
        /*GielinorHaze.INSTANCE.fog(q.mc.level, q.mc.gameRenderer.getMainCamera().getPosition());
        return GielinorHaze.INSTANCE.distances().end(1000, false);
        *///?}
    }

    /** Asks for the sound as the game does in a tick, and has it end again. */
    private static float volume(QaContext q) {
        GielinorAir air = new GielinorAir();
        ShoreSounds sounds = new ShoreSounds();
        air.lookAround(q.mc.level, q.mc.level.getGameTime(), GielinorAir.range(q.mc), q.mc.player.getX(), q.mc.player.getZ());
        sounds.tick(q.mc, air, true, q.mc.level.getRandom());
        float volume = sounds.volume();
        sounds.tick(q.mc, air, false, q.mc.level.getRandom());
        QaContext.equal(sounds.volume(), 0F, "the volume away from the water");
        return volume;
    }

    /** The place in a river with the most of a land around it. */
    private static GielinorMap.Spot river(Climate.Sampler sampler, GielinorBiome land) {
        GielinorMap.Spot best = null;
        int most = 0;
        for (int x = -REACH; x <= REACH; x += GRID) {
            for (int z = -REACH; z <= REACH; z += GRID) {
                if (GielinorMap.biome(x, z, sampler) != GielinorBiome.GIELINOR_RIVER) {
                    continue;
                }
                int around = 0;
                for (int i = 0; i < 49; i++) {
                    around += GielinorMap.biome(x + (i % 7 - 3) * GRID, z + (i / 7 - 3) * GRID, sampler) == land ? 1 : 0;
                }
                if (around > most) {
                    most = around;
                    best = new GielinorMap.Spot(x, z);
                }
            }
        }
        QaContext.check(best != null, "no river in " + land.path());
        return best;
    }
}
