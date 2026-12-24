package io.github.ike2117.wildycraft.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.platform.neoforge.EquipmentPlatformImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * One AttackEntityEvent per scythe attack, and the crit of its first hit. The common PlayerMixin runs
 * {@code Player#attack} at the click, up to the point where nothing refuses it, and again when the blade connects. The
 * event fires at the click, as for any weapon, so a listener that cancels it stops the swing before it starts.
 *
 * <p>Invariant (1.21.1, 26.1.2): {@code Player#attack} starts with {@code CommonHooks.onPlayerAttackTarget}, which fires
 * the event and then calls {@code Item#onLeftClickEntity}, and does nothing if it returns false.
 *
 * <p>Invariant (1.21.1, 26.1.2): {@code Player#attack} has one local of type {@code CriticalHitEvent} and stores it once,
 * from {@code CommonHooks.fireCriticalHit}, which returns the event after every listener has seen it. The attack then
 * takes the crit and its multiplier from that local alone. A listener of our own could not know the outcome, as another
 * one of the same priority may run after it.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
    @WrapOperation(method = "attack", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/neoforged/neoforge/common/CommonHooks;onPlayerAttackTarget("
                    + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean wildycraft$oneAttackEvent(Player player, Entity target, Operation<Boolean> original) {
        return ScytheCombat.resolving(player) != null || original.call(player, target);
    }

    /** Only reads the event, the attack goes on with it unchanged. */
    @ModifyVariable(method = "attack", at = @At("STORE"), ordinal = 0)
    private CriticalHitEvent wildycraft$critOfTheHit(CriticalHitEvent event) {
        ScytheCombat.onCritSettled((Player) (Object) this, EquipmentPlatformImpl.crit(event));
        return event;
    }
}
