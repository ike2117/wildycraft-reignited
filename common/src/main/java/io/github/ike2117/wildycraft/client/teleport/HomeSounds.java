package io.github.ike2117.wildycraft.client.teleport;

import io.github.ike2117.wildycraft.world.teleport.HomeTeleportContent;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportPhase;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** What there is to hear in each tick of a home teleport. */
final class HomeSounds {
    /** Notes of the runes in semitones, one more for each. */
    private static final int[] SCALE = {0, 3, 5, 7, 10, 12, 15, 17};
    private static final int LOWER = 5;
    private static final double SEMITONES = 12;
    /** The wind swells for 1.2 seconds before they are gone. */
    private static final int WIND = 230;
    private static final int STROKE = 7;

    private HomeSounds() {
    }

    static void play(ClientLevel level, HomeTeleportPhase phase, int age, double x, double y, double z, boolean own) {
        if (phase == HomeTeleportPhase.CASTING) {
            Place at = new Place(level, x, y, z, own);
            drawing(at, age);
            // The script stands still for a while, and a sound in it must not repeat.
            if (HomeMotion.script(age) > HomeMotion.script(age - 1)) {
                reading(at, (int) HomeMotion.script(age));
            }
            if (age == WIND) {
                at.play(own ? HomeTeleportContent.DEPART_OWN.get() : HomeTeleportContent.DEPART.get(), 1, 1);
            }
        } else if (phase == HomeTeleportPhase.ARRIVING) {
            arrived(new Place(level, x, y, z, own), age);
        }
    }

    /** Where the sounds are. Louder than 1 only means that a sound carries further, which is for the reader alone. */
    private record Place(ClientLevel level, double x, double y, double z, boolean own) {
        private void play(SoundEvent event, double volume, double pitch) {
            level.playLocalSound(x, y, z, event, SoundSource.PLAYERS, own ? (float) volume : Math.min(1, (float) volume), (float) pitch, false);
        }
    }

    private static void drawing(Place at, int t) {
        if (t >= HomeMotion.DRAW && t < HomeMotion.DRAWN - 3 && (t - HomeMotion.DRAW) % STROKE == 0) {
            at.play(SoundEvents.BRUSH_GENERIC, 1.7, 1.05 + 0.04 * ((t / STROKE) % 3));
        }
        if (t == HomeMotion.DRAWN + 17) {
            at.play(SoundEvents.WOOL_FALL, 0.8, 0.9);
        }
        if (t == HomeMotion.BOOK_OUT) {
            at.play(leather(), 0.5, 1.3);
        }
        if (t == HomeMotion.SPILL + 1) {
            at.play(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.45, 0.75);
        }
    }

    private static void reading(Place at, int t) {
        if (t == HomeMotion.OPENED - 7 || t == 157 || t == 185) {
            at.play(SoundEvents.BOOK_PAGE_TURN, 1, t == 157 ? 1.1 : 0.95);
        }
        for (int k = 0; k < SCALE.length; k++) {
            if (t == HomeEffects.lights(k)) {
                at.play(SoundEvents.AMETHYST_BLOCK_CHIME, 3.2, Math.pow(2, (SCALE[k] - LOWER) / SEMITONES));
            }
        }
        if (t == HomeMotion.RUNES + 6) {
            at.play(SoundEvents.BEACON_AMBIENT, 1, 1.4);
        }
        int charge = t - HomeMotion.CHARGE;
        if (charge == 0) {
            at.play(SoundEvents.BEACON_POWER_SELECT, 0.8, 1.2);
        }
        if (charge == 8 || charge == 15 || charge == 21 || charge == 26) {
            at.play(SoundEvents.BOOK_PAGE_TURN, 0.6, 1.2 + 0.02 * charge);
        }
    }

    private static void arrived(Place at, int s) {
        if (s == 1) {
            at.play(at.own ? HomeTeleportContent.ARRIVE_OWN.get() : HomeTeleportContent.ARRIVE.get(), 1, 1);
        }
        if (s == 7) {
            at.play(SoundEvents.BOOK_PAGE_TURN, 0.4, 0.95);
        }
        if (s == HomeMotion.SHUT - 2) {
            at.play(SoundEvents.BOOK_PUT, 1, 0.9);
        }
        if (s == HomeMotion.AWAY + 11) {
            at.play(leather(), 0.4, 1.2);
        }
        if (s == HomeMotion.AWAY + 21 || s == HomeMotion.AWAY + 29) {
            at.play(SoundEvents.GRASS_STEP, 0.4, 0.9);
        }
    }

    private static SoundEvent leather() {
        //? if >=1.21 {
        return SoundEvents.ARMOR_EQUIP_LEATHER.value();
        //?} else {
        /*return SoundEvents.ARMOR_EQUIP_LEATHER;
        *///?}
    }
}
