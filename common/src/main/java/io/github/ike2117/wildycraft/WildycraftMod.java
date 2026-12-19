package io.github.ike2117.wildycraft;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.world.ModWorldGen;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModCreativeTabs;
import io.github.ike2117.wildycraft.registry.ModEffects;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModMenus;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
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

    private static boolean contentRegistered;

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
        WildycraftConfig.load();
        registerContent();
    }

    /**
     * Registers blocks, items, recipe serializers, menu types and creative tab entries, once. {@link #init} calls it; Fabric without Fabric API calls it
     * earlier, while vanilla bootstraps its registries, because they are frozen by the time mods initialize.
     */
    public static synchronized void registerContent() {
        if (contentRegistered) {
            return;
        }
        contentRegistered = true;
        ModBlocks.register();
        ModBlockEntities.register();
        ModWorldGen.register();
        // Effects first: potions, food and weapons apply them.
        ModEffects.register();
        // Entity types before items: spawn eggs need their entity type when Fabric and 26.1 construct them.
        ModEntities.register();
        ModItems.register();
        ModRecipeSerializers.register();
        ModMenus.register();
        ModCreativeTabs.register();
    }
}
