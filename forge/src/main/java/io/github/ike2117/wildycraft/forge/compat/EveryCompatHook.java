package io.github.ike2117.wildycraft.forge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.mehvahdjukaar.every_compat.api.EveryCompatAPI;

/** Hands the altars and Timbered Plaster to Every Compat. Call it only if that mod is there. */
public final class EveryCompatHook {
    private EveryCompatHook() {
    }

    public static void register() {
        try {
            EveryCompatAPI.registerModule(new EveryCompatAltars());
        } catch (LinkageError e) {
            // The mod is optional, and so is its help: another version of it may have other methods.
            WildycraftMod.LOGGER.error("This version of Every Compat cannot add prayer altars and Timbered Plaster of other mods' woods", e);
        }
    }
}
