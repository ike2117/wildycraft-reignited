package io.github.ike2117.wildycraft.mixin.client;

import io.github.ike2117.wildycraft.client.equipment.ScytheClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows the local player's scythe attack at the click. The loaders' attack events cannot tell whether a later listener or
 * the target itself refuses the attack.
 *
 * <p>Invariant (all versions): the client runs {@code Player#attack(Entity)} right after it has sent the attack, only to
 * predict it. The first read of {@code isAutoSpinAttack} (1.20.1: of an attribute) follows the attack event and the
 * checks of the target; stopping there leaves out the crit particles and knockback that vanilla predicts for a hit on
 * another player, which a scythe has yet to land. A scythe's attack gets to RETURN only if it was refused, or in a
 * riptide spin.
 */
@Mixin(Player.class)
abstract class PlayerAttackMixin {
    //? if >=1.21 {
    @Inject(method = "attack", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;isAutoSpinAttack()Z"))
    //?} else {
    /*@Inject(method = "attack", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/world/entity/ai/attributes/Attribute;)D"))
    *///?}
    private void wildycraft$swingScythe(Entity target, CallbackInfo ci) {
        if (ScytheClient.attack((Player) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void wildycraft$scytheRefused(Entity target, CallbackInfo ci) {
        ScytheClient.refused((Player) (Object) this);
    }
}
