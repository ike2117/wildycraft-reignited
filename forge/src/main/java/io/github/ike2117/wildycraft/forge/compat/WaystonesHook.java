package io.github.ike2117.wildycraft.forge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.WaystonesRule;
import net.blay09.mods.waystones.api.IWaystoneTeleportContext;
import net.blay09.mods.waystones.api.TeleportDestination;
import net.blay09.mods.waystones.api.WaystoneTeleportEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.jetbrains.annotations.Nullable;

/** Keeps the warps of Waystones on their side of Gielinor's border. Use it only if that mod is there. */
public final class WaystonesHook {
    private WaystonesHook() {
    }

    public static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(WaystonesHook::register);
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
