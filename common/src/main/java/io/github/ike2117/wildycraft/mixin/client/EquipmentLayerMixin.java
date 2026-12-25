package io.github.ike2117.wildycraft.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.equipment.RelicModels;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * This layer runs with the posed parent even for empty hands. Its arm helper scopes exactly one held stack.
 *
 * <p>The plates are made for the proportions of an adult. Babies and small armor stands wear the flat armor alone, which
 * is complete without them. Their whips are half the size. Before 26.1 this layer has already applied that when it gets to
 * the arms, and from then on the arms of small armor stands are scaled. But other babies have models of their own there,
 * for which this layer too makes a difference when it places an item.
 */
@Mixin(ItemInHandLayer.class)
abstract class EquipmentLayerMixin {
    @Unique
    private final RelicModels wildycraft$models = new RelicModels();

    //? if >=26.1 {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V", at = @At("HEAD"))
    private void wildycraft$plates(PoseStack stack, SubmitNodeCollector out, int light, ArmedEntityRenderState state,
            float yaw, float pitch, CallbackInfo ci) {
        if (!state.isBaby && state instanceof HumanoidRenderState h
                && ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model) {
            wildycraft$models.armor(model, h.headEquipment, h.chestEquipment, h.legsEquipment, h.feetEquipment, stack, out, light);
        }
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void wildycraft$lash(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack held, HumanoidArm arm,
            PoseStack stack, SubmitNodeCollector out, int light, CallbackInfo ci) {
        float swing = state.attackArm == arm ? state.attackTime : 0;
        float age = state.ageInTicks;
        boolean shortArms = state.isBaby && state.entityType != EntityType.ARMOR_STAND;
    //?} else {
    /*/^* The age this frame, which the arm helper does not get. ^/
    @Unique
    private float wildycraft$age;

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"))
    private void wildycraft$plates(PoseStack stack, MultiBufferSource out, int light, LivingEntity entity,
            float move, float amount, float partial, float age, float yaw, float pitch, CallbackInfo ci) {
        wildycraft$age = age;
        if (((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model && !model.young) {
            wildycraft$models.armor(model, entity.getItemBySlot(EquipmentSlot.HEAD), entity.getItemBySlot(EquipmentSlot.CHEST),
                    entity.getItemBySlot(EquipmentSlot.LEGS), entity.getItemBySlot(EquipmentSlot.FEET), stack, out, light);
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void wildycraft$lash(LivingEntity entity, ItemStack held, ItemDisplayContext context, HumanoidArm arm,
            PoseStack stack, MultiBufferSource out, int light, CallbackInfo ci) {
        boolean main = entity.swingingArm != net.minecraft.world.InteractionHand.OFF_HAND;
        float swing = (arm == entity.getMainArm()) == main ? ((RenderLayer<?, ?>) (Object) this).getParentModel().attackTime : 0;
        float age = wildycraft$age;
        boolean shortArms = false;
    *///?}
        if (RelicModels.whip(held) && ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model) {
            wildycraft$models.hand(model, held, arm, swing, age, shortArms, stack, out, light);
            ci.cancel();
        }
    }
}
