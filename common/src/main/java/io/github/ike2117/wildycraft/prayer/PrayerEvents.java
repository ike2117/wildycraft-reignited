package io.github.ike2117.wildycraft.prayer;

//? if <26.1 {
/*import dev.architectury.event.CompoundEventResult;
*///?}
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.platform.Platform;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import net.minecraft.server.level.ServerPlayer;
//? if <26.1 {
/*import net.minecraft.world.InteractionResult;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Hooks the Prayer system into Architectury's loader-neutral events. Before 26.1 Architectury has no start-tracking or
 * post-damage event, so the loader modules call {@link #onStartTracking} and {@link PrayerCombat#onDamagePost}.
 */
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
        if (!Platform.isFabric()) {
            // FabricPrayer does this itself, after Fabric API has copied the data to the new player.
            registerRespawn();
        }
        PlayerEvent.CHANGE_DIMENSION.register((player, from, to) -> PrayerService.resync(player));
        //? if >=26.1 {
        EntityEvent.START_TRACKING.register(PrayerEvents::onStartTracking);
        EntityEvent.LIVING_DAMAGE_POST.register((entity, source, original, dealt, blocked) ->
                PrayerCombat.onDamagePost(entity, source, dealt));
        //?}
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                PrayerCombat.onPlayerDeath(player, source);
            } else if (!(entity instanceof Player)) {
                PrayerProgression.onMobDeath(entity, source);
            }
            return EventResult.pass();
        });
        //? if >=26.1 {
        InteractionEvent.RIGHT_CLICK_ITEM.register(PrayerProgression::onRightClickItem);
        //?} else {
        /*InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) ->
                PrayerProgression.onRightClickItem(player, hand) == InteractionResult.PASS
                        ? CompoundEventResult.pass()
                        : CompoundEventResult.interruptTrue(player.getItemInHand(hand)));
        *///?}
    }

    private static void registerRespawn() {
        //? if >=1.21 {
        PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd, reason) -> PrayerService.resync(player));
        //?} else {
        /*PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd) -> PrayerService.resync(player));
        *///?}
    }

    /**
     * A watcher started tracking an entity; players send their overhead icon. Architectury fires this from 26.1; the
     * loader modules call it on older versions.
     */
    public static void onStartTracking(Entity entity, ServerPlayer watcher) {
        if (entity instanceof ServerPlayer target) {
            int overhead = PrayerService.data(target).overhead();
            PrayerNetwork.sendOverhead(watcher, target, Math.max(0, overhead));
        }
    }
}
