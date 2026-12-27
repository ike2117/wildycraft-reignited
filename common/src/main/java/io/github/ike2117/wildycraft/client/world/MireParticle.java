package io.github.ike2117.wildycraft.client.world;

import dev.architectury.registry.client.particle.ParticleProviderRegistry;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=26.1 {
import net.minecraft.client.particle.SingleQuadParticle;
//?} else {
/*import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
*///?}
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Mist that creeps over the ground of Morytania, or a sickly bubble that swells on the water of its swamp and bursts. Neither glows. */
//? if >=26.1 {
public final class MireParticle extends SingleQuadParticle {
//?} else {
/*public final class MireParticle extends TextureSheetParticle {
*///?}
    private static final float FADE = 50;
    /** In how many ticks a bubble grows. */
    private static final float SWELL = 25;
    private final boolean bubble;
    private final float strongest;
    private final float widest;

    private MireParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, boolean bubble) {
        //? if >=26.1 {
        super(level, x, y, z, sprites.first());
        //?} else {
        /*super(level, x, y, z);
        pickSprite(sprites);
        *///?}
        this.bubble = bubble;
        strongest = bubble ? 0.85F : 0.16F + 0.12F * random.nextFloat();
        widest = bubble ? 0.07F + 0.06F * random.nextFloat() : 1.5F + 1.2F * random.nextFloat();
        lifetime = bubble ? 35 + random.nextInt(30) : 170 + random.nextInt(90);
        // Nothing has to be looked up in the world while it is there.
        hasPhysics = false;
        gravity = 0;
        friction = 1;
        double speed = bubble ? 0 : 0.022;
        xd = speed * (random.nextDouble() - 0.5);
        yd = 0;
        zd = speed * (random.nextDouble() - 0.5);
        quadSize = bubble ? 0 : widest;
        alpha = 0;
    }

    /** Tells the game how to draw them. On 1.21.1 the NeoForge module does it, as Architectury does not pass it on there. */
    public static void register() {
        ParticleProviderRegistry.register(GielinorWorld.MIRE_MIST, MireParticle::mist);
        ParticleProviderRegistry.register(GielinorWorld.SWAMP_BUBBLE, MireParticle::bubble);
    }

    public static ParticleProvider<SimpleParticleType> mist(SpriteSet sprites) {
        return provider(sprites, false);
    }

    public static ParticleProvider<SimpleParticleType> bubble(SpriteSet sprites) {
        return provider(sprites, true);
    }

    private static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites, boolean bubble) {
        //? if >=26.1 {
        return (type, level, x, y, z, xd, yd, zd, random) -> new MireParticle(level, x, y, z, sprites, bubble);
        //?} else {
        /*return (type, level, x, y, z, xd, yd, zd) -> new MireParticle(level, x, y, z, sprites, bubble);
        *///?}
    }

    @Override
    public void tick() {
        super.tick();
        if (!bubble) {
            alpha = strongest * Mth.clamp(Math.min(age, lifetime - age) / FADE, 0, 1);
            return;
        }
        alpha = strongest;
        quadSize = widest * Math.min(1, age / SWELL);
        if (age == lifetime) {
            level.playLocalSound(x, y, z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.AMBIENT, 0.12F, 0.6F + 0.3F * random.nextFloat(), false);
        }
    }
    //? if >=26.1 {

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
    //?} else {

    /*@Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    *///?}
}
