package io.github.ike2117.wildycraft.equipment;

/** Implemented by every server through {@code MinecraftServerMixin}: its scythe target settings. */
public interface ScytheOverrideHolder {
    ScytheTargetOverrides wildycraft$getScytheOverrides();
}
