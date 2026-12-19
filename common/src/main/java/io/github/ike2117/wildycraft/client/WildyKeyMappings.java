package io.github.ike2117.wildycraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
//? if >=26.1 {
import io.github.ike2117.wildycraft.WildycraftMod;
//?}

/**
 * 1.7.10 {@code KeyHandler}: the key that opens the Runescape inventory, I by default. Loaders register
 * {@link #RS_INVENTORY} with the game options and call {@link #tick} once per client tick.
 */
public final class WildyKeyMappings {
    //? if >=26.1 {
    /** Registered with the key binding categories by each loader. */
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(WildycraftMod.id("runescape"));
    //?} else {
    /*public static final String CATEGORY = "key.category.wildycraft.runescape";
    *///?}
    public static final KeyMapping RS_INVENTORY = new KeyMapping("key.wildycraft.rs_inventory", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I, CATEGORY);

    private WildyKeyMappings() {
    }

    /** Asks the server to open the Runescape inventory when the key was pressed with no screen open. */
    public static void tick(Minecraft minecraft) {
        while (RS_INVENTORY.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null && minecraft.getConnection() != null) {
                PlatformServices.INSTANCE.sendOpenRsInventory();
            }
        }
    }
}
