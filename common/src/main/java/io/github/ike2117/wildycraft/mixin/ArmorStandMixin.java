package io.github.ike2117.wildycraft.mixin;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.equipment.TwoHanded;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
*///?}
import net.minecraft.world.entity.decoration.ArmorStand;
//? if <26.1 {
/*import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
*///?}
import org.spongepowered.asm.mixin.Mixin;
//? if <26.1 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * Keeps a scythe wielder's off hand off armor stands. Invariant (1.20.1, 1.21.1): armor stands swap equipment in
 * {@code interactAt}, which the client and the packet handler call directly; Architectury's entity interaction event only
 * covers {@code Player#interactOn}. From 26.1 everything goes through {@code interactOn} and this mixin is empty.
 */
@Mixin(ArmorStand.class)
abstract class ArmorStandMixin {
    //? if <26.1 {
    /*@Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
    private void wildycraft$noOffHandSwap(Player player, Vec3 location, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (TwoHanded.blocks(player, hand)) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
    *///?}
}
