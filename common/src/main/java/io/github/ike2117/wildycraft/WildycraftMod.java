package io.github.ike2117.wildycraft;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerEvents;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WildycraftMod {
    public static final String MOD_ID = "wildycraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final String MINECRAFT_VERSION = /*$ minecraft*/ "26.1.2";

    private WildycraftMod() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        LOGGER.info(
                "Initializing WildyCraft Reignited on {} for Minecraft {} (dev={}, root id={})",
                Platform.isFabric() ? "Fabric" : "NeoForge",
                MINECRAFT_VERSION,
                Platform.isDevelopmentEnvironment(),
                id("wildycraft")
        );
        PrayerContent.register();
        PrayerNetwork.register();
        PrayerEvents.register();
    }
}
