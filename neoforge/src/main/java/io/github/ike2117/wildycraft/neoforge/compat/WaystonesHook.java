package io.github.ike2117.wildycraft.neoforge.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.VillageWaystones;
import io.github.ike2117.wildycraft.compat.WaystonesRule;
import java.util.List;
//? if >=26.1 {
import net.blay09.mods.balm.platform.event.EventPhases;
//?}
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneTeleportContext;
import net.blay09.mods.waystones.api.event.BuildWaystoneSelectionMenuEvent;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEntityEvent;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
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
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, WaystonesHook::onStarting);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, WaystonesHook::onStarted);
    }

    /**
     * Each on its own, as older versions of Waystones only have the first event. All come last, as other mods may still change a warp or
     * let one go again. Before 26.1 Balm calls its own listeners from the lowest priority to the highest and then posts the event on the
     * loader's bus, so that is where the last ones are.
     */
    private static void register() {
        try {
            //? if >=26.1 {
            WaystoneTeleportEvent.Before.EVENT.register(EventPhases.LOWEST, WaystonesHook::beforeWarp);
            //?} else {
            /*NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, WaystoneTeleportEvent.Pre.class, WaystonesHook::beforeWarp);
            *///?}
        } catch (LinkageError e) {
            // The mod is optional, and another version of it may have other events.
            WildycraftMod.LOGGER.error("This version of Waystones cannot be kept from warping into and out of Gielinor", e);
        }
        try {
            //? if >=26.1 {
            WaystoneTeleportEntityEvent.Pre.EVENT.register(EventPhases.LOWEST, WaystonesHook::beforeEntity);
            //?} else {
            /*NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, WaystoneTeleportEntityEvent.Pre.class, WaystonesHook::beforeEntity);
            *///?}
        } catch (LinkageError e) {
            WildycraftMod.LOGGER.warn("This version of Waystones is too old to stop other mods that force a warp into or out of Gielinor. "
                    + "Its own warps are stopped, but some versions use up the scroll all the same ({})", e.toString());
        }
        try {
            //? if >=26.1 {
            BuildWaystoneSelectionMenuEvent.EVENT.register(EventPhases.LOWEST, WaystonesHook::beforeMenu);
            //?} else {
            /*NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, BuildWaystoneSelectionMenuEvent.class, WaystonesHook::beforeMenu);
            *///?}
        } catch (LinkageError e) {
            WildycraftMod.LOGGER.warn("This version of Waystones is too old to keep waystones across Gielinor's border off the list of a "
                    + "portal scroll, if it has those. Such a portal uses up the scroll, but takes nobody across ({})", e.toString());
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
            return !"DISABLED".equals(WaystonesConfig.getActive().worldGen.spawnInVillages.name());
        } catch (LinkageError e) {
            // Another version may have other settings. Then it should at least be known that there are none.
            return true;
        }
    }

    /** Every warp of Waystones itself comes by here, whatever or whoever takes it, before it costs anything or moves anybody. */
    //? if >=26.1 {
    private static void beforeWarp(WaystoneTeleportEvent.Before event) {
    //?} else {
    /*private static void beforeWarp(WaystoneTeleportEvent.Pre event) {
    *///?}
        WaystoneTeleportContext warp = event.getContext();
        Entity traveller = warp == null ? null : warp.getEntity();
        if (WaystonesRule.stops(traveller, warp == null ? null : dimension(warp.getTargetWaystone()))) {
            event.setCanceled(true);
            WaystonesRule.explain(traveller);
        }
    }

    /** Only other mods get this far: they can force a warp, which skips the event above and has no costs, or lead it elsewhere. */
    private static void beforeEntity(WaystoneTeleportEntityEvent.Pre event) {
        Entity traveller = event.getEntity();
        Level target = event.getTargetLevel();
        if (WaystonesRule.stops(traveller, target == null ? null : target.dimension())) {
            event.setCanceled(true);
            WaystonesRule.explain(traveller);
        }
    }

    /**
     * A portal scroll is used up when the portal opens and not when somebody goes through, so it offers no way that would be shut. The
     * game closes the list of a player who changes dimension, so nobody has one from the other side.
     */
    private static void beforeMenu(BuildWaystoneSelectionMenuEvent event) {
        ItemStack item = event.getWarpItem();
        Player player = event.getPlayer();
        List<? extends Waystone> waystones = event.getWaystones();
        if (item == null || player == null || waystones == null
                || !WaystonesRule.PORTAL_SCROLL.equals(BuiltInRegistries.ITEM.getKey(item.getItem()).toString())) {
            return;
        }
        if (waystones.removeIf(waystone -> WaystonesRule.stops(player, dimension(waystone)))) {
            WaystonesRule.explainPortals(player);
        }
    }

    @Nullable
    private static ResourceKey<Level> dimension(@Nullable Waystone waystone) {
        return waystone == null ? null : waystone.getDimension();
    }
}
