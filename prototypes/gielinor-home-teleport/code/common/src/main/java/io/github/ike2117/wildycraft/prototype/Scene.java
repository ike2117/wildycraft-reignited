package io.github.ike2117.wildycraft.prototype;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** THROWAWAY PROTOTYPE. One run of an entrance, from the first sign of it to the end of the arrival. */
abstract class Scene {
    /** Which of the three looks: A, B or C. */
    final char look;
    int age;
    /** Ticks since the arrival, or -1 before it. */
    int since = -1;
    Vec3 there = Vec3.ZERO;
    float thereYaw;
    boolean over;

    Scene(char look) {
        this.look = look;
    }

    abstract void tick(Minecraft mc);

    abstract void draw(Fx fx, float t, float partial);

    void arrived(Minecraft mc) {
    }

    static void sound(SoundEvent event, double volume, double pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), event, SoundSource.PLAYERS, (float) volume, (float) pitch, false);
        }
    }

    /** The pitch that is so many semitones above or below the sound as it is. */
    static double tone(int semitones) {
        return Math.pow(2, semitones / 12.0);
    }

    /** A number from 0 to 1 that is always the same for the same place in a list. */
    static double rnd(int index, int kind) {
        return new Random(index * 7919L + kind * 104_729L).nextDouble();
    }
}
