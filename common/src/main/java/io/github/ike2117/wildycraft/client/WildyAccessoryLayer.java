package io.github.ike2117.wildycraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.item.WildyAmuletItem;
import io.github.ike2117.wildycraft.item.WildyGlovesItem;
import io.github.ike2117.wildycraft.item.WildyShieldItem;
import io.github.ike2117.wildycraft.player.WildyExtendedInventory;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * 1.7.10 {@code RSRenderEvent}: draws a player's worn amulet on the chest, square shield on the left arm, and gloves on
 * both hands or bracelet on the right wrist, from the Runescape inventory the server sent. Other items in the off-hand
 * slot, such as a dual-wielded sword, are not drawn.
 */
//? if >=26.1 {
public class WildyAccessoryLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Map<Item, Identifier> TEXTURES = new HashMap<>();
//?} else {
/*public class WildyAccessoryLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final Map<Item, ResourceLocation> TEXTURES = new HashMap<>();
*///?}
    private final AccessoryModels models = new AccessoryModels();

    //? if >=26.1 {
    public WildyAccessoryLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        if (state.isInvisible || Minecraft.getInstance().level == null
                || !(Minecraft.getInstance().level.getEntity(state.id) instanceof Player player)) {
            return;
        }
        draw(player, poseStack, (part, stack) -> collector.submitModelPart(part, poseStack,
                RenderTypes.entityCutout(texture(stack)), light, OverlayTexture.NO_OVERLAY, null));
    }
    //?} else {
    /*public WildyAccessoryLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
                       float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        draw(player, poseStack, (part, stack) -> part.render(poseStack,
                buffers.getBuffer(RenderType.entityCutoutNoCull(texture(stack))), light, OverlayTexture.NO_OVERLAY));
    }
    *///?}

    private interface PartDrawer {
        void draw(ModelPart part, ItemStack stack);
    }

    private void draw(Player player, PoseStack poseStack, PartDrawer drawer) {
        WildyPlayerState state = WildyPlayerState.of(player);
        var model = getParentModel();
        ItemStack amulet = state.item(WildyExtendedInventory.SLOT_AMULET);
        if (amulet.getItem() instanceof WildyAmuletItem) {
            drawOn(model.body, models.amulet, amulet, poseStack, drawer);
        }
        ItemStack shield = state.item(WildyExtendedInventory.SLOT_SHIELD);
        if (shield.getItem() instanceof WildyShieldItem) {
            drawOn(model.leftArm, models.shield, shield, poseStack, drawer);
        }
        ItemStack gloves = state.item(WildyExtendedInventory.SLOT_GLOVES);
        if (gloves.getItem() instanceof WildyGlovesItem item) {
            if (item.isBracelet()) {
                drawOn(model.rightArm, models.bracelet, gloves, poseStack, drawer);
            } else {
                drawOn(model.leftArm, models.leftGlove, gloves, poseStack, drawer);
                drawOn(model.rightArm, models.rightGlove, gloves, poseStack, drawer);
            }
        }
    }

    private void drawOn(ModelPart bodyPart, ModelPart accessory, ItemStack stack, PoseStack poseStack, PartDrawer drawer) {
        poseStack.pushPose();
        //? if >=26.1 {
        getParentModel().root().translateAndRotate(poseStack);
        //?}
        bodyPart.translateAndRotate(poseStack);
        drawer.draw(accessory, stack);
        poseStack.popPose();
    }

    /** {@code textures/entity/accessory/<item>.png}, the 1.7.10 {@code <item>Model.png}. */
    //? if >=26.1 {
    private static Identifier texture(ItemStack stack) {
    //?} else {
    /*private static ResourceLocation texture(ItemStack stack) {
    *///?}
        return TEXTURES.computeIfAbsent(stack.getItem(), item ->
                WildycraftMod.id("textures/entity/accessory/" + BuiltInRegistries.ITEM.getKey(item).getPath() + ".png"));
    }
}
