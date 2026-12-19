package io.github.ike2117.wildycraft.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Mob;
//? if >=26.1 {
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * Renders a ported 1.7.10 mob with a {@link WildyMobModel}: a texture chosen per mob, a shadow, a uniform scale, an
 * optional translucent pass, and a state extractor that copies mob-specific animation values into the
 * {@link MobAnimState} the model poses from.
 */
//? if >=26.1 {
public class WildyMobRenderer<T extends Mob> extends MobRenderer<T, WildyMobRenderState, WildyMobModel> {
//?} else {
/*public class WildyMobRenderer<T extends Mob> extends MobRenderer<T, EntityModel<T>> {
*///?}
    private static final Map<String, Object> TEXTURES = new ConcurrentHashMap<>();
    private static final BiConsumer<Mob, MobAnimState> NO_EXTRA_STATE = (mob, anim) -> {
    };

    private final Function<? super T, String> texture;
    private final float scale;
    private final BiConsumer<? super T, MobAnimState> stateExtractor;
    private final boolean translucent;

    public WildyMobRenderer(EntityRendererProvider.Context context, WildyMobModel model,
                            Function<? super T, String> texture, float shadowRadius) {
        this(context, model, texture, shadowRadius, 1.0F, NO_EXTRA_STATE, false);
    }

    public WildyMobRenderer(EntityRendererProvider.Context context, WildyMobModel model,
                            Function<? super T, String> texture, float shadowRadius, float scale,
                            BiConsumer<? super T, MobAnimState> stateExtractor, boolean translucent) {
        super(context, cast(model), shadowRadius);
        this.texture = texture;
        this.scale = scale;
        this.stateExtractor = stateExtractor;
        this.translucent = translucent;
    }

    /** A fixed texture path under {@code assets/wildycraft/}, for {@code texture}. */
    public static <T> Function<T, String> fixed(String path) {
        return mob -> path;
    }

    /** Fills {@code anim} for this frame: the shared values, then the mob's own. */
    protected void extract(T mob, MobAnimState anim, float partialTick) {
        anim.attackAnim = mob.getAttackAnim(partialTick);
        anim.isBaby = mob.isBaby();
        this.stateExtractor.accept(mob, anim);
    }

    //? if >=26.1 {
    private static WildyMobModel cast(WildyMobModel model) {
        return model;
    }

    private static Identifier textureId(String path) {
        return (Identifier) TEXTURES.computeIfAbsent(path, WildycraftMod::id);
    }

    @Override
    public WildyMobRenderState createRenderState() {
        return new WildyMobRenderState();
    }

    @Override
    public void extractRenderState(T mob, WildyMobRenderState state, float partialTick) {
        super.extractRenderState(mob, state, partialTick);
        MobAnimState anim = state.anim;
        anim.reset();
        anim.limbSwing = state.walkAnimationPos;
        anim.limbSwingAmount = state.walkAnimationSpeed;
        anim.ageInTicks = state.ageInTicks;
        anim.netHeadYaw = state.yRot;
        anim.headPitch = state.xRot;
        extract(mob, anim, partialTick);
        state.texture = textureId(this.texture.apply(mob));
        state.scale = this.scale * anim.scale;
        state.translucent = this.translucent;
    }

    @Override
    public Identifier getTextureLocation(WildyMobRenderState state) {
        return state.texture;
    }

    @Override
    protected void scale(WildyMobRenderState state, PoseStack poseStack) {
        poseStack.scale(state.scale, state.scale, state.scale);
    }

    @Override
    protected RenderType getRenderType(WildyMobRenderState state, boolean bodyVisible, boolean translucent,
                                       boolean glowing) {
        if (state.translucent && bodyVisible) {
            return RenderTypes.entityTranslucent(state.texture);
        }
        return super.getRenderType(state, bodyVisible, translucent, glowing);
    }
    //?} else {
    /*// MobRenderer wants an EntityModel<T>; WildyMobModel is an EntityModel<Mob> and T is a Mob, so the erased
    // calls are the same.
    @SuppressWarnings("unchecked")
    private static <T extends Mob> EntityModel<T> cast(WildyMobModel model) {
        return (EntityModel<T>) (EntityModel<?>) model;
    }

    @SuppressWarnings("removal")
    private static ResourceLocation textureId(String path) {
        return (ResourceLocation) TEXTURES.computeIfAbsent(path, WildycraftMod::id);
    }

    @Override
    public void render(T mob, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        MobAnimState anim = ((WildyMobModel) (Object) this.model).anim;
        anim.reset();
        extract(mob, anim, partialTick);
        super.render(mob, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return textureId(this.texture.apply(mob));
    }

    @Override
    protected void scale(T mob, PoseStack poseStack, float partialTick) {
        float scale = this.scale * ((WildyMobModel) (Object) this.model).anim.scale;
        poseStack.scale(scale, scale, scale);
    }

    @Override
    protected RenderType getRenderType(T mob, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (this.translucent && bodyVisible) {
            return RenderType.entityTranslucent(getTextureLocation(mob));
        }
        return super.getRenderType(mob, bodyVisible, translucent, glowing);
    }
    *///?}
}
