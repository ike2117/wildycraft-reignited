package io.github.ike2117.wildycraft.prayer;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Hooks the Prayer system into Architectury's loader-neutral events. */
public final class PrayerEvents {
    private PrayerEvents() {
    }

    public static void register() {
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer serverPlayer) {
                PrayerService.serverTick(serverPlayer);
            }
        });
        PlayerEvent.PLAYER_JOIN.register(PrayerService::resync);
        PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd, reason) -> PrayerService.resync(player));
        PlayerEvent.CHANGE_DIMENSION.register((player, from, to) -> PrayerService.resync(player));
        EntityEvent.START_TRACKING.register((entity, watcher) -> {
            if (entity instanceof ServerPlayer target) {
                int overhead = PrayerService.data(target).overhead();
                PrayerNetwork.sendOverhead(watcher, target, Math.max(0, overhead));
            }
        });
        EntityEvent.LIVING_DAMAGE_POST.register((entity, source, original, dealt, blocked) ->
                PrayerCombat.onDamagePost(entity, source, dealt));
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                PrayerCombat.onPlayerDeath(player, source);
            } else if (!(entity instanceof Player)) {
                PrayerProgression.onMobDeath(entity, source);
            }
            return EventResult.pass();
        });
        InteractionEvent.RIGHT_CLICK_ITEM.register(PrayerProgression::onRightClickItem);
    }
}
