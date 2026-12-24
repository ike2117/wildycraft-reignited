package io.github.ike2117.wildycraft.prayer;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} elif >=1.21 {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
//? if <1.21 {
/*import java.nio.charset.StandardCharsets;
import java.util.UUID;
*///?}

/**
 * Server-authoritative Prayer state changes: activation, presets, drain, effects and syncing. Every entry point runs
 * on the server thread. Points are synced when their integer value changes, never every tick.
 */
public final class PrayerService {
    //? if >=26.1 {
    public static final Identifier MELEE_MODIFIER = WildycraftMod.id("prayer_melee_damage");
    //?} elif >=1.21 {
    /*public static final ResourceLocation MELEE_MODIFIER = WildycraftMod.id("prayer_melee_damage");
    *///?} else {
    /*public static final UUID MELEE_MODIFIER =
            UUID.nameUUIDFromBytes("wildycraft:prayer_melee_damage".getBytes(StandardCharsets.UTF_8));
    *///?}
    /** Ticks between Tome slot checks that back up the accessory mods' equip callbacks. */
    private static final int BOOK_CHECK_INTERVAL = 10;
    private static final double TICKS_PER_MINUTE = 1200.0;

    /** Why prayers were turned off; decides the sound and message. */
    public enum Reason {
        TOGGLED, EMPTY_PRESET, DEPLETED, BOOK_REMOVED, DEATH, REDEMPTION, SPECTATOR
    }

    private PrayerService() {
    }

    public static PrayerData data(ServerPlayer player) {
        return PrayerPlatform.getPrayerData(player);
    }

    // ---- Client requests ----

    /** Handles a validated-on-arrival client request; every action needs a living, non-spectator player with the book. */
    public static void handleAction(ServerPlayer player, PrayerActionPayload payload) {
        PrayerData data = data(player);
        if (!player.isAlive() || player.isSpectator()) {
            PrayerNetwork.sync(player);
            return;
        }
        refreshBook(player, data, false);
        if (!data.bookEquipped()) {
            ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.no_book")
                    .withStyle(ChatFormatting.RED));
            PrayerNetwork.sync(player);
            return;
        }
        switch (payload.action()) {
            case PrayerActionPayload.TOGGLE_ACTIVE -> toggle(player, data);
            case PrayerActionPayload.CYCLE_PRESET -> selectPreset(player, data, data.selectedPreset() + Integer.signum(payload.index()));
            case PrayerActionPayload.SELECT_PRESET -> selectPresetChecked(player, data, payload.index());
            case PrayerActionPayload.UPDATE_PRESET -> updatePreset(player, data, payload.index(), payload.name(), payload.mask());
            default -> WildycraftMod.LOGGER.warn("Ignoring unknown prayer action {} from {}", payload.action(),
                    player.getScoreboardName());
        }
    }

    public static void toggle(ServerPlayer player, PrayerData data) {
        if (data.active()) {
            deactivate(player, data, Reason.TOGGLED);
        } else {
            tryActivate(player, data);
        }
    }

    /** Turns the selected preset on if the player has points and the preset has a usable prayer. */
    public static boolean tryActivate(ServerPlayer player, PrayerData data) {
        if (data.points() <= 0) {
            ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.no_points")
                    .withStyle(ChatFormatting.RED));
            playSound(player, SoundEvents.BEACON_DEACTIVATE, 0.6F);
            PrayerNetwork.sync(player);
            return false;
        }
        if (data.activeMask() == 0) {
            ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.empty_preset",
                    data.presetName(data.selectedPreset()))
                    .withStyle(ChatFormatting.YELLOW));
            PrayerNetwork.sync(player);
            return false;
        }
        data.setActive(true);
        data.resetRapidHeal();
        refreshEffects(player, data);
        playSound(player, SoundEvents.BEACON_POWER_SELECT, 1.4F);
        PrayerNetwork.sync(player);
        return true;
    }

    private static void selectPresetChecked(ServerPlayer player, PrayerData data, int index) {
        if (index < 0 || index >= PrayerData.PRESETS) {
            WildycraftMod.LOGGER.warn("Ignoring prayer preset {} from {}", index, player.getScoreboardName());
            return;
        }
        selectPreset(player, data, index);
    }

    /** Selects a preset (wrapping 0-4); while active, its prayers replace the old ones immediately. */
    public static void selectPreset(ServerPlayer player, PrayerData data, int index) {
        data.setSelectedPreset(index);
        if (data.active() && data.activeMask() == 0) {
            deactivate(player, data, Reason.EMPTY_PRESET);
            return;
        }
        refreshEffects(player, data);
        playSound(player, SoundEvents.BOOK_PAGE_TURN, 1.0F);
        PrayerNetwork.sync(player);
    }

    /** Saves a preset after sanitizing its name and mask; applies live if it is the active one. */
    public static void updatePreset(ServerPlayer player, PrayerData data, int index, String name, int mask) {
        if (index < 0 || index >= PrayerData.PRESETS) {
            WildycraftMod.LOGGER.warn("Ignoring prayer preset {} from {}", index, player.getScoreboardName());
            return;
        }
        data.setPreset(index, name, PrayerRules.sanitizeMask(mask, data.level()));
        if (data.active() && index == data.selectedPreset() && data.activeMask() == 0) {
            deactivate(player, data, Reason.EMPTY_PRESET);
            return;
        }
        refreshEffects(player, data);
        PrayerNetwork.sync(player);
    }

    /** Turns prayers off and removes their effects. */
    public static void deactivate(ServerPlayer player, PrayerData data, Reason reason) {
        boolean wasActive = data.active();
        data.setActive(false);
        refreshEffects(player, data);
        if (wasActive) {
            announceDeactivation(player, reason);
        }
        PrayerNetwork.sync(player);
    }

    private static void announceDeactivation(ServerPlayer player, Reason reason) {
        switch (reason) {
            case DEPLETED -> {
                ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.depleted")
                        .withStyle(ChatFormatting.RED));
                playSound(player, SoundEvents.RESPAWN_ANCHOR_DEPLETE, 1.0F);
            }
            case BOOK_REMOVED -> ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.book_removed")
                    .withStyle(ChatFormatting.YELLOW));
            case EMPTY_PRESET -> ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.empty_preset",
                    data(player).presetName(data(player).selectedPreset())).withStyle(ChatFormatting.YELLOW));
            case DEATH, REDEMPTION, SPECTATOR -> {
            }
            case TOGGLED -> playSound(player, SoundEvents.BEACON_DEACTIVATE, 1.4F);
        }
    }

    // ---- Effects ----

    /**
     * Brings attribute modifiers and the overhead icon in line with the prayers in effect. Only this mod's own
     * modifier ids are touched.
     */
    public static void refreshEffects(ServerPlayer player, PrayerData data) {
        int mask = data.effectiveMask();
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) {
            WildycraftMod.LOGGER.error("Player {} has no attack damage attribute", player.getScoreboardName());
        } else {
            float bonus = PrayerRules.meleeDamage(mask, data.level());
            if (bonus > 0.0F) {
                //? if >=1.21 {
                attack.addOrUpdateTransientModifier(new AttributeModifier(MELEE_MODIFIER, bonus,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                //?} else {
                /*attack.removeModifier(MELEE_MODIFIER);
                attack.addTransientModifier(new AttributeModifier(MELEE_MODIFIER, "Prayer melee damage", bonus,
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
                *///?}
            } else {
                attack.removeModifier(MELEE_MODIFIER);
            }
        }
        PrayerCombat.refreshApothicCrit(player, data);
        int overhead = PrayerRules.overhead(mask);
        if (overhead != data.overhead()) {
            data.setOverhead(overhead);
            PrayerNetwork.broadcastOverhead(player, overhead);
        }
    }

    // ---- Ticking ----

    /** Per-tick work for one player: the Tome slot guard, drain and Rapid Heal. Allocation-free except the guard. */
    public static void serverTick(ServerPlayer player) {
        if (player.isRemoved()) {
            // Dead or in the End credits. The connection still ticks the player, but the Tome slot may read empty.
            return;
        }
        PrayerData data = data(player);
        if (data.buryCooldownTicks() > 0) {
            data.setBuryCooldownTicks(data.buryCooldownTicks() - 1);
        }
        if (player.tickCount % BOOK_CHECK_INTERVAL == 0) {
            refreshBook(player, data, false);
        }
        if (data.clearCritScopes()) {
            PrayerCombat.refreshApothicCrit(player, data);
        }
        PrayerCombat.refreshArmorCrit(player, data); // Catches what no equipment change tells of, such as /attribute.
        if (!data.active() || !player.isAlive()) {
            return;
        }
        if (player.isSpectator()) {
            deactivate(player, data, Reason.SPECTATOR);
            return;
        }
        int mask = data.activeMask();
        if (mask == 0) {
            deactivate(player, data, Reason.EMPTY_PRESET);
            return;
        }
        drain(player, data, drainPerTick(player, mask, data.level()));
        if (data.active() && PrayerRules.has(mask, PrayerSlot.RAPID_HEAL)) {
            PrayerCombat.tickRapidHeal(player, data);
        }
    }

    /** Points a mask drains per tick for this player, after their Prayer bonus. Allocation-free. */
    public static double drainPerTick(ServerPlayer player, int mask, int level) {
        return PrayerRules.effectiveDrainPerMinute(mask, level, PrayerBonus.value(player)) / TICKS_PER_MINUTE;
    }

    /**
     * Restores up to {@code amount} points (never above the level) and syncs; returns how many were restored. Used by
     * prayer potions and Prayer Regeneration. The fractional drain is kept, as OSRS restores do not reset it.
     */
    public static int restorePoints(ServerPlayer player, int amount) {
        if (amount <= 0) {
            return 0;
        }
        PrayerData data = data(player);
        int before = data.points();
        data.setPoints(before + amount);
        int restored = data.points() - before;
        if (restored > 0) {
            PrayerNetwork.sync(player);
        }
        return restored;
    }

    /** Adds drain to the fractional accumulator and takes whole points from it; turns prayers off at zero. */
    public static void drain(ServerPlayer player, PrayerData data, double amount) {
        double total = data.drainAccumulator() + amount;
        if (total < 1.0) {
            data.setDrainAccumulator(total);
            return;
        }
        int whole = (int) Math.floor(total);
        data.setPoints(data.points() - whole);
        data.setDrainAccumulator(total - whole);
        if (data.points() <= 0) {
            data.setDrainAccumulator(0.0);
            deactivate(player, data, Reason.DEPLETED);
            return;
        }
        PrayerNetwork.sync(player);
    }

    // ---- Lifecycle ----

    /** Called by the accessory mods when the Tome slot changes, and by the periodic guard. */
    public static void onBookChanged(ServerPlayer player) {
        refreshBook(player, data(player), true);
    }

    /**
     * Called by the accessory mods as the book leaves the Tome slot, possibly before the slot reads empty: prayers stop
     * at once. The periodic guard corrects the flag if another book is still equipped.
     */
    public static void onBookRemoved(ServerPlayer player) {
        PrayerData data = data(player);
        data.setBookEquipped(false);
        deactivate(player, data, Reason.BOOK_REMOVED);
    }

    private static void refreshBook(ServerPlayer player, PrayerData data, boolean forceSync) {
        boolean equipped = PrayerPlatform.isPrayerBookEquipped(player);
        if (equipped == data.bookEquipped()) {
            if (forceSync) {
                PrayerNetwork.sync(player);
            }
            return;
        }
        data.setBookEquipped(equipped);
        if (!equipped && data.active()) {
            deactivate(player, data, Reason.BOOK_REMOVED);
            return;
        }
        PrayerNetwork.sync(player);
    }

    /** Join, respawn and dimension change: re-derive everything and resend it. */
    public static void resync(ServerPlayer player) {
        PrayerData data = data(player);
        data.setBookEquipped(PrayerPlatform.isPrayerBookEquipped(player));
        if (data.active() && (!data.bookEquipped() || data.points() <= 0)) {
            data.setActive(false);
        }
        data.setOverhead(-1);
        refreshEffects(player, data);
        PrayerNetwork.sync(player);
    }

    // ---- Shared helpers ----

    static void playSound(ServerPlayer player, SoundEvent sound, float pitch) {
        ServerCompat.level(player).playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.8F, pitch);
    }

    // Not recursion: an overload for sounds that are registry holders on some versions; it calls the SoundEvent one.
    @SuppressWarnings("checkstyle:r1recursion")
    static void playSound(ServerPlayer player, Holder<SoundEvent> sound, float pitch) {
        playSound(player, sound.value(), pitch);
    }
}
