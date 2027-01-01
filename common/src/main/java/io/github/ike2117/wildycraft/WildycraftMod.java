package io.github.ike2117.wildycraft;

import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.equipment.EquipmentContent;
import io.github.ike2117.wildycraft.equipment.MeleeCrit;
import io.github.ike2117.wildycraft.equipment.ProgressionItems;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheCommands;
import io.github.ike2117.wildycraft.equipment.ScytheTargetOverrides;
import io.github.ike2117.wildycraft.equipment.TwoHanded;
import io.github.ike2117.wildycraft.equipment.net.ScytheNetwork;
import io.github.ike2117.wildycraft.prayer.MonkVillager;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerPotions;
import io.github.ike2117.wildycraft.prayer.PrayerEvents;
import io.github.ike2117.wildycraft.prayer.WoodenAltars;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.block.ForinthryStone;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import io.github.ike2117.wildycraft.world.block.ObeliskBlocks;
import io.github.ike2117.wildycraft.world.block.VillageBlocks;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportContent;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportService;
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportNetwork;
//? if >=26.1 {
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

    //? if >=26.1 {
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
        //? if >=1.21 {
        String loader = "NeoForge";
        //?} else {
        /*String loader = "Forge";
        *///?}
        LOGGER.info(
                "Initializing WildyCraft Reignited on {} for Minecraft {} (dev={}, root id={})",
                loader,
                MINECRAFT_VERSION,
                Platform.isDevelopmentEnvironment(),
                id("wildycraft")
        );
        PrayerBonus.register();
        MeleeCrit.register();
        PrayerContent.register();
        PrayerPotions.register();
        PrayerNetwork.register();
        // Before every other right-click listener, so a scythe wielder's off hand reaches none of them.
        TwoHanded.register();
        PrayerEvents.register();
        EquipmentContent.register();
        ProgressionItems.register();
        ScytheNetwork.register();
        ScytheCombat.register();
        ScytheTargetOverrides.register();
        ScytheCommands.register();
        // Gielinor's terrain and trees are made of these.
        GielinorBlocks.register();
        // After the blocks above, by whose order trees that meet are merged.
        GielinorWood.register();
        WoodenAltars.register();
        MonkVillager.register();
        ForinthryStone.register();
        ObeliskBlocks.register();
        VillageBlocks.register();
        GielinorWorld.register();
        HomeTeleportContent.register();
        HomeTeleportNetwork.register();
        HomeTeleportService.register();
        WildycraftTab.register();
    }
}
