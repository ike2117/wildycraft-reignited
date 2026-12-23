package io.github.ike2117.wildycraft.forge.mixin;

import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * One AttackEntityEvent per scythe attack. The common PlayerMixin runs {@code Player#attack} at the click, up to the point
 * where nothing refuses it, and again when the blade connects. The event fires at the click, as for any weapon, so a
 * listener that cancels it stops the swing before it starts.
 *
 * <p>Invariant: {@code Player#attack} starts with {@code ForgeHooks.onPlayerAttackTarget}, which fires the event and then
 * calls {@code Item#onLeftClickEntity}, and does nothing if it returns false. Forge 1.20.1 does not ship MixinExtras, so
 * this has to be a redirect.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Redirect(method = "attack", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraftforge/common/ForgeHooks;onPlayerAttackTarget(Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean wildycraft$oneAttackEvent(Player player, Entity target) {
        return ScytheCombat.resolving(player) != null || ForgeHooks.onPlayerAttackTarget(player, target);
    }
}
