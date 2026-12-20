package io.github.ike2117.wildycraft.prayer.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Loader-specific pieces of the Prayer system: the per-player data attachment (Fabric Data Attachment API or NeoForge
 * attachment types) and the dedicated Tome accessory slot (Trinkets Updated on Fabric, Curios on NeoForge).
 */
public final class PrayerPlatform {
    private PrayerPlatform() {
    }

    /** The player's Prayer data, created with defaults on first access. Never null. */
    @ExpectPlatform
    public static PrayerData getPrayerData(Player player) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /** Whether a prayer book is in the player's Tome slot, read on the server. */
    @ExpectPlatform
    public static boolean isPrayerBookEquipped(Player player) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /**
     * Moves one book from {@code stack} into the player's empty Tome slot. Returns false, leaving the stack alone, if
     * the slot is missing or occupied.
     */
    @ExpectPlatform
    public static boolean tryEquipPrayerBook(ServerPlayer player, ItemStack stack) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /** Empties the Tome slot and returns what was in it (empty if nothing). */
    @ExpectPlatform
    public static ItemStack unequipPrayerBook(ServerPlayer player) {
        throw new AssertionError("Replaced by the platform implementation");
    }
}
