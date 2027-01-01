package io.github.ike2117.wildycraft.forge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.VillageWaystones;
import io.github.ike2117.wildycraft.compat.WaystonesRule;
import net.blay09.mods.waystones.api.IWaystoneTeleportContext;
import net.blay09.mods.waystones.api.TeleportDestination;
import net.blay09.mods.waystones.api.WaystoneTeleportEvent;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the warps of Waystones on their side of Gielinor's border, and gives Gielinor's villages waystones as that mod does vanilla's. Use it only
 * if that mod is there.
 */
public final class WaystonesHook {
    private WaystonesHook() {
    }

    public static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(WaystonesHook::register);
        // Waystones itself adds to vanilla's villages at the first of these, or in older versions at the second. Its listeners do not come last.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, WaystonesHook::onStarting);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, WaystonesHook::onStarted);
    }

    private static void register() {
        try {
            // Last, as other mods may still change where a warp leads or let it go again. Balm calls its own listeners from the lowest
            // priority to the highest and then posts the event on Forge's bus, so that is where the last ones are.
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, WaystoneTeleportEvent.Pre.class, WaystonesHook::beforeWarp);
        } catch (LinkageError e) {
            // The mod is optional, and another version of it may have other events.
            WildycraftMod.LOGGER.error("This version of Waystones cannot be kept from warping into and out of Gielinor", e);
        }
    }

    private static void onStarting(ServerStartingEvent event) {
        VillageWaystones.follow(event.getServer());
    }

    private static void onStarted(ServerStartedEvent event) {
        if (!VillageWaystones.follow(event.getServer()) && isForVillages()) {
            WildycraftMod.LOGGER.warn("This version of Waystones has not added waystones to vanilla's plains and desert villages in a way that WildyCraft knows, "
                    + "so some villages of Gielinor have none either");
        }
    }

    /** Whether its settings allow waystones in villages. */
    private static boolean isForVillages() {
        try {
            return WaystonesConfig.getActive().worldGen.spawnInVillages || WaystonesConfig.getActive().worldGen.forceSpawnInVillages;
        } catch (LinkageError e) {
            // Another version may have other settings. Then it should at least be known that there are none.
            return true;
        }
    }

    /** Every warp comes by here, whatever or whoever takes it, before it costs anything or moves anybody. */
    private static void beforeWarp(WaystoneTeleportEvent.Pre event) {
        IWaystoneTeleportContext warp = event.getContext();
        Entity traveller = warp == null ? null : warp.getEntity();
        if (WaystonesRule.stops(traveller, warp == null ? null : dimension(warp.getDestination()))) {
            event.setCanceled(true);
            WaystonesRule.explain(traveller);
        }
    }

    @Nullable
    private static ResourceKey<Level> dimension(@Nullable TeleportDestination destination) {
        ServerLevel level = destination == null ? null : destination.getLevel();
        return level == null ? null : level.dimension();
    }
}
