package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;
import java.util.function.Supplier;
import java.util.stream.LongStream;
import net.minecraft.client.CameraType;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;

/** The mountains of the Fremennik: every world has them, with a way through on foot. And the wind that blows there. */
final class GielinorPeaksTests {
    private static final int REACH = 2800;
    private static final int STEP = 20;
    private static final int SIZE = 2 * REACH / STEP + 1;
    /** The owner's world, the smallest mountains and the shortest ways found among a hundred worlds, and others. */
    private static final long[] SEEDS = {-5231984226582135237L, 140, 107, 123, 5, 42, 0, 1, 2, 3, -1, 987654321};
    /** The least land in the mountains, in places of the grid: some 220 by 220 blocks. */
    private static final int LEAST = 120;
    private static final double HIGH = 170;
    /** A pass is all lower than this, and a player can walk on it wherever it does not rise faster than one block for each. */
    private static final double PASS = 112;
    private static final double SLOPE = 0.9 * STEP;
    /** From one end of a pass to the other, in blocks. */
    private static final double THROUGH = 150;

    private static final int FLAKES = 60;

    private record Range(long seed, int places, double top, double pass) {
    }

    private GielinorPeaksTests() {
    }

    static void everywhere(QaContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        QaWork.inOrder(q, LongStream.of(SEEDS).boxed().toList(), seed -> range(worlds.apply(seed).sampler(), seed), range -> {
            q.note(range.toString());
            QaContext.check(range.places() >= LEAST, "hardly any mountains: " + range);
            QaContext.check(range.top() > HIGH, "low mountains: " + range);
            QaContext.check(range.pass() >= THROUGH, "no way through the mountains: " + range);
        });
    }

    private static Range range(Climate.Sampler sampler, long seed) {
        double[] heights = new double[SIZE * SIZE];
        int places = 0;
        double top = 0;
        for (int i = 0; i < heights.length; i++) {
            int x = i / SIZE * STEP - REACH;
            int z = i % SIZE * STEP - REACH;
            if (GielinorMap.biome(x, z, sampler) == GielinorBiome.FREMENNIK_PEAKS) {
                heights[i] = GielinorMap.height(x, z, sampler);
                places++;
                top = Math.max(top, heights[i]);
            }
        }
        double pass = 0;
        boolean[] seen = new boolean[heights.length];
        for (int i = 0; i < heights.length; i++) {
            if (!seen[i] && isLow(heights[i])) {
                pass = Math.max(pass, through(heights, seen, i));
            }
        }
        return new Range(seed, places, top, pass);
    }

    private static boolean isLow(double height) {
        return height > 0 && height < PASS;
    }

    /** Follows the low ground from a place, and returns how far apart the two farthest ways out of the mountains are. */
    private static double through(double[] heights, boolean[] seen, int from) {
        List<Integer> queue = new ArrayList<>(List.of(from));
        List<Integer> exits = new ArrayList<>();
        seen[from] = true;
        for (int next = 0; next < queue.size(); next++) {
            int place = queue.get(next);
            boolean exit = false;
            for (int side = 0; side < 4; side++) {
                int beside = GielinorMainland.beside(place, side, SIZE);
                exit |= beside < 0 || heights[beside] == 0;
                if (beside >= 0 && !seen[beside] && isLow(heights[beside]) && Math.abs(heights[beside] - heights[place]) <= SLOPE) {
                    seen[beside] = true;
                    queue.add(beside);
                }
            }
            if (exit) {
                exits.add(place);
            }
        }
        double farthest = 0;
        for (int one : exits) {
            for (int other : exits) {
                farthest = Math.max(farthest, Math.hypot(one / SIZE - other / SIZE, one % SIZE - other % SIZE) * STEP);
            }
        }
        return farthest;
    }

    /** 1.21.1 has a way of its own to tell the game how to draw a particle. Without it, none of a kind shows, and nothing fails. */
    static void mire(QaContext q) {
        // The mist comes first, as it lasts longer than both take. So none of it goes while the bubbles are counted.
        flies(q, "mist", GielinorWorld.MIRE_MIST, 60);
        flies(q, "bubble", GielinorWorld.SWAMP_BUBBLE, 25);
    }

    /** In front of a dark wall, and after as many ticks as it takes to fade in, so that it shows. */
    private static void flies(QaContext q, String name, Supplier<SimpleParticleType> kind, int ticks) {
        q.view(CameraType.FIRST_PERSON, true);
        q.cmd("tp @s 0 " + (QaSuite.FLOOR + 1) + " 0 0 0");
        q.cmd("fill -6 " + QaSuite.FLOOR + " 8 6 " + (QaSuite.FLOOR + 6) + " 8 minecraft:black_concrete");
        try {
            q.ticks(20);
            int before = q.client(() -> Integer.parseInt(q.mc.particleEngine.countParticles()));
            q.client(() -> {
                for (int i = 0; i < FLAKES; i++) {
                    q.mc.level.addParticle(kind.get(), i % 10 * 0.6 - 4, QaSuite.FLOOR + 1.2 + i / 10 * 0.4, 5, 0, 0, 0);
                }
            });
            q.ticks(ticks);
            QaContext.check(q.client(() -> Integer.parseInt(q.mc.particleEngine.countParticles())) >= before + FLAKES / 2, "no " + name + " in the air");
            q.screenshot("look-" + name + ".png");
        } finally {
            q.cmd("fill -6 " + QaSuite.FLOOR + " 8 6 " + (QaSuite.FLOOR + 6) + " 8 minecraft:air");
            q.view(CameraType.FIRST_PERSON, false);
        }
    }

    /** The biomes' files name sounds and a particle of this mod. If one were missing, the game would only be silent. */
    static void wind(QaContext q) {
        for (String name : List.of("ambient.arctic.loop", "ambient.arctic.additions")) {
            QaContext.check(BuiltInRegistries.SOUND_EVENT.containsKey(WildycraftMod.id(name)), "no sound " + name);
            WeighedSoundEvents sounds = q.client(() -> q.mc.getSoundManager().getSoundEvent(WildycraftMod.id(name)));
            QaContext.check(sounds != null && sounds.getWeight() > 0, "no file for the sound " + name);
            QaContext.equal(sounds.getSubtitle() != null, name.endsWith("additions"), "a subtitle for " + name);
        }
        for (String file : List.of("wind", "groan1", "groan2", "groan3", "groan4")) {
            String path = "sounds/ambient/arctic/" + file + ".ogg";
            QaContext.check(q.client(() -> q.mc.getResourceManager().getResource(WildycraftMod.id(path)).isPresent()), "no " + path);
        }
        flies(q, "arctic_wind", GielinorWorld.ARCTIC_WIND, 10);
    }
}
