package io.github.ike2117.wildycraft.forge.mixin;

import com.mojang.authlib.GameProfile;
import io.github.ike2117.wildycraft.equipment.ScytheSwing;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Tells a scythe swing which attack is its own hit and which ones other mods set off within it, even if one of those
 * throws or is canceled. An injector inside {@code Player#attack} cannot run code when it throws, and Forge 1.20.1 does not
 * ship MixinExtras, which wraps the method itself on NeoForge.
 *
 * <p>Invariant: {@code ServerPlayer#attack} overrides {@code Player#attack} and calls it once, unless the player is a
 * spectator. Nothing else calls the overridden method on a server player.
 */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin extends Player {
    private ServerPlayerMixin(Level level, BlockPos pos, float yRot, GameProfile profile) {
        super(level, pos, yRot, profile);
    }

    @Redirect(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;attack(Lnet/minecraft/world/entity/Entity;)V"))
    private void wildycraft$countAttack(Player self, Entity target) {
        ScytheSwing swing = ((ScytheSwinger) this).wildycraft$getSwing();
        if (swing == null) {
            super.attack(target);
            return;
        }
        int depth = swing.enterAttack((ServerPlayer) (Object) this);
        try {
            super.attack(target);
        } finally {
            swing.leaveAttack(depth);
        }
    }
}
