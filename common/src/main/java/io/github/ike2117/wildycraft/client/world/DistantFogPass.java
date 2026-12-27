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
 * The part of {@link DistantFog} that the graphics card does. One shader reads the depth, the map and a picture of random numbers for the
 * drifts, and works out the fog of every second pixel of every second row, into a picture of its own. Another one draws the fog from there
 * over the screen, and works it out itself for the pixels that none in the picture fits, such as those of thin leaves.
 */
public final class DistantFogPass {
    /** The name of the numbers as a whole. On older versions it is the one that they have in the shader. */
    private static final String NUMBERS = "Numbers";
    private static final String DEPTH = "DepthSampler";
    private static final String LAND = "LandSampler";
    private static final String GROUND = "GroundSampler";
    private static final String DRIFT = "DriftSampler";
    private static final String HALF = "HalfSampler";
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
    /** Into the picture of every second pixel. */
    public static final RenderPipeline HALF_PIPELINE = pipeline("distant_fog_half")
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build();
    /** From there over the screen. */
    public static final RenderPipeline PIPELINE = pipeline("distant_fog")
            .withSampler(HALF)
            .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), COLOURS))
            .build();

    @Nullable
    private Pictures pictures;

    private static RenderPipeline.Builder pipeline(String name) {
        return RenderPipeline.builder()
                .withLocation(WildycraftMod.id("pipeline/" + name))
                .withVertexShader("core/screenquad")
                .withFragmentShader(WildycraftMod.id("core/" + name))
                .withSampler(DEPTH)
                .withSampler(LAND)
                .withSampler(GROUND)
                .withSampler(DRIFT)
                .withUniform(NUMBERS, UniformType.UNIFORM_BUFFER)
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
    }

    /** The fog of every second pixel of every second row of a screen. */
    private record Half(GpuTexture fog, GpuTextureView view, int width, int height) {
        static Half create(int width, int height) {
            GpuDevice device = RenderSystem.getDevice();
            int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING;
            GpuTexture fog = device.createTexture("Half of the distant fog", usage, TextureFormat.RGBA8, width, height, 1, 1);
            return new Half(fog, device.createTextureView(fog), width, height);
        }

        void close() {
            view.close();
            fog.close();
        }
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

    /** Draws the fog over a screen, and returns whether it could. */
    boolean draw(FogMap map, float[] numbers, RenderTarget screen) {
        if (screen.getColorTextureView() == null || screen.getDepthTextureView() == null) {
            return false;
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
        Half small = half(screen.width, screen.height);
        run(encoder, HALF_PIPELINE, small.view, screen.getDepthTextureView(), pictures, null);
        run(encoder, PIPELINE, screen.getColorTextureView(), screen.getDepthTextureView(), pictures, small.view);
        pictures.uniforms.rotate();
        return true;
    }

    private static void run(CommandEncoder encoder, RenderPipeline pipeline, GpuTextureView to, GpuTextureView depth, Pictures pictures,
                            @Nullable GpuTextureView halfFog) {
        try (RenderPass pass = encoder.createRenderPass(LABEL, to, OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            pass.bindTexture(DEPTH, depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.bindTexture(LAND, pictures.landsView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.bindTexture(GROUND, pictures.groundView, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            pass.bindTexture(DRIFT, pictures.drifts, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
            if (halfFog != null) {
                pass.bindTexture(HALF, halfFog, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            }
            pass.setUniform(NUMBERS, pictures.uniforms.currentBuffer());
            pass.draw(0, 3);
        }
    }

    private static void write(CommandEncoder encoder, GpuTexture texture, ByteBuffer bytes) {
        encoder.writeToTexture(texture, bytes, NativeImage.Format.RGBA, 0, 0, 0, 0, FogMap.SIDE, FogMap.SIDE);
    }
    //?} else {
    /*/^* From the picture of every second pixel over the screen, and into that picture. ^/
    public static final ResourceLocation SHADER = WildycraftMod.id("distant_fog");
    public static final ResourceLocation HALF_SHADER = WildycraftMod.id("distant_fog_half");

    @Nullable
    private ShaderInstance shader;
    @Nullable
    private ShaderInstance halfShader;
    @Nullable
    private Pictures pictures;

    /^* The fog of every second pixel of every second row of a screen. ^/
    private record Half(Integer fog, int width, int height) {
        static Half create(int width, int height) {
            int id = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(id, width, height);
            RenderSystem.texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MIN_FILTER, GL30C.GL_NEAREST);
            RenderSystem.texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MAG_FILTER, GL30C.GL_NEAREST);
            return new Half(id, width, height);
        }

        void close() {
            TextureUtil.releaseTextureId(fog);
        }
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

    /^* Forgets the shaders, which the game closes before it loads them again. Without both of them there is no fog. ^/
    public void forget() {
        shader = null;
        halfShader = null;
    }

    /^* Takes a shader, which the events of the loaders load. ^/
    public void use(ShaderInstance loaded) {
        shader = checked(loaded);
    }

    public void useHalf(ShaderInstance loaded) {
        halfShader = checked(loaded);
    }

    /^* A resource pack made for another version of the mod may have a shader with other numbers. To fill those would crash the game. ^/
    @Nullable
    private static ShaderInstance checked(ShaderInstance loaded) {
        Uniform numbers = loaded.getUniform(NUMBERS);
        if (numbers != null && numbers.getType() == Uniform.UT_FLOAT1 && numbers.getCount() == DistantFog.NUMBERS) {
            return loaded;
        }
        WildycraftMod.LOGGER.error("The shader {} is not one for this version of the mod. There is no distant fog.", loaded.getName());
        return null;
    }

    /^* Draws the fog over a screen, and returns whether it could. ^/
    boolean draw(FogMap map, float[] numbers, RenderTarget screen) {
        if (shader == null || halfShader == null) {
            return false;
        }
        if (pictures == null) {
            pictures = Pictures.create();
        }
        if (map.copy(pictures.landBytes, pictures.groundBytes)) {
            write(pictures.lands, FogMap.SIDE, pictures.landBytes);
            write(pictures.ground, FogMap.SIDE, pictures.groundBytes);
        }
        try {
            both(shader, halfShader, pictures, numbers, screen);
        } finally {
            restore(pictures, screen);
        }
        return true;
    }

    private void both(ShaderInstance shader, ShaderInstance halfShader, Pictures pictures, float[] numbers, RenderTarget screen) {
        Half small = half(screen.width, screen.height);
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, pictures.frame);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.viewport(0, 0, small.width, small.height);
        run(halfShader, numbers, small.fog, screen.getDepthTextureId(), pictures);
        RenderSystem.viewport(0, 0, screen.width, screen.height);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.colorMask(true, true, true, false);
        shader.setSampler(HALF, small.fog);
        run(shader, numbers, screen.getColorTextureId(), screen.getDepthTextureId(), pictures);
    }

    /^* Leaves everything as the game expects it after the world. The game may delete the screen's picture, which must not live on here. ^/
    private static void restore(Pictures pictures, RenderTarget screen) {
        VertexBuffer.unbind();
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, pictures.frame);
        GlStateManager._glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL30C.GL_TEXTURE_2D, 0, 0);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        screen.bindWrite(true);
    }

    private static void run(ShaderInstance shader, float[] numbers, int to, int depth, Pictures pictures) {
        // Each time, as the frame buffer has two pictures in turn, and both are others after the size of the screen has changed.
        GlStateManager._glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL30C.GL_TEXTURE_2D, to, 0);
        shader.safeGetUniform(NUMBERS).set(numbers);
        shader.setSampler(DEPTH, depth);
        shader.setSampler(LAND, pictures.lands);
        shader.setSampler(GROUND, pictures.ground);
        shader.setSampler(DRIFT, pictures.drifts);
        pictures.square.bind();
        pictures.square.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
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

    @Nullable
    private Half half;

    DistantFogPass() {
    }

    /** The picture for every second pixel of a screen, another one than before if the screen has changed its size. */
    private Half half(int screenWidth, int screenHeight) {
        int width = Math.max(1, Mth.positiveCeilDiv(screenWidth, 2));
        int height = Math.max(1, Mth.positiveCeilDiv(screenHeight, 2));
        if (half != null && (half.width != width || half.height != height)) {
            release();
        }
        if (half == null) {
            half = Half.create(width, height);
        }
        return half;
    }

    /** Gives back what depends on the size of the screen, while no fog is to be drawn for a while. Only for the render thread. */
    void release() {
        if (half != null) {
            half.close();
            half = null;
        }
    }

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
