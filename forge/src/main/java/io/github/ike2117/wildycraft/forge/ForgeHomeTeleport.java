package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.forge.mixin.CapabilityProviderInvoker;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportService;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityDispatcher;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Forge registration for the home teleport: a player capability saved with the player and copied on respawn, and who
 * starts to see whom. Damage comes from the common PlayerMixin, as Forge's own event fires before health is reduced.
 */
public final class ForgeHomeTeleport {
    static final Capability<HomeTeleportData> DATA = CapabilityManager.get(new CapabilityToken<>() {
    });
    private static final ResourceLocation KEY = WildycraftMod.id("home_teleport");

    private ForgeHomeTeleport() {
    }

    static void init(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.register(HomeTeleportData.class));
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class, ForgeHomeTeleport::onAttachCapabilities);
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.Clone event) -> get(event.getEntity()).copyFrom(get(event.getOriginal())));
        MinecraftForge.EVENT_BUS.addListener(ForgeHomeTeleport::onStartTracking);
        MinecraftForge.EVENT_BUS.addListener(ForgeHomeTeleport::onLeftClickBlock);
    }

    /**
     * The player's data, also while the player is dead or between two worlds, when Forge no longer hands out their
     * capabilities. A detached default only if the capability was never attached, which should not happen.
     */
    public static HomeTeleportData get(Player player) {
        LazyOptional<HomeTeleportData> capability = player.getCapability(DATA);
        if (!capability.isPresent()) {
            CapabilityDispatcher attached = ((CapabilityProviderInvoker) player).wildycraft$getCapabilities();
            capability = attached == null ? LazyOptional.empty() : attached.getCapability(DATA, null);
        }
        if (capability.isPresent()) {
            return capability.orElseThrow(IllegalStateException::new);
        }
        WildycraftMod.LOGGER.error("No home teleport capability on {}", player);
        return HomeTeleportData.createDefault();
    }

    private static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(KEY, new Provider());
        }
    }

    /** Only beginning to mine is an attack; a late end or abort of earlier mining is not. */
    private static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) {
            HomeTeleportService.onAttack(event.getEntity());
        }
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher) {
            HomeTeleportService.onStartTracking(event.getTarget(), watcher);
        }
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final HomeTeleportData data = HomeTeleportData.createDefault();
        private final LazyOptional<HomeTeleportData> optional = LazyOptional.of(() -> data);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            return DATA.orEmpty(capability, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return HomeTeleportData.CODEC.encodeStart(NbtOps.INSTANCE, data)
                    .resultOrPartial(error -> WildycraftMod.LOGGER.error("Could not save home teleport data: {}", error))
                    .filter(CompoundTag.class::isInstance)
                    .map(CompoundTag.class::cast)
                    .orElseGet(CompoundTag::new);
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            HomeTeleportData.CODEC.parse(NbtOps.INSTANCE, tag)
                    .resultOrPartial(error -> WildycraftMod.LOGGER.error("Could not load home teleport data: {}", error))
                    .ifPresent(data::copyFrom);
        }
    }
}
