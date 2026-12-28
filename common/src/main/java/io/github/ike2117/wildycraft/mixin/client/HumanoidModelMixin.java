package io.github.ike2117.wildycraft.mixin.client;

//? if >=26.1 {
import io.github.ike2117.wildycraft.client.prayer.AltarRenderState;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
//?} else {
/*import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheSwingPose;
import io.github.ike2117.wildycraft.client.prayer.AltarPose;
import io.github.ike2117.wildycraft.client.teleport.HomePose;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.equipment.TwoHanded;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Unique;
*///?}
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import io.github.ike2117.wildycraft.client.equipment.RelicModels;
import io.github.ike2117.wildycraft.client.equipment.ScytheRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blends the altar gesture into a humanoid's pose once vanilla has finished posing it. In 26.1.2 setupAnim resets and
 * poses each humanoid, including armor, from its render state, and only avatar states carry the gesture. Before 26.1,
 * setupAnim(entity, ...) poses the player model, and the armor layers and the player model's outer layers copy its
 * parts afterwards; the gesture is sampled per model for player entities.
 *
 * <p>Invariant (1.20.1, 1.21.1): setupAnim sets every part's rotation and y, and the arms' and legs' z, but never the
 * head's or body's z, so the forward shift applied on the last frame is undone here before posing again.
 */
@Mixin(HumanoidModel.class)
//? if >=26.1 {
abstract class HumanoidModelMixin {
//?} else {
/*abstract class HumanoidModelMixin implements ScytheRenderState {
    @Override
    public ScytheSwingPose wildycraft$scythePose() {
        return wildycraft$scythe;
    }
*///?}
    //? if >=26.1 {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void wildycraft$altar(HumanoidRenderState state, CallbackInfo ci) {
        if (state instanceof HomeTeleportRenderState home && home.wildycraft$homePose() != null) {
            home.wildycraft$homePose().applyModel((HumanoidModel<?>) (Object) this);
            return;
        }
        if (state instanceof AltarRenderState altar) {
            altar.wildycraft$altarPose().applyModel((HumanoidModel<?>) (Object) this);
            if (altar.wildycraft$altarPose().weight() <= 0 && state instanceof ScytheRenderState scythe) {
                scythe.wildycraft$scythePose().applyModel((HumanoidModel<?>) (Object) this);
                HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
                RelicModels.pose(model, HumanoidArm.RIGHT, state.rightHandItemStack, state.attackArm, state.attackTime);
                RelicModels.pose(model, HumanoidArm.LEFT, state.leftHandItemStack, state.attackArm, state.attackTime);
            }
        }
    }
    //?} else {
    /*@Unique
    private final AltarPose wildycraft$pose = new AltarPose();
    @Unique
    private final ScytheSwingPose wildycraft$scythe = new ScytheSwingPose();
    @Unique
    private float wildycraft$shiftZ;
    /^* The home teleport left parts where vanilla does not put them back, such as the legs' x and the body's y and z. ^/
    @Unique
    private boolean wildycraft$moved;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void wildycraft$standUp(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (wildycraft$moved) {
            HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
            model.head.resetPose();
            model.hat.resetPose();
            model.body.resetPose();
            model.rightArm.resetPose();
            model.leftArm.resetPose();
            model.rightLeg.resetPose();
            model.leftLeg.resetPose();
            wildycraft$moved = false;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void wildycraft$altar(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (wildycraft$shiftZ != 0) {
            model.head.z += wildycraft$shiftZ;
            model.body.z += wildycraft$shiftZ;
            model.hat.copyFrom(model.head);
            wildycraft$shiftZ = 0;
        }
        wildycraft$scythe.clear();
        // First-person skin rendering calls setupAnim with a zero age and expects neutral arms.
        HomePose home = ageInTicks > 0 ? HomeTeleportClient.INSTANCE.pose(entity, ageInTicks - entity.tickCount) : null;
        if (home != null) {
            home.applyModel(model);
            wildycraft$moved = true;
            return;
        }
        if (entity instanceof Player) {
            // ageInTicks is tickCount plus the frame's partial tick.
            AltarAnimations.INSTANCE.sample(entity, ageInTicks - entity.tickCount, wildycraft$pose);
            wildycraft$pose.applyModel(model);
            // As above, first-person arms stay neutral.
            if (wildycraft$pose.weight() <= 0 && ageInTicks > 0) {
                ScytheAnimations.INSTANCE.sample(entity, ageInTicks - entity.tickCount, wildycraft$scythe);
                wildycraft$scythe.applyModel(model);
                HumanoidArm main = entity.getMainArm();
                HumanoidArm attack = entity.swingingArm == net.minecraft.world.InteractionHand.OFF_HAND ? main.getOpposite() : main;
                RelicModels.pose(model, main, entity.getMainHandItem(), attack, model.attackTime);
                RelicModels.pose(model, main.getOpposite(), TwoHanded.visible(entity, entity.getOffhandItem()), attack, model.attackTime);
            }
            wildycraft$shiftZ = wildycraft$pose.forwardShift();
        }
    }
    *///?}
}
