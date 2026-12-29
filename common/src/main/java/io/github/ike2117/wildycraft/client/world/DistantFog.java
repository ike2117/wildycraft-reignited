package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
//? if >=26.1 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
//?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
*///?}

/**
 * The fog of Gielinor's lands as one sees it from outside. The game's own fog follows the camera, so a land has none until one is in
 * it. This draws over the finished world, before the hand. For each pixel, its shader follows the line of sight over {@link FogMap} and
 * adds up how far it goes through the air of each land. With the same start and end as the game's fog, the land looks from outside as
 * it does from inside, and where the camera has a land's own fog already, nothing is added to it. A frame in which it could not add
 * anything goes without all of this.
 *
 * <p>Most shader packs leave out the game's fog. While one is in use, the camera's air counts as clear, so that this is also the fog
 * of the land that the camera is in, and as solid at its end as the game's would be; blindness and darkness still end it. Only for the
 * render thread. A frame allocates nothing but the game's own small objects for a render pass.
 */
public final class DistantFog {
    static final int LANDS = FogMap.LANDS.size();
    /** The numbers for the shader: a matrix, four times four numbers, twice four for each land, and the box around all fog. */
    static final int NUMBERS = 16 + 4 * 4 + 2 * 4 * LANDS + 4;
    /** The drifts of the fog jump when the camera passes so many maps, or after so many ticks. More would be too much for a float. */
    private static final int MAPS = 16;
    private static final long LONG = 1 << 20;
    /** Up to about so many blocks above the ground all of the fog is there, and at the top none is left. */
    private static final float FULL = 10;
    private static final float TOP = 42;
    /** How much of the clear air at the start of a land's fog is kept. */
    private static final float START = 0.5F;
    /** How much of what is behind the fog it can hide as seen from outside a land, how uneven it is, and how much of the colour of the camera's air it takes on. */
    private static final float MOST = 0.94F;
    private static final float DRIFTS = 0.35F;
    private static final float PALE = 0.34F;
    /** The shader reads the map at up to half a cell from a place, and sees a cell from up to half of one beside it. The rest is for its rounding. */
    private static final int PADDING = 12;
    /** Deeper than one can see, as the fog goes on below the ground where that is not loaded. */
    private static final int DEEP = 2 * FogMap.FARTHEST;
    /** Fog that ends so much closer than the camera's own changes no pixel by a half of what a screen can show. */
    private static final float SAME = 1.0002F;
    /** Where the fog of clear air ends, as that of a biome without a fog of its own does from 26.1 on. */
    private static final float CLEAR = 1024;
    /** After the constants, which it needs. */
    public static final DistantFog INSTANCE = new DistantFog();

    private final FogMap map = new FogMap();
    private final ShaderPacks packs = ShaderPacks.INSTANCE;
    private final DistantFogPass pass = new DistantFogPass();
    /** Red, green and blue of each land's fog, one after the other. */
    private final float[] colours = new float[3 * LANDS];
    private final float[] starts = new float[LANDS];
    private final float[] ends = new float[LANDS];
    private final float[] numbers = new float[NUMBERS];
    private final Matrix4f toWorld = new Matrix4f();
    private final FrustumIntersection view = new FrustumIntersection();
    private final Underground underground = new Underground();
    //? if >=26.1 {
    private final SpatialAttributeInterpolator[] airs = new SpatialAttributeInterpolator[LANDS];
    private final Matrix4f projection = new Matrix4f();
    //?} else {
    /*private final Biome[] airs = new Biome[LANDS];
    *///?}
    @Nullable
    private ClientLevel level;
    private int range;
    private boolean drawn;
    /** Whether a shader pack draws the world and the camera sees as far as usual, so none of the game's fog is to be counted on. */
    private boolean unfogged;

    private DistantFog() {
    }

    /** What the graphics card does. */
    public DistantFogPass pass() {
        return pass;
    }

    /** Whether the last frame had any of this, for the tests. */
    public boolean isDrawn() {
        return drawn;
    }

    /** Called once for every tick of the client. */
    public void clientTick(Minecraft mc) {
        ClientLevel now = mc.level;
        if (now == null || now.dimension() != GielinorWorld.GIELINOR) {
            level = null;
            pass.release();
            return;
        }
        if (now != level) {
            level = now;
            map.leave();
            learn(now);
        }
        //? if >=26.1 {
        Vec3 eye = mc.gameRenderer.getMainCamera().position();
        //?} else {
        /*Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        *///?}
        LocalPlayer player = mc.player;
        unfogged = packs.areInUse() && !packs.isUnknown() && player != null && !isBlinded(player);
        range = Math.min(FogMap.FARTHEST, mc.options.getEffectiveRenderDistance() * 16);
        map.tick(now, eye.x, eye.z, range);
        if (map.isFoggy()) {
            colour(now, eye);
        }
    }

    private static boolean isBlinded(LocalPlayer player) {
        return player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS);
    }

    /** The air of each land by itself, from the biomes' own files. */
    private void learn(ClientLevel now) {
        for (int i = 0; i < LANDS; i++) {
            Holder<Biome> biome = now.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(FogMap.LANDS.get(i).key());
            //? if >=26.1 {
            airs[i] = new SpatialAttributeInterpolator().accumulate(1, biome.value().getAttributes());
            //?} else {
            /*airs[i] = biome.value();
            *///?}
        }
    }

    //? if >=26.1 {
    private <T> T in(ClientLevel now, Vec3 eye, int land, EnvironmentAttribute<T> attribute) {
        return now.environmentAttributes().getValue(attribute, eye, airs[land]);
    }

    /** The colour of each land's fog at this hour and in this weather, as the game's AtmosphericFogEnvironment works it out inside. */
    private void colour(ClientLevel now, Vec3 eye) {
        float rain = now.getRainLevel(1);
        float thunder = 1 - 0.5F * now.getThunderLevel(1);
        for (int i = 0; i < LANDS; i++) {
            starts[i] = in(now, eye, i, EnvironmentAttributes.FOG_START_DISTANCE);
            ends[i] = Math.max(starts[i] + 1, in(now, eye, i, EnvironmentAttributes.FOG_END_DISTANCE));
            int sky = ARGB.scaleRGB(in(now, eye, i, EnvironmentAttributes.SKY_COLOR), (1 - 0.5F * rain) * thunder,
                    (1 - 0.5F * rain) * thunder, (1 - 0.4F * rain) * thunder);
            float skyEnd = Math.min(in(now, eye, i, EnvironmentAttributes.SKY_FOG_END_DISTANCE), range) / 16;
            float part = 1 - (float) Math.pow(Mth.clampedLerp(skyEnd / 32, 0.25F, 1), 0.25);
            int colour = ARGB.srgbLerp(part, in(now, eye, i, EnvironmentAttributes.FOG_COLOR), sky);
            colours[3 * i] = ARGB.redFloat(colour);
            colours[3 * i + 1] = ARGB.greenFloat(colour);
            colours[3 * i + 2] = ARGB.blueFloat(colour);
        }
    }

    /** Takes the projection with which the game is about to draw the world: that of the camera, moved by steps, hits and nausea. */
    public void projection(Matrix4fc ofLevel) {
        projection.set(ofLevel);
    }

    /** Draws the fog over the finished world. */
    public void render(CameraRenderState camera, RenderTarget screen) {
        drawn = false;
        boolean open = camera.fogType == FogType.NONE || camera.fogType == FogType.ATMOSPHERIC;
        FogData fog = camera.fogData;
        float end = unfogged ? CLEAR : fog.environmentalEnd;
        if (level == null || !open || !isThicker(end)
                || !look(projection, camera.viewRotationMatrix, camera.pos, RenderSystem.getDevice().isZZeroToOne())) {
            return;
        }
        put(5, fog.color.x, fog.color.y, fog.color.z, end);
        fill(level, camera.pos, unfogged ? 0 : fog.environmentalStart, fog.environmentalEnd);
        drawn = pass.draw(map, numbers, screen);
    }
    //?} else {
    /*/^*
     * The colour of each land's fog at this hour and in this weather, as the game's FogRenderer and ClientLevel work it out inside,
     * without the red of a sunset.
     ^/
    private void colour(ClientLevel now, Vec3 eye) {
        float day = Mth.clamp(Mth.cos(now.getTimeOfDay(1) * Mth.TWO_PI) * 2 + 0.5F, 0, 1);
        float rain = now.getRainLevel(1);
        float thunder = now.getThunderLevel(1);
        float part = 1 - (float) Math.pow(0.25F + 0.75F * range / 512, 0.25);
        for (int i = 0; i < LANDS; i++) {
            starts[i] = GielinorFog.LANDS.get(i).start();
            ends[i] = GielinorFog.LANDS.get(i).end();
            int sky = airs[i].getSkyColor();
            int fog = airs[i].getFogColor();
            float grey = day * (0.3F * channel(sky, 0) + 0.59F * channel(sky, 1) + 0.11F * channel(sky, 2));
            float wetGrey = grey * (1 - 0.3F * rain);
            for (int c = 0; c < 3; c++) {
                float above = Mth.lerp(0.75F * rain, day * channel(sky, c), 0.6F * grey);
                above = Mth.lerp(0.75F * thunder, above, 0.2F * wetGrey);
                // The Overworld's fog at night.
                float mist = channel(fog, c) * (c < 2 ? day * 0.94F + 0.06F : day * 0.91F + 0.09F);
                colours[3 * i + c] = Mth.lerp(part, mist, above) * (1 - (c < 2 ? 0.5F : 0.4F) * rain) * (1 - 0.5F * thunder);
            }
        }
    }

    private static float channel(int colour, int channel) {
        return (colour >> 16 - 8 * channel & 0xFF) / 255F;
    }

    /^* Draws the fog over the finished world. ^/
    public void render(Minecraft mc, Matrix4f projection, Matrix4f viewRotation) {
        drawn = false;
        Camera camera = mc.gameRenderer.getMainCamera();
        LocalPlayer player = mc.player;
        if (level == null || player == null || camera.getFluidInCamera() != FogType.NONE || !map.isFoggy()) {
            return;
        }
        GielinorHaze haze = GielinorHaze.INSTANCE;
        haze.fog(level, camera.getPosition());
        // As from 26.1 on, where a biome without a fog of its own has one that ends here.
        float own = haze.distances().end(CLEAR, false);
        if (isBlinded(player)) {
            own = Math.min(own, RenderSystem.getShaderFogEnd());
        }
        float end = unfogged ? CLEAR : own;
        if (!isThicker(end) || !look(projection, viewRotation, camera.getPosition(), false)) {
            return;
        }
        float[] colour = RenderSystem.getShaderFogColor();
        put(5, colour[0], colour[1], colour[2], end);
        fill(level, camera.getPosition(), unfogged ? 0 : haze.distances().ownStart(), own);
        drawn = pass.draw(map, numbers, mc.getMainRenderTarget());
    }
    *///?}

    /** Whether any land on the map has fog that ends closer than the camera's own. The shader leaves out all other fog. */
    private boolean isThicker(float cameraEnd) {
        for (int i = 0; i < LANDS; i++) {
            if (map.has(i) && cameraEnd > SAME * ends[i]) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts in the box around all fog, and the matrix from a pixel and its depth, all from 0 to 1, to a place as seen from the camera.
     * Returns whether the box is in view. Only if there is any fog.
     */
    private boolean look(Matrix4fc projected, Matrix4fc viewRotation, Vec3 eye, boolean zeroToOne) {
        float west = (float) (map.west() - PADDING - eye.x);
        float north = (float) (map.north() - PADDING - eye.z);
        float east = (float) (map.east() + PADDING - eye.x);
        float south = (float) (map.south() + PADDING - eye.z);
        toWorld.set(projected).mul(viewRotation);
        // With depths from 0 to 1 the near plane of this is a little too close, which only makes the view larger.
        view.set(toWorld);
        if (!view.testAab(west, -DEEP, north, east, (float) (map.highest() + TOP - eye.y), south)) {
            return false;
        }
        put(8 + 2 * LANDS, west, north, east, south);
        toWorld.invert();
        toWorld.translate(-1, -1, zeroToOne ? 0 : -1).scale(2, 2, zeroToOne ? 1 : 2);
        toWorld.get(numbers);
        return true;
    }

    /**
     * The other numbers in the order of the shader, except for those of the camera's own fog. The end of the fog of the camera's place
     * says how far into a land it is, also where a shader pack leaves that fog out.
     */
    private void fill(ClientLevel now, Vec3 eye, float cameraStart, float placeEnd) {
        int around = MAPS * FogMap.SIDE * FogMap.CELL;
        put(4, (float) Mth.positiveModulo(eye.x, around), (float) eye.y, (float) Mth.positiveModulo(eye.z, around), range);
        put(6, FULL, TOP, map.highest(), cameraStart);
        put(7, MOST, DRIFTS, PALE, now.getGameTime() % LONG);
        for (int i = 0; i < LANDS; i++) {
            float rate = 1 / (ends[i] - starts[i]);
            put(8 + i, colours[3 * i], colours[3 * i + 1], colours[3 * i + 2], ends[i]);
            // The mist around the Fremennik mountains is darker than the pale sky behind them, and would show as a grey halo.
            GielinorBiome land = FogMap.LANDS.get(i);
            float light = land == GielinorBiome.FREMENNIK_ICELANDS || land == GielinorBiome.FREMENNIK_PEAKS ? 1 : 0;
            put(8 + LANDS + i, rate, START * starts[i] * rate, light, 0);
        }
        // Two of the places that are left.
        numbers[4 * (8 + LANDS) + 3] = underground.at(now, map, eye);
        numbers[4 * (9 + LANDS) + 3] = map.lowest();
        numbers[4 * (10 + LANDS) + 3] = placeEnd;
    }

    private void put(int row, float x, float y, float z, float w) {
        numbers[4 * row] = x;
        numbers[4 * row + 1] = y;
        numbers[4 * row + 2] = z;
        numbers[4 * row + 3] = w;
    }
}
