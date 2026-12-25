package io.github.ike2117.wildycraft.client.equipment;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.network.chat.Component;

/**
 * The resource pack inside the mod's jar that shows weapons in 3D. It is off until the player turns it on in
 * the Resource Packs screen. Each loader's client setup registers it with that loader's own API.
 */
public final class WeaponModelPack {
    public static final String NAME = "wildycraft_3d";
    /** The pack's folder in the jar. */
    public static final String FOLDER = "resourcepacks/" + NAME;

    public static boolean enabled() {
        return net.minecraft.client.Minecraft.getInstance().options.resourcePacks.contains("mod/wildycraft:" + FOLDER);
    }

    private WeaponModelPack() {
    }

    public static Component title() {
        return Component.translatable("resourcePack." + WildycraftMod.MOD_ID + "." + NAME + ".name");
    }
}
