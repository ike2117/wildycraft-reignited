package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorBiome;
//? if >=26.1
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
//? if >=26.1 {
import net.minecraft.world.attribute.AmbientAdditionsSettings;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.EnvironmentAttributes;
//?} else {
/*import net.minecraft.world.level.biome.AmbientAdditionsSettings;
*///?}
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

/**
 * The sounds of the lands on the water beside them. The game fades a biome's sound out as soon as the player is in another biome. This
 * fades the same sound in at the same time, and lowers it the farther the player goes out: see {@link GielinorAir}.
 */
public final class ShoreSounds {
    /** The game takes as many ticks to fade the sound of a biome. */
    private static final float FADE = 40;
    /** After a sound could not be played, it is not tried again for so many ticks. */
    private static final int PATIENCE = 40;
    private static final int NONE = -1;

    @Nullable
    private Loop loop;
    private float aim;
    private int wait;

    /** Called once for every tick, after the air was asked about the player's place. */
    public void tick(Minecraft mc, GielinorAir air, boolean onWater, RandomSource random) {
        int land = onWater ? loudest(air) : NONE;
        float volume = land == NONE ? 0 : volume(air, land);
        SoundEvent sound = land == NONE ? null : loop(air.biome(land));
        aim = volume;
        if (loop != null && !mc.getSoundManager().isActive(loop)) {
            // The game has dropped it, as it does with all sounds when it loads its resources again, or has never played it.
            loop = null;
        }
        if (loop != null && loop.event != sound) {
            // It goes on by itself until it has faded out.
            loop.aim(0);
            loop = null;
        }
        if (loop != null) {
            loop.aim(volume);
        }
        wait = Math.max(0, wait - 1);
        if (loop == null && sound != null && volume > 0 && wait == 0) {
            start(mc, sound, volume);
        }
        if (land != NONE) {
            add(mc, air.biome(land), volume, random);
        }
    }

    /** Called where there is no world. The game has stopped all sounds, and does not tell them. */
    public void leave() {
        loop = null;
        aim = 0;
        wait = 0;
    }

    /** Only when the player comes onto the water, or from one land's sound to another's. */
    private void start(Minecraft mc, SoundEvent sound, float volume) {
        wait = PATIENCE;
        loop = new Loop(sound);
        loop.aim(volume);
        mc.getSoundManager().play(loop);
    }

    /** The nearest land that has a sound. */
    private static int loudest(GielinorAir air) {
        int loudest = NONE;
        for (int i = 0; i < GielinorBiome.ALL.size(); i++) {
            if (air.share(i) > (loudest == NONE ? 0 : air.share(loudest)) && loop(air.biome(i)) != null) {
                loudest = i;
            }
        }
        return loudest;
    }

    /** From 0 to 1. Lands with the same sound count together. */
    static float volume(GielinorAir air, int land) {
        SoundEvent sound = loop(air.biome(land));
        double all = 0;
        for (int i = 0; i < GielinorBiome.ALL.size(); i++) {
            all += air.share(i) > 0 && loop(air.biome(i)) == sound ? air.share(i) : 0;
        }
        return (float) Mth.clamp(all * air.strength(), 0, 1);
    }

    @Nullable
    private static SoundEvent loop(Holder<Biome> biome) {
        //? if >=26.1 {
        Holder<SoundEvent> loop = sounds(biome).loop().orElse(null);
        //?} else
        /*Holder<SoundEvent> loop = biome.value().getAmbientLoop().orElse(null);*/
        return loop == null ? null : loop.value();
    }

    /** What the game plays now and then on top of the loop: there as often as on land, and less often farther out. */
    private static void add(Minecraft mc, Holder<Biome> biome, float volume, RandomSource random) {
        //? if >=26.1 {
        List<AmbientAdditionsSettings> all = sounds(biome).additions();
        for (int i = 0; i < all.size(); i++) {
            AmbientAdditionsSettings additions = all.get(i);
            if (random.nextDouble() < additions.tickChance() * volume) {
                mc.getSoundManager().play(SimpleSoundInstance.forAmbientAddition(additions.soundEvent().value()));
            }
        }
        //?} else {
        /*AmbientAdditionsSettings additions = biome.value().getAmbientAdditions().orElse(null);
        if (additions != null && random.nextDouble() < additions.getTickChance() * volume) {
            mc.getSoundManager().play(SimpleSoundInstance.forAmbientAddition(additions.getSoundEvent().value()));
        }
        *///?}
    }

    //? if >=26.1 {
    private static AmbientSounds sounds(Holder<Biome> biome) {
        return biome.value().getAttributes().applyModifier(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.EMPTY);
    }
    //?}

    /** How loud the sound of the lands is meant to be on the water now, for the tests. */
    public float volume() {
        return aim;
    }

    /** Whether the game plays that sound now, for the tests. */
    public boolean isPlaying(Minecraft mc) {
        return loop != null && mc.getSoundManager().isActive(loop);
    }

    /** One sound that goes on until it has been silent for a moment. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private final SoundEvent event;
        private float aim;
        private float faded;

        Loop(SoundEvent event) {
            super(Objects.requireNonNull(event, "a sound"), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.event = event;
            looping = true;
            delay = 0;
            volume = 0;
            relative = true;
        }

        void aim(float volume) {
            aim = volume;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (aim <= 0 && faded <= 0) {
                stop();
                return;
            }
            faded += Mth.clamp(aim - faded, -1 / FADE, 1 / FADE);
            // Together with the same sound that the game fades evenly the other way, this is as loud as one of them alone.
            volume = Mth.sqrt(faded * (2 - faded));
        }
    }
}
