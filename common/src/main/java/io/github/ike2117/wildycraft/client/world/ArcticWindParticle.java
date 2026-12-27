package io.github.ike2117.wildycraft.client.world;

import dev.architectury.registry.client.particle.ParticleProviderRegistry;
import io.github.ike2117.wildycraft.world.GielinorTints;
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
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/** Snow that the wind drives almost level over the Fremennik lands, the way their pines lean. There is none below a roof or in a cave. */
//? if >=26.1 {
public final class ArcticWindParticle extends SingleQuadParticle {
//?} else {
/*public final class ArcticWindParticle extends TextureSheetParticle {
*///?}
    private static final float FADE_IN = 5;
    private static final float FADE_OUT = 10;
    private static final double SPEED = 0.34;
    /** How far it is tossed up and down, in blocks each tick. */
    private static final double TOSS = 0.05;
    private final float phase;
    private final double fall;

    private ArcticWindParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        //? if >=26.1 {
        super(level, x, y, z, sprites.first());
        setSprite(sprites.get(level.getRandom()));
        //?} else {
        /*super(level, x, y, z);
        pickSprite(sprites);
        *///?}
        phase = random.nextFloat() * Mth.TWO_PI;
        quadSize = 0.07F + 0.08F * random.nextFloat();
        lifetime = 24 + random.nextInt(22);
        // Nothing has to be looked up in the world while it flies.
        hasPhysics = false;
        gravity = 0;
        friction = 1;
        double speed = SPEED * (0.7 + 0.8 * random.nextDouble());
        fall = -0.012 - 0.03 * random.nextDouble();
        xd = GielinorTints.LEE_X * speed;
        yd = fall;
        zd = GielinorTints.LEE_Z * speed;
        alpha = 0;
    }

    /** Tells the game how to draw them. On 1.21.1 the NeoForge module does it, as Architectury does not pass it on there. */
    public static void register() {
        ParticleProviderRegistry.register(GielinorWorld.ARCTIC_WIND, ArcticWindParticle::provider);
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        //? if >=26.1 {
        return (type, level, x, y, z, xd, yd, zd, random) -> inTheOpen(level, x, y, z, sprites);
        //?} else {
        /*return (type, level, x, y, z, xd, yd, zd) -> inTheOpen(level, x, y, z, sprites);
        *///?}
    }

    private static @Nullable ArcticWindParticle inTheOpen(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        boolean covered = y < level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
        return covered ? null : new ArcticWindParticle(level, x, y, z, sprites);
    }

    @Override
    public void tick() {
        super.tick();
        yd = fall + TOSS * Mth.sin(phase + age * 0.3F);
        alpha = 0.85F * Mth.clamp(Math.min(age / FADE_IN, (lifetime - age) / FADE_OUT), 0, 1);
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
