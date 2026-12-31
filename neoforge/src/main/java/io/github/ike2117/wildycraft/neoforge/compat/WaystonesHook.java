package io.github.ike2117.wildycraft.neoforge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.WaystonesRule;
//? if <26.1 {
/*import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.event.EventPriority;
*///?}
import net.blay09.mods.waystones.api.WaystoneTeleportContext;
import net.blay09.mods.waystones.api.event.BuildWaystoneSelectionMenuEvent;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEntityEvent;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Keeps the warps of Waystones on their side of Gielinor's border. Use it only if that mod is there. */
public final class WaystonesHook {
    private WaystonesHook() {
    }

    public static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(WaystonesHook::register);
    }

    private static void register() {
        try {
            //? if >=26.1 {
            WaystoneTeleportEvent.Before.EVENT.register(WaystonesHook::beforeWarp);
            WaystoneTeleportEntityEvent.Pre.EVENT.register(WaystonesHook::beforeEntity);
            BuildWaystoneSelectionMenuEvent.EVENT.register(WaystonesHook::beforeMenu);
            //?} else {
            /*// Last, as other mods may still change what is in them.
            Balm.getEvents().onEvent(WaystoneTeleportEvent.Pre.class, WaystonesHook::beforeWarp, EventPriority.Lowest);
            Balm.getEvents().onEvent(WaystoneTeleportEntityEvent.Pre.class, WaystonesHook::beforeEntity, EventPriority.Lowest);
            Balm.getEvents().onEvent(BuildWaystoneSelectionMenuEvent.class, WaystonesHook::beforeMenu, EventPriority.Lowest);
            *///?}
        } catch (LinkageError e) {
            // The mod is optional, and another version of it may have other events.
            WildycraftMod.LOGGER.error("This version of Waystones cannot be kept from warping into and out of Gielinor", e);
        }
    }

    /** Every warp of Waystones itself comes by here, whatever or whoever takes it, before it costs anything or moves anybody. */
    //? if >=26.1 {
    private static void beforeWarp(WaystoneTeleportEvent.Before event) {
    //?} else {
    /*private static void beforeWarp(WaystoneTeleportEvent.Pre event) {
    *///?}
        WaystoneTeleportContext warp = event.getContext();
        Entity traveller = warp.getEntity();
        if (WaystonesRule.crossesBorder(traveller.level().dimension(), warp.getTargetWaystone().getDimension())) {
            event.setCanceled(true);
            WaystonesRule.explain(traveller);
        }
    }

    /** Only other mods get this far: they can force a warp, which skips the event above and has no costs, or lead it elsewhere. */
    private static void beforeEntity(WaystoneTeleportEntityEvent.Pre event) {
        Entity traveller = event.getEntity();
        if (WaystonesRule.crossesBorder(traveller.level().dimension(), event.getTargetLevel().dimension())) {
            event.setCanceled(true);
            WaystonesRule.explain(traveller);
        }
    }

    /** A portal scroll is used up when the portal opens and not when somebody goes through, so it offers no way that would be shut. */
    private static void beforeMenu(BuildWaystoneSelectionMenuEvent event) {
        String item = BuiltInRegistries.ITEM.getKey(event.getWarpItem().getItem()).toString();
        if (!WaystonesRule.PORTAL_SCROLL.equals(item)) {
            return;
        }
        ResourceKey<Level> here = event.getPlayer().level().dimension();
        if (event.getWaystones().removeIf(waystone -> WaystonesRule.crossesBorder(here, waystone.getDimension()))) {
            WaystonesRule.explainPortals(event.getPlayer());
        }
    }
}
