package io.github.ike2117.wildycraft.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.Mob;
//? if >=26.1 {
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * Renders a ported 1.7.10 {@code ModelBiped} mob: the biped model on the 64x64 skin layout of 1.7.10, held items,
 * and worn armor, on every Minecraft version.
 */
//? if >=26.1 {
public class WildyHumanoidMobRenderer<T extends Mob>
        extends HumanoidMobRenderer<T, WildyHumanoidMobRenderer.State, HumanoidModel<WildyHumanoidMobRenderer.State>> {
//?} else {
/*public class WildyHumanoidMobRenderer<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
*///?}
    private final Function<? super T, String> texture;
    private final float scale;

    public WildyHumanoidMobRenderer(EntityRendererProvider.Context context, Function<? super T, String> texture,
                                    float shadowRadius) {
        this(context, texture, shadowRadius, 1.0F);
    }

    public WildyHumanoidMobRenderer(EntityRendererProvider.Context context, Function<? super T, String> texture,
                                    float shadowRadius, float scale) {
        super(context, new HumanoidModel<>(legacyBiped()), shadowRadius);
        this.texture = texture;
        this.scale = scale;
        //? if >=26.1 {
        this.addLayer(new HumanoidArmorLayer<>(this,
                ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new HumanoidModel<State>(part)),
                context.getEquipmentRenderer()));
        //?} else {
        /*this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
        *///?}
    }

    /** The 1.7.10 {@code ModelBiped} boxes on a 64x32 texture. */
    private static ModelPart legacyBiped() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64).bakeRoot();
    }

    //? if >=26.1 {
    /** A humanoid render state with the chosen texture and scale. */
    public static class State extends HumanoidRenderState {
        public Identifier texture;
        public float scale = 1.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T mob, State state, float partialTick) {
        super.extractRenderState(mob, state, partialTick);
        state.texture = WildycraftMod.id(this.texture.apply(mob));
        state.scale = this.scale;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.texture;
    }

    @Override
    protected void scale(State state, PoseStack poseStack) {
        poseStack.scale(state.scale, state.scale, state.scale);
    }
    //?} else {
    /*@Override
    public ResourceLocation getTextureLocation(T mob) {
        return WildycraftMod.id(this.texture.apply(mob));
    }

    @Override
    protected void scale(T mob, PoseStack poseStack, float partialTick) {
        poseStack.scale(this.scale, this.scale, this.scale);
    }
    *///?}
}
