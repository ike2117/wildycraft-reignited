package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.world.GielinorSleepHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

final class NeoForgeDimensionEvents {
    private NeoForgeDimensionEvents() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(NeoForgeDimensionEvents::useBed);
        NeoForge.EVENT_BUS.addListener(NeoForgeDimensionEvents::setSpawn);
        NeoForge.EVENT_BUS.addListener(NeoForgeDimensionEvents::sleep);
        NeoForge.EVENT_BUS.addListener(NeoForgeDimensionEvents::respawn);
    }

    private static void useBed(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().isSecondaryUseActive() && !event.getItemStack().isEmpty()) return;
        if (GielinorSleepHandler.explodeBed(event.getLevel(), event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static void setSpawn(PlayerSetSpawnEvent event) {
        if (event.getNewSpawn() != null && GielinorSleepHandler.blocked(event.getSpawnLevel())) event.setCanceled(true);
    }

    private static void sleep(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        //? if >=26.1 {
        if (GielinorSleepHandler.skipDisabled(level)) event.setCanceled(true);
        //?} else {
        /*GielinorSleepHandler.finishSleep(level);
        *///?}
    }

    private static void respawn(PlayerRespawnPositionEvent event) {
        var player = (ServerPlayer) event.getEntity();
        //? if >=26.1 {
        var transition = event.getTeleportTransition();
        if (GielinorSleepHandler.blocked(transition.newLevel().dimension())) {
            event.setTeleportTransition(net.minecraft.world.level.portal.TeleportTransition.createDefault(
                    player, transition.postTeleportTransition()));
            event.setCopyOriginalSpawnPosition(false);
        }
        //?} else {
        /*var transition = event.getDimensionTransition();
        if (GielinorSleepHandler.blocked(transition.newLevel().dimension())) {
            var level = player.level().getServer().overworld();
            event.setDimensionTransition(new net.minecraft.world.level.portal.DimensionTransition(level, player,
                    transition.postDimensionTransition()));
            event.setCopyOriginalSpawnPosition(false);
        }
        *///?}
    }
}
