package io.github.ike2117.wildycraft.client.teleport;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
//? if >=26.1 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * How each layer of a {@link HomeCanvas} is drawn: like the eyes of a spider, which glow and fade in fog, but with alpha all the
 * way down to nothing. The game's own types for glowing things leave out everything below a tenth.
 */
//? if >=26.1 {
public final class HomeRenderTypes {
//?} else {
/*public final class HomeRenderTypes extends RenderType {
*///?}
    private static final int BUFFER = 1536;
    //? if >=26.1 {
    /** Over what is behind it. */
    public static final RenderPipeline OVER = pipeline("home_teleport_over", BlendFunction.TRANSLUCENT);
    /** Added to what is behind it. */
    public static final RenderPipeline LIGHT = pipeline("home_teleport_light", BlendFunction.LIGHTNING);
    private static final Identifier SOFT = WildycraftMod.id("textures/entity/home_teleport/soft.png");
    private static final Identifier PIXEL = WildycraftMod.id("textures/entity/home_teleport/pixel.png");
    private static final Identifier ALTAR_STAR = WildycraftMod.id("textures/entity/altar_star.png");
    private static final RenderType PROPS = RenderTypes.entityCutout(WildycraftMod.id("textures/entity/home_teleport/props.png"));
    //?} else {
    /*private static final ResourceLocation SOFT = WildycraftMod.id("textures/entity/home_teleport/soft.png");
    private static final ResourceLocation PIXEL = WildycraftMod.id("textures/entity/home_teleport/pixel.png");
    private static final ResourceLocation ALTAR_STAR = WildycraftMod.id("textures/entity/altar_star.png");
    private static final RenderType PROPS = RenderType.entityCutout(WildycraftMod.id("textures/entity/home_teleport/props.png"));
    *///?}
    private static final RenderType INK = type("ink", SOFT, false);
    private static final RenderType PAINT = type("paint", PIXEL, false);
    private static final RenderType RUNE = type("rune", PIXEL, true);
    private static final RenderType ART = type("art", ALTAR_STAR, false);
    private static final RenderType GLOW = type("glow", SOFT, true);
    /** The game's own types, for shader packs, which do not know other pipelines. */
    //? if >=26.1 {
    private static final RenderType KNOWN_SOFT = RenderTypes.entityTranslucentEmissive(SOFT, false);
    private static final RenderType KNOWN_PIXEL = RenderTypes.entityTranslucentEmissive(PIXEL, false);
    private static final RenderType KNOWN_ART = RenderTypes.entityTranslucentEmissive(ALTAR_STAR, false);
    //?}

    //? if >=26.1 {
    private HomeRenderTypes() {
    }

    private static RenderPipeline pipeline(String name, BlendFunction blend) {
        return RenderPipeline.builder(RenderPipelines.ENTITY_EMISSIVE_SNIPPET)
                .withLocation(WildycraftMod.id("pipeline/" + name))
                .withShaderDefine("NO_OVERLAY")
                .withShaderDefine("NO_CARDINAL_LIGHTING")
                .withColorTargetState(new ColorTargetState(blend))
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                .withCull(false)
                .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
                .build();
    }

    private static RenderType type(String name, Identifier texture, boolean light) {
        return RenderType.create("wildycraft_home_teleport_" + name,
                RenderSetup.builder(light ? LIGHT : OVER).withTexture("Sampler0", texture).bufferSize(BUFFER).createRenderSetup());
    }
    //?} else {
    /*private HomeRenderTypes(String name, Runnable setUp, Runnable clear) {
        super(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, BUFFER, false, false, setUp, clear);
    }

    private static RenderType type(String name, ResourceLocation texture, boolean light) {
        return create("wildycraft_home_teleport_" + name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, BUFFER, false, false,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_EYES_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(light ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }
    *///?}

    public static RenderType of(Layer layer, boolean shaderPack) {
        //? if >=26.1 {
        if (shaderPack && layer == Layer.ART) {
            return KNOWN_ART;
        }
        if (shaderPack && layer != Layer.PROPS) {
            return layer == Layer.INK || layer == Layer.GLOW ? KNOWN_SOFT : KNOWN_PIXEL;
        }
        //?}
        return switch (layer) {
            case PROPS -> PROPS;
            case INK -> INK;
            case PAINT -> PAINT;
            case RUNE -> RUNE;
            case ART -> ART;
            case GLOW -> GLOW;
        };
    }
}
