package io.github.ike2117.wildycraft.client.world;

//? if >=26.1 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;

/**
 * PROTOTYPE. The fog of Gielinor's lands as one sees it from outside. The game's own fog follows the camera, so a land has none until
 * one is in it. This draws one triangle over the finished world, before the hand. For each pixel, its shader follows the line of sight
 * over {@link FogMap} and adds up how far it goes through the air of each land. With the same start and end as the game's fog, the land
 * looks from outside as it does from inside, and where the camera has a land's own fog already, nothing is added to it.
 *
 * <p>Only for the render thread. A frame allocates nothing but the game's own small objects for a render pass.
 */
public final class DistantFog {
    private static final int LANDS = FogMap.LANDS.size();
    private static final String UNIFORMS = "DistantFog";
    private static final Supplier<String> LABEL = () -> "Distant fog";
    /** The drifts of the fog jump when the camera passes so many maps, or after so many ticks. More would be too much for a float. */
    private static final int MAPS = 16;
    private static final long LONG = 1 << 20;
    /** Red, green and blue, but not alpha. */
    private static final int COLOURS = 7;
    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(WildycraftMod.id("pipeline/distant_fog"))
            .withVertexShader("core/screenquad")
            .withFragmentShader(WildycraftMod.id("core/distant_fog"))
            .withSampler("DepthSampler")
            .withSampler("LandSampler")
            .withSampler("GroundSampler")
            .withUniform(UNIFORMS, UniformType.UNIFORM_BUFFER)
            .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), COLOURS))
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .build();
    /** After the constants, which it needs. */
    public static final DistantFog INSTANCE = new DistantFog();

    private final FogMap map = new FogMap();
    private final SpatialAttributeInterpolator[] airs = new SpatialAttributeInterpolator[LANDS];
    private final int[] colours = new int[LANDS];
    private final float[] starts = new float[LANDS];
    private final float[] ends = new float[LANDS];
    private final Matrix4f toWorld = new Matrix4f();
    private DistantFogStyle style = DistantFogStyle.first();
    @Nullable
    private ClientLevel level;
    @Nullable
    private Pictures pictures;
    private int range;

    private DistantFog() {
    }

    /** What the graphics card has of this. It stays until the game ends. */
    private record Pictures(GpuTexture lands, GpuTextureView landsView, GpuTexture ground, GpuTextureView groundView,
                            ByteBuffer landBytes, ByteBuffer groundBytes, MappableRingBuffer uniforms) {
        static Pictures create() {
            GpuDevice device = RenderSystem.getDevice();
            int usage = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING;
            GpuTexture lands = device.createTexture("Lands with fog", usage, TextureFormat.RGBA8, FogMap.SIDE, FogMap.SIDE, 1, 1);
            GpuTexture ground = device.createTexture("Ground below fog", usage, TextureFormat.RGBA8, FogMap.SIDE, FogMap.SIDE, 1, 1);
            Std140SizeCalculator size = new Std140SizeCalculator().putMat4f();
            for (int i = 0; i < 4 + 2 * LANDS; i++) {
                size.putVec4();
            }
            return new Pictures(lands, device.createTextureView(lands), ground, device.createTextureView(ground),
                    BufferUtils.createByteBuffer(FogMap.BYTES * FogMap.CELLS), BufferUtils.createByteBuffer(FogMap.BYTES * FogMap.CELLS),
                    new MappableRingBuffer(() -> UNIFORMS, GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_UNIFORM, size.get()));
        }
    }

    public void style(DistantFogStyle chosen) {
        style = Objects.requireNonNull(chosen);
    }

    public DistantFogStyle style() {
        return style;
    }

    /** Called once for every tick of the client. */
    public void clientTick(Minecraft mc) {
        ClientLevel now = mc.level;
        if (now == null || now.dimension() != GielinorWorld.GIELINOR) {
            level = null;
            return;
        }
        if (now != level) {
            level = now;
            map.clear();
            learn(now);
        }
        Vec3 eye = mc.gameRenderer.getMainCamera().position();
        range = Math.min(FogMap.FARTHEST, mc.options.getEffectiveRenderDistance() * 16);
        map.tick(now, eye.x, eye.z, range);
        if (map.isFoggy()) {
            colour(now, eye);
        }
    }

    /** The air of each land by itself, from the biomes' own files. */
    private void learn(ClientLevel now) {
        for (int i = 0; i < LANDS; i++) {
            airs[i] = new SpatialAttributeInterpolator().accumulate(1,
                    now.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(FogMap.LANDS.get(i).key()).value().getAttributes());
        }
    }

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
            colours[i] = ARGB.srgbLerp(part, in(now, eye, i, EnvironmentAttributes.FOG_COLOR), sky);
        }
    }

    /** Draws the fog over the finished world. */
    public void render(CameraRenderState camera, RenderTarget screen) {
        boolean open = camera.fogType == FogType.NONE || camera.fogType == FogType.ATMOSPHERIC;
        if (level == null || !open || style == DistantFogStyle.NOW || !map.isFoggy()
                || screen.getColorTextureView() == null || screen.getDepthTextureView() == null) {
            return;
        }
        if (pictures == null) {
            pictures = Pictures.create();
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        if (map.copy(pictures.landBytes, pictures.groundBytes)) {
            write(encoder, pictures.lands, pictures.landBytes);
            write(encoder, pictures.ground, pictures.groundBytes);
        }
        GpuBuffer uniforms = pictures.uniforms.currentBuffer();
        try (GpuBuffer.MappedView view = encoder.mapBuffer(uniforms, false, true)) {
            fill(Std140Builder.intoBuffer(view.data()), camera);
        }
        try (RenderPass pass = encoder.createRenderPass(LABEL, screen.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.bindTexture("DepthSampler", screen.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.bindTexture("LandSampler", pictures.landsView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.bindTexture("GroundSampler", pictures.groundView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.setUniform(UNIFORMS, uniforms);
            pass.draw(0, 3);
        }
        pictures.uniforms.rotate();
    }

    private static void write(CommandEncoder encoder, GpuTexture texture, ByteBuffer bytes) {
        encoder.writeToTexture(texture, bytes, NativeImage.Format.RGBA, 0, 0, 0, 0, FogMap.SIDE, FogMap.SIDE);
    }

    /** The numbers for the shader, in its order. */
    private void fill(Std140Builder to, CameraRenderState camera) {
        // From a pixel and its depth, all from 0 to 1, to a place as seen from the camera.
        toWorld.set(camera.projectionMatrix).mul(camera.viewRotationMatrix).invert();
        boolean zeroToOne = RenderSystem.getDevice().isZZeroToOne();
        toWorld.translate(-1, -1, zeroToOne ? 0 : -1).scale(2, 2, zeroToOne ? 1 : 2);
        int around = MAPS * FogMap.SIDE * FogMap.CELL;
        FogData fog = camera.fogData;
        to.putMat4f(toWorld);
        to.putVec4((float) Mth.positiveModulo(camera.pos.x, around), (float) camera.pos.y, (float) Mth.positiveModulo(camera.pos.z, around), range);
        to.putVec4(fog.color.x, fog.color.y, fog.color.z, fog.environmentalEnd);
        to.putVec4(style.full(), style.top(), map.highest(), fog.environmentalStart);
        to.putVec4(style.most(), style.drifts(), style.pale(), level == null ? 0 : level.getGameTime() % LONG);
        for (int i = 0; i < LANDS; i++) {
            to.putVec4(ARGB.redFloat(colours[i]), ARGB.greenFloat(colours[i]), ARGB.blueFloat(colours[i]), ends[i]);
        }
        for (int i = 0; i < LANDS; i++) {
            float rate = 1 / (ends[i] - starts[i]);
            to.putVec4(style.density() * rate, style.start() * starts[i] * rate, 0, 0);
        }
    }
}
//?}
