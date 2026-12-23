package io.github.ike2117.wildycraft.mixin.client;

//? if >=26.1 {
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheRenderState;
import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.client.prayer.AltarRenderState;
import io.github.ike2117.wildycraft.client.prayer.OverheadRenderState;
import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Altar gestures and overhead prayer icons for players. Neither Architectury nor Fabric has a player render-state hook, so this adds
 * two TAIL injections. Invariant (26.1.2): {@code AvatarRenderer#extractRenderState(Avatar, AvatarRenderState, float)}
 * fills the state once per frame, and {@code submitNameDisplay(AvatarRenderState, ...)} is called from
 * {@code EntityRenderer#submit} with the pose stack at the entity's feet, after the body has been submitted.
 */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;"
            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void wildycraft$extractOverhead(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
        ((OverheadRenderState) state).wildycraft$setOverhead(OverheadRenderer.overheadOf(entity));
        AltarAnimations.INSTANCE.sample(entity, partialTicks, ((AltarRenderState) state).wildycraft$altarPose());
        ScytheAnimations.INSTANCE.sample(entity, partialTicks, ((ScytheRenderState) state).wildycraft$scythePose());
        // ItemInHandLayer submits each arm from these two extracted fields, and HumanoidModel poses the arms from the
        // arm poses, which a crossbow or raised shield would set. Leave the actual inventory intact.
        if (ScytheOfViturItem.isScythe(state.getMainHandItemStack())) {
            if (state.mainArm == HumanoidArm.RIGHT) {
                state.leftHandItemState.clear();
                state.leftHandItemStack = ItemStack.EMPTY;
                state.leftArmPose = HumanoidModel.ArmPose.EMPTY;
            } else {
                state.rightHandItemState.clear();
                state.rightHandItemStack = ItemStack.EMPTY;
                state.rightArmPose = HumanoidModel.ArmPose.EMPTY;
            }
        }
    }

    @Inject(method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("TAIL"))
    private void wildycraft$submitOverhead(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera, CallbackInfo ci) {
        OverheadRenderer.submitOverhead(state, ((OverheadRenderState) state).wildycraft$overhead(), poseStack, collector, camera);
    }
}
//?}
