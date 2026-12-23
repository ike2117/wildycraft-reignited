package io.github.ike2117.wildycraft.client.equipment;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.network.chat.Component;

/**
 * The resource pack inside the mod's jar that shows the Scythe of Vitur in 3D. It is off until the player turns it on in
 * the Resource Packs screen. Each loader's client setup registers it with that loader's own API.
 */
public final class ScythePack {
    public static final String NAME = "scythe_3d";
    /** The pack's folder in the jar. Fabric only looks for built-in packs in this parent folder. */
    public static final String FOLDER = "resourcepacks/" + NAME;

    private ScythePack() {
    }

    public static Component title() {
        return Component.translatable("resourcePack." + WildycraftMod.MOD_ID + "." + NAME + ".name");
    }
}
