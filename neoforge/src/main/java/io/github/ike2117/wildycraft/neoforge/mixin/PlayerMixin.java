package io.github.ike2117.wildycraft.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * One AttackEntityEvent per scythe attack. The common PlayerMixin runs {@code Player#attack} at the click, up to the point
 * where nothing refuses it, and again when the blade connects. The event fires at the click, as for any weapon, so a
 * listener that cancels it stops the swing before it starts.
 *
 * <p>Invariant (1.21.1, 26.1.2): {@code Player#attack} starts with {@code CommonHooks.onPlayerAttackTarget}, which fires
 * the event and then calls {@code Item#onLeftClickEntity}, and does nothing if it returns false.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/neoforged/neoforge/common/CommonHooks;onPlayerAttackTarget("
                    + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean wildycraft$oneAttackEvent(Player player, Entity target, Operation<Boolean> original) {
        return ScytheCombat.resolving(player) != null || original.call(player, target);
    }
}
