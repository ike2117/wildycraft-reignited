package io.github.ike2117.wildycraft.forge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.WaystonesRule;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.event.EventPriority;
import net.blay09.mods.waystones.api.IWaystoneTeleportContext;
import net.blay09.mods.waystones.api.WaystoneTeleportEvent;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Keeps the warps of Waystones on their side of Gielinor's border. Use it only if that mod is there. */
public final class WaystonesHook {
    private WaystonesHook() {
    }

    public static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(WaystonesHook::register);
    }

    private static void register() {
        try {
            // Last, as other mods may still change where a warp leads.
            Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystonesHook::beforeWarp, EventPriority.Lowest);
        } catch (LinkageError e) {
            // The mod is optional, and another version of it may have other events.
            WildycraftMod.LOGGER.error("This version of Waystones cannot be kept from warping into and out of Gielinor", e);
        }
    }

    /** Every warp comes by here, whatever or whoever takes it, before it costs anything or moves anybody. */
    private static void beforeWarp(WaystoneTeleportEvent.Pre event) {
        IWaystoneTeleportContext warp = event.getContext();
        Entity traveller = warp.getEntity();
        if (WaystonesRule.crossesBorder(traveller.level().dimension(), warp.getDestination().getLevel().dimension())) {
            event.setCanceled(true);
            WaystonesRule.explain(traveller);
        }
    }
}
