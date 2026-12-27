package io.github.ike2117.wildycraft.client.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.nio.ByteBuffer;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.BufferUtils;
//? if >=26.1 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;
import net.minecraft.client.renderer.MappableRingBuffer;
//?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryUtil;
*///?}

/**
 * The part of {@link DistantFog} that the graphics card does: one shader over the whole screen, which reads the depth, the map and a
 * picture of random numbers for the drifts.
 */
public final class DistantFogPass {
    /** The name of the numbers as a whole. On older versions it is the one that they have in the shader. */
    private static final String NUMBERS = "Numbers";
    private static final String DEPTH = "DepthSampler";
    private static final String LAND = "LandSampler";
    private static final String GROUND = "GroundSampler";
    private static final String DRIFT = "DriftSampler";
    /** The random numbers along each side of their picture. The shader has the same number, and the two below. */
    private static final int DRIFTS = 256;
    /**
     * The numbers of one level of the noise are those of the level below it, so many further on along x and z. With these two, a place
     * has no twin closer than 43 numbers in any direction, which is 1,600 blocks for the large drifts and 560 for the small ones.
     */
    private static final int LEVEL_X = 42;
    private static final int LEVEL_Z = 12;
    //? if >=26.1 {
    private static final Supplier<String> LABEL = () -> "Distant fog";
    /** Red, green and blue, but not alpha. */
    private static final int COLOURS = 7;
    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(WildycraftMod.id("pipeline/distant_fog"))
            .withVertexShader("core/screenquad")
            .withFragmentShader(WildycraftMod.id("core/distant_fog"))
            .withSampler(DEPTH)
            .withSampler(LAND)
            .withSampler(GROUND)
            .withSampler(DRIFT)
            .withUniform(NUMBERS, UniformType.UNIFORM_BUFFER)
            .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), COLOURS))
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .build();

    @Nullable
    private Pictures pictures;

    DistantFogPass() {
    }

    /** What the graphics card has of this. It stays until the game ends. */
    private record Pictures(GpuTexture lands, GpuTextureView landsView, GpuTexture ground, GpuTextureView groundView, GpuTextureView drifts,
                            ByteBuffer landBytes, ByteBuffer groundBytes, MappableRingBuffer uniforms) {
        static Pictures create() {
            GpuDevice device = RenderSystem.getDevice();
            int usage = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING;
            GpuTexture lands = device.createTexture("Lands with fog", usage, TextureFormat.RGBA8, FogMap.SIDE, FogMap.SIDE, 1, 1);
            GpuTexture ground = device.createTexture("Ground below fog", usage, TextureFormat.RGBA8, FogMap.SIDE, FogMap.SIDE, 1, 1);
            GpuTexture drifts = device.createTexture("Drifts of fog", usage, TextureFormat.RGBA8, DRIFTS, DRIFTS, 1, 1);
            device.createCommandEncoder().writeToTexture(drifts, randomNumbers(), NativeImage.Format.RGBA, 0, 0, 0, 0, DRIFTS, DRIFTS);
            return new Pictures(lands, device.createTextureView(lands), ground, device.createTextureView(ground), device.createTextureView(drifts),
                    BufferUtils.createByteBuffer(FogMap.BYTES * FogMap.CELLS), BufferUtils.createByteBuffer(FogMap.BYTES * FogMap.CELLS),
                    new MappableRingBuffer(() -> NUMBERS, GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_UNIFORM, Float.BYTES * DistantFog.NUMBERS));
        }
    }

    /** Draws the fog over a screen. */
    void draw(FogMap map, float[] numbers, RenderTarget screen) {
        if (screen.getColorTextureView() == null || screen.getDepthTextureView() == null) {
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
            ByteBuffer to = view.data();
            for (int i = 0; i < numbers.length; i++) {
                to.putFloat(Float.BYTES * i, numbers[i]);
            }
        }
        try (RenderPass pass = encoder.createRenderPass(LABEL, screen.getColorTextureView(), OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            pass.bindTexture(DEPTH, screen.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.bindTexture(LAND, pictures.landsView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.bindTexture(GROUND, pictures.groundView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.bindTexture(DRIFT, pictures.drifts, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.setUniform(NUMBERS, uniforms);
            pass.draw(0, 3);
        }
        pictures.uniforms.rotate();
    }

    private static void write(CommandEncoder encoder, GpuTexture texture, ByteBuffer bytes) {
        encoder.writeToTexture(texture, bytes, NativeImage.Format.RGBA, 0, 0, 0, 0, FogMap.SIDE, FogMap.SIDE);
    }
    //?} else {
    /*public static final ResourceLocation SHADER = WildycraftMod.id("distant_fog");

    @Nullable
    private ShaderInstance shader;
    @Nullable
    private Pictures pictures;

    DistantFogPass() {
    }

    /^*
     * What the graphics card has of this, by OpenGL's numbers. It stays until the game ends. The frame buffer has the colours of the
     * screen but not its depth, which the shader reads and which must not be attached to anything meanwhile.
     ^/
    private record Pictures(int frame, Integer lands, Integer ground, Integer drifts, ByteBuffer landBytes, ByteBuffer groundBytes, VertexBuffer square) {
        static Pictures create() {
            int drifts = picture(DRIFTS);
            write(drifts, DRIFTS, randomNumbers());
            return new Pictures(GlStateManager.glGenFramebuffers(), picture(FogMap.SIDE), picture(FogMap.SIDE), drifts,
                    BufferUtils.createByteBuffer(FogMap.BYTES * FogMap.CELLS), BufferUtils.createByteBuffer(FogMap.BYTES * FogMap.CELLS), corners());
        }

        private static int picture(int side) {
            int id = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(id, side, side);
            RenderSystem.texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MIN_FILTER, GL30C.GL_LINEAR);
            RenderSystem.texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MAG_FILTER, GL30C.GL_LINEAR);
            RenderSystem.texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_WRAP_S, GL30C.GL_REPEAT);
            RenderSystem.texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_WRAP_T, GL30C.GL_REPEAT);
            return id;
        }

        private static VertexBuffer corners() {
            VertexBuffer square = new VertexBuffer(VertexBuffer.Usage.STATIC);
            square.bind();
            //? if >=1.21 {
            BufferBuilder corners = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            corners.addVertex(0, 0, 0).addVertex(1, 0, 0).addVertex(1, 1, 0).addVertex(0, 1, 0);
            square.upload(corners.buildOrThrow());
            //?} else {
            /^BufferBuilder corners = Tesselator.getInstance().getBuilder();
            corners.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            corners.vertex(0, 0, 0).endVertex();
            corners.vertex(1, 0, 0).endVertex();
            corners.vertex(1, 1, 0).endVertex();
            corners.vertex(0, 1, 0).endVertex();
            square.upload(corners.end());
            ^///?}
            VertexBuffer.unbind();
            return square;
        }
    }

    /^* Takes the shader, which the events of the loaders load, or none while there is no usable one. ^/
    public void use(@Nullable ShaderInstance loaded) {
        shader = loaded;
    }

    /^* Draws the fog over a screen. ^/
    void draw(FogMap map, float[] numbers, RenderTarget screen) {
        Uniform uniform = shader == null ? null : shader.getUniform(NUMBERS);
        if (uniform == null) {
            return;
        }
        if (pictures == null) {
            pictures = Pictures.create();
        }
        if (map.copy(pictures.landBytes, pictures.groundBytes)) {
            write(pictures.lands, FogMap.SIDE, pictures.landBytes);
            write(pictures.ground, FogMap.SIDE, pictures.groundBytes);
        }
        uniform.set(numbers);
        shader.setSampler(DEPTH, screen.getDepthTextureId());
        shader.setSampler(LAND, pictures.lands);
        shader.setSampler(GROUND, pictures.ground);
        shader.setSampler(DRIFT, pictures.drifts);
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, pictures.frame);
        // Each time, as the screen has another one after its size has changed.
        GlStateManager._glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL30C.GL_TEXTURE_2D, screen.getColorTextureId(), 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.colorMask(true, true, true, false);
        pictures.square.bind();
        pictures.square.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        screen.bindWrite(false);
    }

    private static void write(int picture, int side, ByteBuffer bytes) {
        RenderSystem.bindTexture(picture);
        RenderSystem.pixelStore(GL30C.GL_UNPACK_ROW_LENGTH, 0);
        RenderSystem.pixelStore(GL30C.GL_UNPACK_SKIP_ROWS, 0);
        RenderSystem.pixelStore(GL30C.GL_UNPACK_SKIP_PIXELS, 0);
        RenderSystem.pixelStore(GL30C.GL_UNPACK_ALIGNMENT, FogMap.BYTES);
        GlStateManager._texSubImage2D(GL30C.GL_TEXTURE_2D, 0, 0, 0, side, side, GL30C.GL_RGBA, GL30C.GL_UNSIGNED_BYTE,
                MemoryUtil.memAddress(bytes));
    }
    *///?}

    /**
     * Random numbers for the shader's noise. A pixel has one in red, and in green that of the same place one level higher, so that a
     * single look at the picture blends eight of them.
     */
    private static ByteBuffer randomNumbers() {
        ByteBuffer bytes = BufferUtils.createByteBuffer(FogMap.BYTES * DRIFTS * DRIFTS);
        for (int i = 0; i < DRIFTS * DRIFTS; i++) {
            int x = i % DRIFTS;
            int z = i / DRIFTS;
            bytes.put(random(x, z)).put(random((x + LEVEL_X) % DRIFTS, (z + LEVEL_Z) % DRIFTS)).put((byte) 0).put((byte) -1);
        }
        return bytes.flip();
    }

    /** One without any pattern that shows. */
    private static byte random(int x, int z) {
        double one = Mth.frac(x * 0.1031);
        double other = Mth.frac(z * 0.1030);
        double both = one * (other + 33.33) + other * 33.33;
        return (byte) Math.round(255 * Mth.frac((one + other + 2 * both) * both));
    }
}
