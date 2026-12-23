package io.github.ike2117.wildycraft.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Invariant (all versions): {@code ensureHasSentCarriedItem} tells the server the selected slot if that changed since it
 * last did. Vanilla calls it before every packet that uses the held item, and otherwise only in the next tick. A swing at
 * the air is no such packet, so the scythe's own needs the same.
 */
@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
    @Invoker("ensureHasSentCarriedItem")
    void wildycraft$ensureHasSentCarriedItem();
}
