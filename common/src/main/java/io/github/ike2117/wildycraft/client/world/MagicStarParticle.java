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
import net.minecraft.util.Mth;

/** One of the stars of a magic tree's leaves, as large as there, which sinks from it, twinkles and fades. It is as bright at night as by day. */
//? if >=26.1 {
public final class MagicStarParticle extends SingleQuadParticle {
//?} else {
/*public final class MagicStarParticle extends TextureSheetParticle {
*///?}
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float FADE_IN = 8;
    private static final float FADE_OUT = 24;
    /** Half as wide as the star in the leaves, which is three of the sixteen texels of a block. */
    private static final float SIZE = 3 / 32F;
    private final float phase;

    private MagicStarParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        //? if >=26.1 {
        super(level, x, y, z, sprites.first());
        //?} else {
        /*super(level, x, y, z);
        pickSprite(sprites);
        *///?}
        phase = random.nextFloat() * Mth.TWO_PI;
        quadSize = SIZE;
        lifetime = 60 + random.nextInt(40);
        // Nothing has to be looked up in the world while it falls.
        hasPhysics = false;
        gravity = 0;
        friction = 1;
        xd = 0.008 * (random.nextDouble() - 0.5);
        yd = -0.016 - 0.014 * random.nextDouble();
        zd = 0.008 * (random.nextDouble() - 0.5);
        alpha = 0;
    }

    /** Tells the game how to draw them. On 1.21.1 the NeoForge module does it, as Architectury does not pass it on there. */
    public static void register() {
        ParticleProviderRegistry.register(GielinorWorld.MAGIC_STAR, MagicStarParticle::provider);
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        //? if >=26.1 {
        return (type, level, x, y, z, xd, yd, zd, random) -> new MagicStarParticle(level, x, y, z, sprites);
        //?} else {
        /*return (type, level, x, y, z, xd, yd, zd) -> new MagicStarParticle(level, x, y, z, sprites);
        *///?}
    }

    @Override
    public void tick() {
        super.tick();
        float twinkle = 0.8F + 0.2F * Mth.sin(phase + age * 0.35F);
        alpha = twinkle * Mth.clamp(Math.min(age / FADE_IN, (lifetime - age) / FADE_OUT), 0, 1);
    }
    //? if >=26.1 {

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return FULL_BRIGHT;
    }
    //?} else {

    /*@Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return FULL_BRIGHT;
    }
    *///?}
}
