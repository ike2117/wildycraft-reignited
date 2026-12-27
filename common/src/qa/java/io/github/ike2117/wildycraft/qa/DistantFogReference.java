package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.DistantFogPass;
//? if >=26.1 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderSource;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
//?} else {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
*///?}

/**
 * The distant fog as if no pixel of the half picture ever fitted, so that the shader works it out for every pixel of the screen. The mod
 * itself cannot do so. This changes the text of its shader, and puts the result in the place of the shader. Only for the client thread.
 */
final class DistantFogReference implements AutoCloseable {
    private static final String FITS_NOT = "if (weights <= 0.0 ||";
    /** The weights never add up to that much. With a plain "true", the graphics driver would leave out the half picture and warn. */
    private static final String NEVER_FITS = "if (weights <= 100.0 ||";
    private static final String NAME = "distant_fog_reference";

    private static String changed(String text) {
        QaContext.check(text.contains(FITS_NOT), "the shader of the distant fog no longer has \"" + FITS_NOT + "\"");
        return text.replace(FITS_NOT, NEVER_FITS);
    }

    //? if >=26.1 {
    private final Map<Object, Object> compiled;
    private final Object own;

    @SuppressWarnings("unchecked")
    DistantFogReference(Minecraft mc) throws ReflectiveOperationException {
        GpuDevice device = RenderSystem.getDevice();
        ShaderSource source = (id, type) -> source(mc, id, type);
        CompiledRenderPipeline reference = device.precompilePipeline(pipeline(), source);
        QaContext.check(reference.isValid(), "the reference for the distant fog does not compile");
        compiled = (Map<Object, Object>) QaReflect.get(QaReflect.get(device, "backend"), "pipelineCache");
        own = compiled.put(DistantFogPass.PIPELINE, reference);
        QaContext.check(own != null, "the distant fog has not been drawn yet");
    }

    private static RenderPipeline pipeline() {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(WildycraftMod.id("pipeline/" + NAME))
                .withVertexShader(DistantFogPass.PIPELINE.getVertexShader())
                .withFragmentShader(WildycraftMod.id("core/" + NAME))
                .withUniform("Numbers", UniformType.UNIFORM_BUFFER)
                .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), ColorTargetState.WRITE_COLOR))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        DistantFogPass.PIPELINE.getSamplers().forEach(builder::withSampler);
        return builder.build();
    }

    private static String source(Minecraft mc, Identifier id, ShaderType type) {
        if (!id.getPath().endsWith(NAME)) {
            return mc.getShaderManager().getShader(id, type);
        }
        return changed(mc.getShaderManager().getShader(DistantFogPass.PIPELINE.getFragmentShader(), type));
    }

    @Override
    public void close() {
        compiled.put(DistantFogPass.PIPELINE, own);
    }
    //?} else {
    /*private final ShaderInstance own;
    private final ShaderInstance reference;

    DistantFogReference(Minecraft mc) throws IOException, ReflectiveOperationException {
        own = (ShaderInstance) QaReflect.get(DistantFog.INSTANCE.pass(), "shader");
        QaContext.check(own != null, "the distant fog has no shader");
        // Forge and NeoForge read the name as one of a mod.
        reference = new ShaderInstance(id -> resource(mc, id), WildycraftMod.id(NAME).toString(), DefaultVertexFormat.POSITION);
        DistantFog.INSTANCE.pass().use(reference);
    }

    private static Optional<Resource> resource(Minecraft mc, ResourceLocation id) {
        String path = id.getPath();
        String real = path.replace(NAME, DistantFogPass.SHADER.getPath());
        Optional<Resource> found = mc.getResourceManager().getResource(id.withPath(real));
        if (path.endsWith("distant_fog_screen.glsl")) {
            return found.map(resource -> text(resource, changed(read(resource))));
        }
        if (path.endsWith(NAME + ".json")) {
            // The game keeps the parts of shaders by their names, and would take the mod's own again.
            String fragment = "\"fragment\": \"" + DistantFogPass.SHADER;
            return found.map(resource -> text(resource, read(resource).replace(fragment, "\"fragment\": \"" + WildycraftMod.id(NAME))));
        }
        return found;
    }

    private static Resource text(Resource like, String text) {
        return new Resource(like.source(), () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    private static String read(Resource resource) {
        try (InputStream in = resource.open()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    @Override
    public void close() {
        DistantFog.INSTANCE.pass().use(own);
        reference.close();
    }
    *///?}
}
