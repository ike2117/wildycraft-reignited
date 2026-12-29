package io.github.ike2117.wildycraft.forge.client.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.compat.WildycraftConfigSession;
import java.util.function.UnaryOperator;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import org.jetbrains.annotations.Nullable;

/**
 * Adds a config screen to the mod list if YACL (preferred) or Cloth Config is installed. Only {@link YaclConfigScreen}
 * and {@link ClothConfigScreen} use their classes, and neither is loaded before a screen is opened with its mod there.
 */
public final class ConfigScreenCompat {
    private static final String YACL_MOD_ID = "yet_another_config_lib_v3";
    private static final String CLOTH_CONFIG_MOD_ID = "cloth_config";

    private ConfigScreenCompat() {
    }

    // The constructor-injected FMLJavaModLoadingContext only exists from Forge 47.3; forge_range still allows 47.0.
    @SuppressWarnings("removal")
    public static void register() {
        if (ModList.get().isLoaded(YACL_MOD_ID) || ModList.get().isLoaded(CLOTH_CONFIG_MOD_ID)) {
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> open(parent)));
        }
    }

    private static Screen open(Screen parent) {
        // Lambdas, as a method reference would already load the class here, whether its mod is installed or not.
        Screen screen = tryOpen(YACL_MOD_ID, previous -> YaclConfigScreen.create(previous), parent);
        if (screen == null) {
            screen = tryOpen(CLOTH_CONFIG_MOD_ID, previous -> ClothConfigScreen.create(previous), parent);
        }
        if (screen == null) {
            WildycraftConfigSession.notify(Component.translatable("config.wildycraft.notice.no_screen"));
            return parent;
        }
        return screen;
    }

    /** The screen, or null if its mod is not installed or is a version with other classes than ours was made for. */
    @Nullable
    private static Screen tryOpen(String modId, UnaryOperator<Screen> create, Screen parent) {
        if (!ModList.get().isLoaded(modId)) {
            return null;
        }
        try {
            return create.apply(parent);
        } catch (LinkageError e) {
            WildycraftMod.LOGGER.error("This version of {} cannot open WildyCraft's config screen", modId, e);
            return null;
        }
    }
}
