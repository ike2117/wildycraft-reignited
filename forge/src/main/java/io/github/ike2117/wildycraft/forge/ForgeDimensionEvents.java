package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.world.GielinorSleepHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;

final class ForgeDimensionEvents {
    private ForgeDimensionEvents() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(ForgeDimensionEvents::useBed);
        MinecraftForge.EVENT_BUS.addListener(ForgeDimensionEvents::setSpawn);
        MinecraftForge.EVENT_BUS.addListener(ForgeDimensionEvents::sleep);
        MinecraftForge.EVENT_BUS.addListener(ForgeDimensionEvents::respawn);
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
        GielinorSleepHandler.finishSleep(level);
    }

    private static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && GielinorSleepHandler.blocked(player.level().dimension())) {
            var level = player.serverLevel().getServer().overworld();
            var spawn = level.getSharedSpawnPos();
            player.setRespawnPosition(Level.OVERWORLD, null, 0, false, false);
            player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0, 0);
        }
    }
}
