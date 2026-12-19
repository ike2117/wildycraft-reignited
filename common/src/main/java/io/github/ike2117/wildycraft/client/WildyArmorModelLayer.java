package io.github.ike2117.wildycraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
//? if >=26.1 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * 1.7.10 {@code Headwear} and {@code MysticArmor} {@code getArmorModel}: draws the Top Hat, Earmuffs, Nosepeg, Moonclan
 * Hat and Mystic robes with their own models on players. Their flat armor layers are transparent, so only these show.
 */
//? if >=26.1 {
public class WildyArmorModelLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static Identifier texture(String name) {
        return WildycraftMod.id("textures/entity/armor_model/" + name + ".png");
    }
    private static final Identifier TOP_HAT = texture("top_hat");
    private static final Identifier EARMUFFS = texture("earmuffs");
    private static final Identifier NOSEPEG = texture("nosepeg");
    private static final Identifier SUN_HAT = texture("sun_hat");
    private static final Identifier DARK_MYSTIC = texture("dark_mystic");
    private static final Identifier DARK_MYSTIC_BOOTS = texture("dark_mystic_boots");
    private static final Identifier LIGHT_MYSTIC = texture("light_mystic");
//?} else {
/*public class WildyArmorModelLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static ResourceLocation texture(String name) {
        return WildycraftMod.id("textures/entity/armor_model/" + name + ".png");
    }
    private static final ResourceLocation TOP_HAT = texture("top_hat");
    private static final ResourceLocation EARMUFFS = texture("earmuffs");
    private static final ResourceLocation NOSEPEG = texture("nosepeg");
    private static final ResourceLocation SUN_HAT = texture("sun_hat");
    private static final ResourceLocation DARK_MYSTIC = texture("dark_mystic");
    private static final ResourceLocation DARK_MYSTIC_BOOTS = texture("dark_mystic_boots");
    private static final ResourceLocation LIGHT_MYSTIC = texture("light_mystic");
*///?}
    private final ArmorModels models = new ArmorModels();

    //? if >=26.1 {
    public WildyArmorModelLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        if (state.isInvisible || Minecraft.getInstance().level == null
                || !(Minecraft.getInstance().level.getEntity(state.id) instanceof Player player)) {
            return;
        }
        draw(player, poseStack, (part, texture) -> collector.submitModelPart(part, poseStack,
                RenderTypes.entityCutout(texture), light, OverlayTexture.NO_OVERLAY, null));
    }

    private interface PartDrawer {
        void draw(ModelPart part, Identifier texture);
    }
    //?} else {
    /*public WildyArmorModelLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
                       float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        draw(player, poseStack, (part, texture) -> part.render(poseStack,
                buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY));
    }

    private interface PartDrawer {
        void draw(ModelPart part, ResourceLocation texture);
    }
    *///?}

    private void draw(Player player, PoseStack poseStack, PartDrawer drawer) {
        var model = getParentModel();
        Item head = player.getItemBySlot(EquipmentSlot.HEAD).getItem();
        if (head == ModItems.TOP_HAT.get()) {
            drawOn(model.head, this.models.topHat, TOP_HAT, poseStack, drawer);
        } else if (head == ModItems.EARMUFFS.get()) {
            drawOn(model.head, this.models.earmuffs, EARMUFFS, poseStack, drawer);
        } else if (head == ModItems.NOSEPEG.get()) {
            drawOn(model.head, this.models.nosepeg, NOSEPEG, poseStack, drawer);
        } else if (head == ModItems.MOONCLAN_HAT.get()) {
            drawOn(model.head, this.models.sunHat, SUN_HAT, poseStack, drawer);
        } else if (head == ModItems.DARK_MYSTIC_HAT.get()) {
            drawOn(model.head, this.models.mysticHead, DARK_MYSTIC, poseStack, drawer);
        } else if (head == ModItems.LIGHT_MYSTIC_HAT.get()) {
            drawOn(model.head, this.models.mysticHead, LIGHT_MYSTIC, poseStack, drawer);
        }

        Item chest = player.getItemBySlot(EquipmentSlot.CHEST).getItem();
        var chestTexture = chest == ModItems.DARK_MYSTIC_ROBE_TOP.get() ? DARK_MYSTIC
                : chest == ModItems.LIGHT_MYSTIC_ROBE_TOP.get() ? LIGHT_MYSTIC : null;
        if (chestTexture != null) {
            drawOn(model.body, this.models.mysticBody, chestTexture, poseStack, drawer);
            drawOn(model.rightArm, this.models.mysticRightArm, chestTexture, poseStack, drawer);
            drawOn(model.leftArm, this.models.mysticLeftArm, chestTexture, poseStack, drawer);
        }

        // 1.7.10 drew the boots and robe bottom with the same leg model, boots first.
        Item feet = player.getItemBySlot(EquipmentSlot.FEET).getItem();
        drawLegs(feet == ModItems.DARK_MYSTIC_BOOTS.get() ? DARK_MYSTIC_BOOTS
                : feet == ModItems.LIGHT_MYSTIC_BOOTS.get() ? LIGHT_MYSTIC : null, poseStack, drawer);
        Item legs = player.getItemBySlot(EquipmentSlot.LEGS).getItem();
        drawLegs(legs == ModItems.DARK_MYSTIC_ROBE_BOTTOM.get() ? DARK_MYSTIC
                : legs == ModItems.LIGHT_MYSTIC_ROBE_BOTTOM.get() ? LIGHT_MYSTIC : null, poseStack, drawer);
    }

    //? if >=26.1 {
    private void drawLegs(Identifier texture, PoseStack poseStack, PartDrawer drawer) {
    //?} else {
    /*private void drawLegs(ResourceLocation texture, PoseStack poseStack, PartDrawer drawer) {
    *///?}
        if (texture != null) {
            drawOn(getParentModel().rightLeg, this.models.mysticRightLeg, texture, poseStack, drawer);
            drawOn(getParentModel().leftLeg, this.models.mysticLeftLeg, texture, poseStack, drawer);
        }
    }

    //? if >=26.1 {
    private void drawOn(ModelPart bodyPart, ModelPart armor, Identifier texture, PoseStack poseStack, PartDrawer drawer) {
    //?} else {
    /*private void drawOn(ModelPart bodyPart, ModelPart armor, ResourceLocation texture, PoseStack poseStack,
                        PartDrawer drawer) {
    *///?}
        poseStack.pushPose();
        //? if >=26.1 {
        getParentModel().root().translateAndRotate(poseStack);
        //?}
        bodyPart.translateAndRotate(poseStack);
        drawer.draw(armor, texture);
        poseStack.popPose();
    }
}
