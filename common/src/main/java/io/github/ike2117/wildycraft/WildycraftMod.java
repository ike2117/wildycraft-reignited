package io.github.ike2117.wildycraft;

import io.github.ike2117.wildycraft.platform.PlatformServices;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WildycraftMod {
    public static final String MOD_ID = "wildycraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final String MINECRAFT_VERSION = /*$ minecraft*/ "26.1.2";

    private WildycraftMod() {
    }

    //? if >=1.21.11 {
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
    //?} elif >=1.21 {
    /*public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
    *///?} else {
    /*public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
    *///?}

    public static void init() {
        LOGGER.info(
                "Initializing WildyCraft Reignited (legacy) on {} for Minecraft {} (root id: {})",
                PlatformServices.INSTANCE.loaderName(),
                MINECRAFT_VERSION,
                id("wildycraft")
        );
    }
}
