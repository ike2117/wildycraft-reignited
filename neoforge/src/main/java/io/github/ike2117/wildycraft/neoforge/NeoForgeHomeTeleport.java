package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.world.teleport.HomeTeleportService;
import net.minecraft.server.level.ServerPlayer;
*///?}
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
//? if <26.1 {
/*import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
*///?}
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * NeoForge registration for the home teleport: the player attachment. Before 26.1 Architectury has no start-tracking or
 * post-damage event, so NeoForge's are used.
 */
public final class NeoForgeHomeTeleport {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, WildycraftMod.MOD_ID);
    /** Persistent and copied on death, after which the service forgets the way back. */
    //? if >=26.1 {
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HomeTeleportData>> DATA = ATTACHMENTS.register("home_teleport",
            () -> AttachmentType.builder(HomeTeleportData::createDefault).serialize(HomeTeleportData.MAP_CODEC).copyOnDeath().build());
    //?} else {
    /*public static final DeferredHolder<AttachmentType<?>, AttachmentType<HomeTeleportData>> DATA = ATTACHMENTS.register("home_teleport",
            () -> AttachmentType.builder(HomeTeleportData::createDefault).serialize(HomeTeleportData.CODEC).copyOnDeath().build());
    *///?}

    private NeoForgeHomeTeleport() {
    }

    static void init(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
        //? if <26.1 {
        /*NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) ->
                HomeTeleportService.onDamage(event.getEntity(), event.getNewDamage()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
            if (event.getEntity() instanceof ServerPlayer watcher) {
                HomeTeleportService.onStartTracking(event.getTarget(), watcher);
            }
        });
        *///?}
    }
}
