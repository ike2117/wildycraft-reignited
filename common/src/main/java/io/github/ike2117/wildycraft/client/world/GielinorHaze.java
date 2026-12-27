package io.github.ike2117.wildycraft.client.world;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/^*
 * The fog and the sky around the camera before 26.1, over the water as well as over land: see {@link GielinorAir}. The game blends the
 * colours of the biomes itself. The numbers here say by how much more or less of a colour there is with the air of the lands. From 26.1
 * on, GielinorAirBlend does all of this at once.
 ^/
public final class GielinorHaze {
    /^* Only for the render thread, and the same for the fog and the sky, so that both ask only once for a frame. ^/
    public static final GielinorHaze INSTANCE = new GielinorHaze();
    private static final int CHANNELS = 3;
    /^* There is no colour as dark as this in any biome's fog or sky, but in one of a data pack. ^/
    private static final double DARKEST = 0.004;
    private static final double[] BLEND = {0, 1, 4, 6, 4, 1, 0};

    private final GielinorAir air = new GielinorAir();
    private final GielinorFog distances = new GielinorFog(air);
    private final float[] fog = new float[CHANNELS];
    private final float[] sky = new float[CHANNELS];

    private GielinorHaze() {
    }

    /^* Looks at a place. Returns whether the colours there are not those of the game. ^/
    public boolean look(ClientLevel level, Vec3 eye) {
        if (level.dimension() != GielinorWorld.GIELINOR
                || !air.look(level, level.getGameTime(), GielinorAir.range(Minecraft.getInstance()), eye.x, eye.z)) {
            return false;
        }
        for (int channel = 0; channel < CHANNELS; channel++) {
            fog[channel] = more(level, eye, channel, false);
            sky[channel] = more(level, eye, channel, true);
        }
        return true;
    }

    /^* Looks at a place. Returns whether the fog there has distances of its own. ^/
    public boolean fog(ClientLevel level, Vec3 eye) {
        if (level.dimension() != GielinorWorld.GIELINOR) {
            return false;
        }
        air.lookAround(level, level.getGameTime(), GielinorAir.range(Minecraft.getInstance()), eye.x, eye.z);
        return distances.look(level, level.getGameTime(), eye.x, eye.y, eye.z);
    }

    /^* How much of one channel of a colour there should be, for each part of it that the game has. ^/
    private float more(ClientLevel level, Vec3 eye, int channel, boolean ofSky) {
        double usual = usual(level, eye, channel, ofSky);
        double change = 0;
        for (int i = 0; i < GielinorBiome.ALL.size(); i++) {
            double part = air.change(i);
            change += part == 0 ? 0 : part * channel(air.biome(i).value(), channel, ofSky);
        }
        return usual < DARKEST ? 1 : (float) Math.max(0, (usual + change) / usual);
    }

    /^* The same as the game's CubicSampler makes of the biomes, without the height. ^/
    private static double usual(ClientLevel level, Vec3 eye, int channel, boolean ofSky) {
        double quartX = eye.x / 4 - 0.5;
        double quartZ = eye.z / 4 - 0.5;
        int middleX = (int) Math.floor(quartX);
        int middleZ = (int) Math.floor(quartZ);
        double usual = 0;
        for (int i = 0; i < 36; i++) {
            int dx = i % 6;
            int dz = i / 6;
            double weightX = BLEND[dx + 1] + (quartX - middleX) * (BLEND[dx] - BLEND[dx + 1]);
            double weightZ = BLEND[dz + 1] + (quartZ - middleZ) * (BLEND[dz] - BLEND[dz + 1]);
            usual += weightX * weightZ / 256 * channel(level.getNoiseBiome(middleX - 2 + dx, 0, middleZ - 2 + dz).value(), channel, ofSky);
        }
        return usual;
    }

    private static double channel(Biome biome, int channel, boolean ofSky) {
        int colour = ofSky ? biome.getSkyColor() : biome.getFogColor();
        return (colour >> 16 - 8 * channel & 0xFF) / 255.0;
    }

    public GielinorFog distances() {
        return distances;
    }

    public float fogRed() {
        return fog[0];
    }

    public float fogGreen() {
        return fog[1];
    }

    public float fogBlue() {
        return fog[2];
    }

    /^* The colour of the sky at a place, of which the game has worked out the usual one for the hour and the weather. ^/
    public Vec3 sky(ClientLevel level, Vec3 eye, Vec3 usual) {
        return look(level, eye) ? usual.multiply(sky[0], sky[1], sky[2]) : usual;
    }
}
*///?}
