package io.github.ike2117.wildycraft.qa;

//? if >=26.1
import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.GielinorAir;
//? if >=26.1
import io.github.ike2117.wildycraft.client.world.GielinorAirBlend;
import io.github.ike2117.wildycraft.client.world.ShoreSounds;
//? if <26.1
/*import io.github.ike2117.wildycraft.client.world.GielinorHaze;*/
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.client.OptionInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundSource;
//? if >=26.1
import net.minecraft.world.attribute.EnvironmentAttributes;
//? if >=26.1
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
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
    /** How many places of the grid to each side count as around a river. */
    private static final int AROUND = 3;
    /** A sound that has ended is started again within so many ticks. */
    private static final int RESTARTED = 40;
    /** The lands whose rivers are visited, and where their fog ends. As in biomes.py. */
    private static final Map<GielinorBiome, Integer> FOGS = Map.of(GielinorBiome.FREMENNIK_ICELANDS, 112, GielinorBiome.WILDERNESS, 102);

    private GielinorAirTests() {
    }

    /** Every land against every kind of water, on a map of its own: a strip of water through the land, and then a coast. */
    static void everyShore(QaContext q) throws ReflectiveOperationException {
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
        newWorld(biomes);
        //? if >=26.1
        twoWaters(biomes);
        q.note((GielinorBiome.ALL.size() - WATERS.size()) + " lands keep their air on " + WATERS.size() + " kinds of water");
    }

    /** The air of a place is that of the world it is asked in now, and of what can be seen now, even in the same tick. */
    private static void newWorld(Map<GielinorBiome, Holder<Biome>> biomes) {
        BiomeManager.NoiseBiomeSource one = (x, y, z) -> biomes.get(x < 0 ? GielinorBiome.MORYTANIA_SWAMP : GielinorBiome.GIELINOR_RIVER);
        BiomeManager.NoiseBiomeSource other = (x, y, z) -> biomes.get(x < 0 ? GielinorBiome.WILDERNESS : GielinorBiome.GIELINOR_RIVER);
        GielinorAir air = new GielinorAir();
        air.look(one, 0, RANGE, CLOSE, 0);
        QaContext.equal(air.share(GielinorBiome.MORYTANIA_SWAMP.ordinal()), 1.0, "the swamp's part of the air beside it");
        double strength = air.strength();
        air.look(other, 0, RANGE, CLOSE, 0);
        QaContext.equal(air.share(GielinorBiome.WILDERNESS.ordinal()), 1.0, "the Wilderness's part of the air in another world");
        air.look(other, 0, CLOSE + 8, CLOSE, 0);
        QaContext.check(air.strength() < strength, "a shorter view changes nothing in the same tick: " + air.strength());
    }

    //? if >=26.1 {
    /** Where a river meets the beach well inside a land, both give all of their part to it. The game must not divide by nothing then. */
    private static void twoWaters(Map<GielinorBiome, Holder<Biome>> biomes) throws ReflectiveOperationException {
        BiomeManager.NoiseBiomeSource level = (x, y, z) -> biomes.get(Math.abs(x) > 4 ? GielinorBiome.MORYTANIA_SWAMP
                : x < 0 ? GielinorBiome.GIELINOR_RIVER : GielinorBiome.GIELINOR_BEACH);
        GielinorAir air = new GielinorAir();
        QaContext.check(air.look(level, 0, RANGE, 0, 0) && air.strength() == 1, "the water has " + air.strength() + " of the swamp's air");
        // The game's own blend, with the water before the land as in the north-west of such a place.
        SpatialAttributeInterpolator blended = new SpatialAttributeInterpolator();
        for (GielinorBiome water : List.of(GielinorBiome.GIELINOR_RIVER, GielinorBiome.GIELINOR_BEACH)) {
            blended.accumulate(-air.change(water.ordinal()) * 4096, biomes.get(water).value().getAttributes());
        }
        GielinorAirBlend.move(air, blended);
        float end = blended.applyAttributeLayer(EnvironmentAttributes.FOG_END_DISTANCE, 1024F);
        float swamp = biomes.get(GielinorBiome.MORYTANIA_SWAMP).value().getAttributes().applyModifier(EnvironmentAttributes.FOG_END_DISTANCE, 1024F);
        QaContext.check(Math.abs(end - swamp) < 0.1, "the fog between river and beach ends at " + end + " and not at " + swamp);
        // The fog that shows from afar would be drawn there at full cost, and change nothing.
        float same = (float) QaReflect.get(DistantFog.INSTANCE, "SAME");
        QaContext.check(end <= same * swamp, "the fog between river and beach ends at " + end + ", which counts as clearer than " + swamp);
    }
    //?}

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
        try (GielinorVisit visit = new GielinorVisit(q, q.spec.pictures() ? 8 : 4)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            GielinorBiome[][] grid = q.server(() -> grid(GielinorMap.level(q).getChunkSource().randomState().sampler()));
            FOGS.forEach((land, end) -> {
                GielinorMap.Spot spot = river(grid, land);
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
        // The tests run in silence, in which older versions play nothing at all.
        OptionInstance<Double> master = q.mc.options.getSoundSourceOptionInstance(SoundSource.MASTER);
        double loudness = master.get();
        try {
            master.set(1.0);
            return heard(q, air, sounds);
        } finally {
            master.set(loudness);
        }
    }

    private static float heard(QaContext q, GielinorAir air, ShoreSounds sounds) {
        air.lookAround(q.mc.level, q.mc.level.getGameTime(), GielinorAir.range(q.mc), q.mc.player.getX(), q.mc.player.getZ());
        sounds.tick(q.mc, air, true, q.mc.level.getRandom());
        float volume = sounds.volume();
        QaContext.check(sounds.isPlaying(q.mc), "the game does not play the sound of the land on its river");
        // What the game does when it loads its resources again.
        q.mc.getSoundManager().stop();
        for (int i = 0; i <= RESTARTED; i++) {
            sounds.tick(q.mc, air, true, q.mc.level.getRandom());
        }
        QaContext.check(sounds.isPlaying(q.mc), "the sound of the land does not come back after the game has stopped all sounds");
        sounds.tick(q.mc, air, false, q.mc.level.getRandom());
        QaContext.equal(sounds.volume(), 0F, "the volume away from the water");
        return volume;
    }

    /** What is at every place of a grid around the origin, with as many more places beside it as {@link #river} looks at. */
    private static GielinorBiome[][] grid(Climate.Sampler sampler) {
        int side = 2 * REACH / GRID + 1 + 2 * AROUND;
        GielinorBiome[][] grid = new GielinorBiome[side][side];
        for (int i = 0; i < side * side; i++) {
            grid[i / side][i % side] = GielinorMap.biome(place(i / side), place(i % side), sampler);
        }
        return grid;
    }

    private static int place(int index) {
        return (index - AROUND) * GRID - REACH;
    }

    /** The place in a river with the most of a land around it. */
    private static GielinorMap.Spot river(GielinorBiome[][] grid, GielinorBiome land) {
        GielinorMap.Spot best = null;
        int most = 0;
        for (int column = AROUND; column < grid.length - AROUND; column++) {
            for (int row = AROUND; row < grid.length - AROUND; row++) {
                if (grid[column][row] != GielinorBiome.GIELINOR_RIVER) {
                    continue;
                }
                int around = 0;
                for (int i = 0; i < 49; i++) {
                    around += grid[column + i % 7 - AROUND][row + i / 7 - AROUND] == land ? 1 : 0;
                }
                if (around > most) {
                    most = around;
                    best = new GielinorMap.Spot(place(column), place(row));
                }
            }
        }
        QaContext.check(best != null, "no river in " + land.path());
        return best;
    }
}
