package io.github.ike2117.wildycraft.forge.mixin;

import net.minecraftforge.common.capabilities.CapabilityDispatcher;
import net.minecraftforge.common.capabilities.CapabilityProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Reaches the capabilities of a player who has left the world. Forge hides them from {@code getCapability} as soon as
 * an entity is removed, though it still saves them. Reviving them for each read would run every mod's invalidation
 * listeners again. Relies on Forge 1.20.1 keeping an invalidated provider's dispatcher, which it returns here.
 *
 * <p>Also reaches those of an item, to save them and load them into another one: Forge only does that for the same item,
 * in {@code ItemStack#copy}, and keeps the methods for it protected. Null if no mod attached anything.
 */
@Mixin(value = CapabilityProvider.class, remap = false)
public interface CapabilityProviderInvoker {
    @Invoker("getCapabilities")
    CapabilityDispatcher wildycraft$getCapabilities();
}
