package io.github.ike2117.wildycraft.world.teleport;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportSpots.Body;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportSpots.Destination;
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportNetwork;
import io.github.ike2117.wildycraft.world.teleport.platform.HomeTeleportPlatform;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.InteractionResult;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The home teleport as the server runs it. A cast is a timer on the player's own data that anything can break off; the
 * lift and the turning that players see are only drawn, so whoever casts stands on the ground all the time.
 */
public final class HomeTeleportService {
    /** Like an ender pearl's, on every copy of the book at once. */
    public static final int COOLDOWN_TICKS = 6000;
    private static final String MESSAGE = "message.wildycraft.chronicle.";
    /** The reader may still slide to a halt after they start; then the circle's middle is where they stand. */
    private static final int SETTLE_TICKS = 10;
    /** Clients that fell behind hear how far it is while the reader sits still, so that nobody sees them catch up. */
    private static final int CHECK_TICK = 145;
    private static final double SETTLE_DISTANCE = 1.5;
    private static final double MAX_DISTANCE = 0.25;
    private static final double MAX_DROP = 0.5;
    private static final double MAX_STRAY = 2;
    /** When the place at the other end starts to load, after which it stays loaded for 15 seconds. */
    private static final int PRELOAD_TICK = 40;
    private static final int PRELOAD_RADIUS = 3;
    /** A client that is still loading by then sees the arrival later than everybody else. */
    private static final int MAX_LOAD_WAIT_TICKS = 100;
    private static final int REST_TICKS = 10;
    /** Room above a standing player's head, for the figure that rises. */
    private static final double HEADROOM = 0.2;
    private static final int TICKS_PER_SECOND = 20;
    private static final int SECONDS_PER_MINUTE = 60;
    private static final Set<String> BARRED = HomeTeleportSettings.barredDimensions();

    private HomeTeleportService() {
    }

    public static void register() {
        TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof ServerPlayer serverPlayer) {
                serverTick(serverPlayer);
            }
        });
        //? if >=1.21 {
        PlayerEvent.PLAYER_RESPAWN.register((player, conqueredEnd, reason) -> onRespawn(player, conqueredEnd));
        //?} else {
        /*PlayerEvent.PLAYER_RESPAWN.register(HomeTeleportService::onRespawn);
        *///?}
        PlayerEvent.CHANGE_DIMENSION.register(HomeTeleportService::onChangeDimension);
        PlayerEvent.PLAYER_QUIT.register(player -> cancel(player, data(player)));
        EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                cancel(player, data(player));
            }
            return EventResult.pass();
        });
        InteractionEvent.LEFT_CLICK_BLOCK.register((player, hand, pos, face) -> {
            // Before 1.21, Architectury also passes on the end of mining and its abort. ForgeHomeTeleport listens instead.
            //? if >=1.21 {
            onAttack(player);
            //?}
            //? if >=26.1 {
            return InteractionResult.PASS;
            //?} else {
            /*return EventResult.pass();
            *///?}
        });
        //? if >=26.1 {
        EntityEvent.START_TRACKING.register(HomeTeleportService::onStartTracking);
        EntityEvent.LIVING_DAMAGE_POST.register((entity, source, original, dealt, blocked) -> onDamage(entity, dealt));
        //?}
    }

    public static HomeTeleportData data(ServerPlayer player) {
        return HomeTeleportPlatform.getData(player);
    }

    // ---- Starting ----

    /** Begins a cast; false, after telling the player why, if they cannot. */
    static boolean start(ServerPlayer player, InteractionHand hand) {
        HomeTeleportData data = data(player);
        long now = gameTime(player);
        if (data.phase() != HomeTeleportPhase.IDLE || now < data.restUntil()) {
            return false;
        }
        Component refusal = refusal(player, data, now, BARRED);
        if (refusal != null) {
            ServerCompat.overlay(player, refusal);
            return false;
        }
        data.begin(HomeTeleportPhase.CASTING);
        // Unlike the game time, this goes on while the game is frozen. Nobody can start two casts in one tick.
        data.setCastId(ServerCompat.level(player).getServer().getTickCount());
        data.hold(hand, ServerCompat.selectedSlot(player));
        data.anchor(player);
        HomeTeleportNetwork.broadcast(player, data);
        return true;
    }

    @Nullable
    private static Component refusal(ServerPlayer player, HomeTeleportData data, long now, Set<String> barred) {
        ServerLevel level = ServerCompat.level(player);
        ServerLevel gielinor = gielinor(player);
        if (gielinor == null) {
            return message("no_gielinor");
        }
        if (HomeTeleportSpots.isWayBarred(level, gielinor, barred)) {
            return message(HomeTeleportSpots.isBarred(level, barred) ? "barred" : "barred_gielinor");
        }
        int left = cooldownLeft(player, data, now);
        if (left > 0) {
            int seconds = (left + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            return Component.translatable(MESSAGE + "cooldown",
                    String.format("%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE));
        }
        if (!isStill(player) || !player.onGround()) {
            return message("ground");
        }
        AABB box = player.getBoundingBox();
        return level.noCollision(player, box.setMaxY(box.minY + Body.of(player).height() + HEADROOM)) ? null : message("room");
    }

    private static Component message(String key) {
        return Component.translatable(MESSAGE + key);
    }

    /** Whether the player is on their own two feet, out of water and of whatever would hurt or take them. */
    private static boolean isStill(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping() || player.isFallFlying()
                || player.isSwimming() || player.isInWater() || player.isInLava()) {
            return false;
        }
        BlockState feet = player.level().getBlockState(player.blockPosition());
        return !feet.is(BlockTags.FIRE) && !feet.is(Blocks.POWDER_SNOW) && !feet.is(BlockTags.PORTALS) && !feet.is(Blocks.END_GATEWAY);
    }

    // ---- While it lasts ----

    private static void serverTick(ServerPlayer player) {
        HomeTeleportData data = data(player);
        reconcileCooldown(player, data);
        if (data.phase() == HomeTeleportPhase.IDLE) {
            return;
        }
        data.count();
        if (data.phase() != HomeTeleportPhase.CASTING
                && data.distanceToSqr(player) > MAX_STRAY * MAX_STRAY) {
            // Something took them out of the circle they arrived in.
            cancel(player, data);
            return;
        }
        if (data.phase() == HomeTeleportPhase.CASTING) {
            cast(player, data);
        } else if (data.phase() == HomeTeleportPhase.HOLDING && data.phaseTicks() >= MAX_LOAD_WAIT_TICKS) {
            arrive(player, data);
        } else if (data.phase() == HomeTeleportPhase.ARRIVING && data.phaseTicks() >= HomeTeleportPhase.ARRIVAL_TICKS) {
            // The clients know how long it takes, so nobody has to tell them.
            data.begin(HomeTeleportPhase.IDLE);
        }
    }

    private static void cast(ServerPlayer player, HomeTeleportData data) {
        if (data.phaseTicks() == SETTLE_TICKS) {
            settle(player, data);
            HomeTeleportNetwork.broadcast(player, data);
        } else if (data.phaseTicks() == CHECK_TICK) {
            HomeTeleportNetwork.broadcast(player, data);
        }
        if (isBroken(player, data)) {
            cancel(player, data);
        } else if (data.phaseTicks() == PRELOAD_TICK) {
            preload(player, data);
        } else if (data.phaseTicks() >= HomeTeleportPhase.CAST_TICKS) {
            travel(player, data, BARRED);
        }
    }

    /** Puts the middle of the circle under a player who was still moving. */
    private static void settle(ServerPlayer player, HomeTeleportData data) {
        double moved = data.distanceToSqr(player);
        if (moved < 1.0E-6 || moved > SETTLE_DISTANCE * SETTLE_DISTANCE || !player.onGround()) {
            return;
        }
        data.moveAnchor(player);
    }

    private static boolean isBroken(ServerPlayer player, HomeTeleportData data) {
        if (!isStill(player) || player.isUsingItem() || player.containerMenu != player.inventoryMenu) {
            return true;
        }
        if (!isChronicle(player.getItemInHand(data.hand())) || ServerCompat.selectedSlot(player) != data.slot()) {
            return true;
        }
        double far = data.phaseTicks() < SETTLE_TICKS ? SETTLE_DISTANCE : MAX_DISTANCE;
        return data.horizontalDistanceToSqr(player) > far * far || data.heightFrom(player) > MAX_DROP;
    }

    private static boolean isChronicle(ItemStack stack) {
        return stack.is(HomeTeleportContent.CHRONICLE.get());
    }

    /** Ends the teleport where it is, and tells everybody who sees it. Nothing happens if there is none. */
    private static void cancel(ServerPlayer player, HomeTeleportData data) {
        if (data.phase() == HomeTeleportPhase.IDLE) {
            return;
        }
        if (data.phase() == HomeTeleportPhase.CASTING) {
            data.restUntil(gameTime(player) + REST_TICKS);
        }
        data.begin(HomeTeleportPhase.IDLE);
        HomeTeleportNetwork.broadcast(player, data);
    }

    /** Its client asks to stop, as when the player moves. Once they have arrived this only gives them back control early. */
    public static void onCancelRequest(ServerPlayer player) {
        HomeTeleportData data = data(player);
        if (data.phase() == HomeTeleportPhase.CASTING || data.phase() == HomeTeleportPhase.ARRIVING) {
            cancel(player, data);
        }
    }

    // ---- Travel ----

    private static boolean isOutbound(ServerPlayer player) {
        return ServerCompat.level(player).dimension() != GielinorWorld.GIELINOR;
    }

    @Nullable
    private static ServerLevel gielinor(ServerPlayer player) {
        return ServerCompat.level(player).getServer().getLevel(GielinorWorld.GIELINOR);
    }

    /** Has the other end ready by the time they get there, without holding up the server. */
    private static void preload(ServerPlayer player, HomeTeleportData data) {
        ServerLevel level = gielinor(player);
        BlockPos arrival = level == null ? BlockPos.ZERO : HomeTeleportSpots.aroundArrival(level);
        int chunkX = arrival.getX() >> 4;
        int chunkZ = arrival.getZ() >> 4;
        HomeTeleportData.SavedReturn saved = data.returnPoint();
        if (!isOutbound(player) && saved != null) {
            level = HomeTeleportSpots.savedLevel(ServerCompat.level(player).getServer(), saved, BARRED);
            chunkX = Mth.floor(saved.x()) >> 4;
            chunkZ = Mth.floor(saved.z()) >> 4;
        } else if (!isOutbound(player)) {
            return;
        }
        // Nobody arrives beyond the border, which may have moved since they left.
        if (level != null && HomeTeleportSpots.isChunkInBounds(level, chunkX, chunkZ)) {
            preload(level, chunkX, chunkZ);
        }
    }

    /** The chunks around one, but none that lie beyond the border. */
    private static void preload(ServerLevel level, int chunkX, int chunkZ) {
        int far = PRELOAD_RADIUS;
        if (HomeTeleportSpots.areChunksInBounds(level, chunkX - far, chunkZ - far, chunkX + far, chunkZ + far)) {
            hold(level, new ChunkPos(chunkX, chunkZ), far);
            return;
        }
        for (int x = chunkX - far; x <= chunkX + far; x++) {
            for (int z = chunkZ - far; z <= chunkZ + far; z++) {
                if (HomeTeleportSpots.isChunkInBounds(level, x, z)) {
                    hold(level, new ChunkPos(x, z), 0);
                }
            }
        }
    }

    private static void hold(ServerLevel level, ChunkPos chunk, int radius) {
        //? if >=26.1 {
        level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunk, radius);
        //?} else {
        /*level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, radius, chunk.getWorldPosition());
        *///?}
    }

    /** Where the cast leads, asked when it is over, as data packs may have barred a dimension meanwhile. Null if it cannot lead anywhere. */
    @Nullable
    private static Destination destination(ServerPlayer player, HomeTeleportData data, Set<String> barred) {
        if (!isOutbound(player)) {
            return HomeTeleportSpots.back(player, data.returnPoint(), barred);
        }
        ServerLevel gielinor = gielinor(player);
        if (gielinor == null || HomeTeleportSpots.isWayBarred(ServerCompat.level(player), gielinor, barred)) {
            return null;
        }
        return HomeTeleportSpots.arrival(gielinor, Body.of(player), data.anchorYaw(), player.getXRot());
    }

    private static void travel(ServerPlayer player, HomeTeleportData data, Set<String> barred) {
        boolean outbound = isOutbound(player);
        Destination to = destination(player, data, barred);
        if (to == null) {
            // Nothing is used up: the way back and the cooldown stay as they are.
            WildycraftMod.LOGGER.info("The Chronicle found no safe place to take {} to", player);
            ServerCompat.overlay(player, message(outbound ? "no_gielinor" : "no_return"));
            cancel(player, data);
            return;
        }
        HomeTeleportData.SavedReturn from = data.here(HomeTeleportSpots.id(ServerCompat.level(player)));
        if (!move(player, data, to)) {
            // Another mod may forbid it.
            ServerCompat.overlay(player, message("refused"));
            cancel(player, data);
            return;
        }
        data.setReturnPoint(outbound ? from : null);
        if (!player.isCreative()) {
            data.setCooldownUntil(gameTime(player) + COOLDOWN_TICKS);
        }
        data.begin(HomeTeleportPhase.HOLDING);
        data.anchor(player);
        HomeTeleportNetwork.broadcast(player, data);
    }

    private static boolean move(ServerPlayer player, HomeTeleportData data, Destination to) {
        data.setTravelling(true);
        try {
            //? if >=26.1 {
            player.teleportTo(to.level(), to.x(), to.y(), to.z(), Set.of(), to.yaw(), to.pitch(), true);
            //?} else {
            /*player.teleportTo(to.level(), to.x(), to.y(), to.z(), to.yaw(), to.pitch());
            *///?}
        } finally {
            data.setTravelling(false);
        }
        player.resetFallDistance();
        // 1.20.1 leaves this out. The game would then put them back at their old coordinates, in the new dimension, as this tick ends.
        player.connection.resetPosition();
        return ServerCompat.level(player) == to.level();
    }

    /** The player's own game shows the place now. */
    public static void onReady(ServerPlayer player) {
        HomeTeleportData data = data(player);
        if (data.phase() == HomeTeleportPhase.HOLDING) {
            arrive(player, data);
        }
    }

    /**
     * Nobody hears more of it after this. Watchers and the player's own game begin to show it at the same moment and go on in
     * real time. After a lag spike the server's own count runs ahead of both, and telling watchers of it would only take them
     * away from what the player sees.
     */
    private static void arrive(ServerPlayer player, HomeTeleportData data) {
        data.begin(HomeTeleportPhase.ARRIVING);
        HomeTeleportNetwork.broadcast(player, data);
    }

    // ---- Cooldown ----

    /** The overworld's age, which no command turns back. */
    private static long gameTime(ServerPlayer player) {
        MinecraftServer server = ServerCompat.level(player).getServer();
        return server.overworld().getGameTime();
    }

    /** What is left of the cooldown for this player now. Creative mode neither has one nor ends one from survival. */
    private static int cooldownLeft(ServerPlayer player, HomeTeleportData data, long now) {
        long left = data.cooldownUntil() - now;
        if (left > COOLDOWN_TICKS) {
            // The world is an older copy than the player.
            data.setCooldownUntil(now + COOLDOWN_TICKS);
            left = COOLDOWN_TICKS;
        }
        return player.isCreative() || left <= 0 ? 0 : (int) left;
    }

    /**
     * Shows the cooldown on the item as the game shows an ender pearl's. The game forgets cooldowns when a player leaves,
     * dies or, on the client, changes dimension, and holds creative players to them too.
     */
    private static void reconcileCooldown(ServerPlayer player, HomeTeleportData data) {
        long now = gameTime(player);
        int left = cooldownLeft(player, data, now);
        long until = left == 0 ? 0 : data.cooldownUntil();
        if (until == data.shownCooldown()) {
            return;
        }
        data.shownCooldown(until);
        var cooldowns = player.getCooldowns();
        //? if >=26.1 {
        var group = HomeTeleportContent.CHRONICLE.getId();
        if (left == 0) {
            cooldowns.removeCooldown(group);
        } else {
            cooldowns.addCooldown(group, left);
        }
        //?} else {
        /*if (left == 0) {
            cooldowns.removeCooldown(HomeTeleportContent.CHRONICLE.get());
        } else {
            cooldowns.addCooldown(HomeTeleportContent.CHRONICLE.get(), left);
        }
        *///?}
    }

    // ---- Events ----

    /** Death loses the way back but not the cooldown. */
    private static void onRespawn(ServerPlayer player, boolean conqueredEnd) {
        if (!conqueredEnd) {
            data(player).setReturnPoint(null);
        }
    }

    private static void onChangeDimension(ServerPlayer player, ResourceKey<Level> from, ResourceKey<Level> to) {
        HomeTeleportData data = data(player);
        data.shownCooldown(0);
        if (data.isTravelling()) {
            return;
        }
        cancel(player, data);
        if (from == GielinorWorld.GIELINOR && to != GielinorWorld.GIELINOR) {
            data.setReturnPoint(null);
        }
    }

    /** A player attacks something or begins to mine, whatever their own game thinks of it. */
    public static void onAttack(Player player) {
        if (player instanceof ServerPlayer attacker) {
            HomeTeleportData data = data(attacker);
            if (data.phase() == HomeTeleportPhase.CASTING) {
                cancel(attacker, data);
            }
        }
    }

    /** A hit got through. Architectury tells of it from 26.1; before that the loader modules and a mixin do. */
    public static void onDamage(Entity entity, float dealt) {
        if (dealt > 0 && entity instanceof ServerPlayer player) {
            cancel(player, data(player));
        }
    }

    /** A watcher started to see an entity. Architectury tells of it from 26.1; before that the loader modules do. */
    public static void onStartTracking(Entity entity, ServerPlayer watcher) {
        if (entity instanceof ServerPlayer target) {
            HomeTeleportData data = data(target);
            // While they are moved, the data is still about the place they left. Word of the new one follows in the same tick.
            if (data.phase() != HomeTeleportPhase.IDLE && !data.isTravelling()) {
                HomeTeleportNetwork.send(watcher, target, data);
            }
        }
    }
}
