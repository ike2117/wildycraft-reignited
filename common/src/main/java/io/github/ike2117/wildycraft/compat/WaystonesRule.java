package io.github.ike2117.wildycraft.compat;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * What the Waystones mod may do, if it is there: warp anywhere within Gielinor and anywhere outside of it, but not across the
 * border. The Chronicle is the way in and out. Each loader's WaystonesHook asks this; nothing here needs that mod.
 */
public final class WaystonesRule {
    public static final String MOD_ID = "waystones";
    /** The scroll that opens a portal, which later versions of Waystones have. */
    public static final String PORTAL_SCROLL = "waystones:portal_scroll";
    private static final String MESSAGE = "message.wildycraft.waystones.";

    private WaystonesRule() {
    }

    /** Whether a warp would lead into Gielinor or out of it. */
    public static boolean crossesBorder(ResourceKey<Level> from, ResourceKey<Level> to) {
        return from != to && (from == GielinorWorld.GIELINOR || to == GielinorWorld.GIELINOR);
    }

    /**
     * Whether to stop a warp of this traveller. One without a traveller or a destination should not exist, and is stopped too, as
     * nobody can tell which side it is for.
     */
    public static boolean stops(@Nullable Entity traveller, @Nullable ResourceKey<Level> to) {
        if (traveller == null || to == null) {
            WildycraftMod.LOGGER.error("Stopped a warp of Waystones without a traveller or a destination: {} to {}", traveller, to);
            return true;
        }
        Level from = traveller.level();
        return crossesBorder(from.dimension(), to);
    }

    /** Tells a traveller, and whoever rides on it, why nothing happens. */
    public static void explain(@Nullable Entity traveller) {
        if (traveller == null) {
            return;
        }
        tell(traveller);
        for (Entity rider : traveller.getIndirectPassengers()) {
            tell(rider);
        }
    }

    private static void tell(Entity traveller) {
        if (!(traveller instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = ServerCompat.level(player);
        MinecraftServer server = level.getServer();
        // Waystones puts an empty message there as soon as it hears that a warp is off, so this one has to come after that.
        TickTask later = new TickTask(server.getTickCount(), () -> ServerCompat.overlay(player, Component.translatable(MESSAGE + "border")));
        //? if >=26.1 {
        server.schedule(later);
        //?} else {
        /*server.tell(later);
        *///?}
    }

    /** Tells a player why the menu of a portal scroll lacks some waystones. In the chat, as the menu covers the rest. */
    public static void explainPortals(@Nullable Player player) {
        if (player instanceof ServerPlayer reader) {
            reader.sendSystemMessage(Component.translatable(MESSAGE + "portal"));
        }
    }
}
