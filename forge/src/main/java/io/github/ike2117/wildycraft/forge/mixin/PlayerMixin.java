package io.github.ike2117.wildycraft.forge.mixin;

import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheSwing;
import io.github.ike2117.wildycraft.equipment.platform.forge.EquipmentPlatformImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * One AttackEntityEvent per scythe attack, and the crit of its first hit. The common PlayerMixin runs
 * {@code Player#attack} at the click, up to the point where nothing refuses it, and again when the blade connects. The
 * event fires at the click, as for any weapon, so a listener that cancels it stops the swing before it starts.
 *
 * <p>Invariant: {@code Player#attack} starts with {@code ForgeHooks.onPlayerAttackTarget}, which fires the event and then
 * calls {@code Item#onLeftClickEntity}, and does nothing if it returns false. Forge 1.20.1 does not ship MixinExtras, so
 * this has to be a redirect.
 *
 * <p>Invariant: {@code Player#attack} has one local of type {@code CriticalHitEvent} and stores it once, from
 * {@code ForgeHooks.getCriticalHit}, which returns the event after every listener has seen it, or null if the hit is no
 * crit. The attack then takes the crit and its multiplier from that local alone. A listener of our own could not know
 * the outcome, as another one of the same priority may run after it.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Redirect(method = "attack", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraftforge/common/ForgeHooks;onPlayerAttackTarget(Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean wildycraft$oneAttackEvent(Player player, Entity target) {
        return ScytheCombat.resolving(player) != null || ForgeHooks.onPlayerAttackTarget(player, target);
    }

    /** Only reads the event, the attack goes on with it unchanged. */
    @ModifyVariable(method = "attack", at = @At("STORE"), ordinal = 0)
    private @Nullable CriticalHitEvent wildycraft$critOfTheHit(@Nullable CriticalHitEvent event) {
        ScytheSwing swing = ScytheCombat.resolving((Player) (Object) this);
        if (swing != null) {
            swing.settleCrit(EquipmentPlatformImpl.crit(event));
        }
        return event;
    }
}
