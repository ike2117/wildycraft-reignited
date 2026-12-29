package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Client-side particle and ambient sound checks for the Fremennik peaks and Morytania mire. */
final class GielinorPeaksTests {
    private static final int FLAKES = 60;

    private GielinorPeaksTests() {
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
