package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.equipment.ScytheOverrideHolder;
import io.github.ike2117.wildycraft.equipment.ScytheTargetOverrides;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Keeps the scythe target settings on the server they belong to, so they end with it instead of leaking into the next
 * integrated server through a static field.
 *
 * <p>Invariant: none on vanilla code. This only adds a field and an interface; it injects nothing.
 */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin implements ScytheOverrideHolder {
    @Unique
    @Nullable
    private ScytheTargetOverrides wildycraft$scytheOverrides;

    @Override
    public ScytheTargetOverrides wildycraft$getScytheOverrides() {
        if (wildycraft$scytheOverrides == null) {
            wildycraft$scytheOverrides = ScytheTargetOverrides.create();
        }
        return wildycraft$scytheOverrides;
    }
}
