package io.github.ike2117.wildycraft.network;

import io.github.ike2117.wildycraft.menu.RsInventoryMenu;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.player.WildyExtendedInventory;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The two packets of the Runescape inventory, shared by every loader; each loader registers {@link RsInventorySyncPayload}
 * and {@link OpenRsInventoryPayload} on its own network and calls the handlers here on the game thread.
 */
public final class WildyNetworking {
    private WildyNetworking() {
    }

    /** The current Runescape inventory of {@code player}, as a packet. */
    public static RsInventorySyncPayload syncPayload(Player player) {
        WildyPlayerState state = WildyPlayerState.of(player);
        List<ItemStack> stacks = new ArrayList<>(WildyExtendedInventory.SIZE);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            stacks.add(state.item(slot).copy());
        }
        return new RsInventorySyncPayload(player.getId(), stacks);
    }

    /** Sends the Runescape inventory of {@code player} to them and to every player tracking them. */
    public static void sendToTrackingAndSelf(ServerPlayer player) {
        PlatformServices.INSTANCE.sendToTrackingAndSelf(player, syncPayload(player));
    }

    /** Sends the Runescape inventory of {@code tracked} to {@code target}, who just started tracking them. */
    public static void sendTo(ServerPlayer target, Player tracked) {
        PlatformServices.INSTANCE.sendToPlayer(target, syncPayload(tracked));
    }

    public static void enqueueOpen(ServerPlayer player) {
        player.level().getServer().execute(() -> handleOpen(player));
    }

    /** Server, on the game thread: a player asked to open their Runescape inventory. */
    public static void handleOpen(ServerPlayer player) {
        if (!player.isAlive() || player.isRemoved() || player.isSpectator()) {
            return;
        }
        player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) ->
                new RsInventoryMenu(containerId, inventory), RsInventoryMenu.TITLE));
    }
}
