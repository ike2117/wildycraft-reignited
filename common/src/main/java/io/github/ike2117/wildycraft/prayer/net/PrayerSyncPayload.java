package io.github.ike2117.wildycraft.prayer.net;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import net.minecraft.network.FriendlyByteBuf;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** Server to client: the receiving player's complete Prayer state. */
//? if >=1.21 {
public record PrayerSyncPayload(double xp, int points, double drain, boolean active, int selected, boolean bookEquipped,
                                String[] names, int[] masks) implements CustomPacketPayload {
//?} else {
/*public record PrayerSyncPayload(double xp, int points, double drain, boolean active, int selected, boolean bookEquipped,
                                String[] names, int[] masks) {
*///?}
    //? if >=1.21 {
    public static final CustomPacketPayload.Type<PrayerSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("prayer_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrayerSyncPayload> CODEC =
            StreamCodec.of(PrayerSyncPayload::write, PrayerSyncPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("prayer_sync");
    *///?}

    public static PrayerSyncPayload of(PrayerData data) {
        String[] names = new String[PrayerData.PRESETS];
        int[] masks = new int[PrayerData.PRESETS];
        for (int i = 0; i < PrayerData.PRESETS; i++) {
            names[i] = data.presetName(i);
            masks[i] = data.presetMask(i);
        }
        return new PrayerSyncPayload(data.xp(), data.points(), data.drainAccumulator(), data.active(), data.selectedPreset(),
                data.bookEquipped(), names, masks);
    }

    /** Writes this state into the client's copy. */
    public void applyTo(PrayerData data) {
        data.setXp(xp);
        data.setPoints(points);
        data.setDrainAccumulator(drain);
        data.setActive(active);
        data.setSelectedPreset(selected);
        data.setBookEquipped(bookEquipped);
        for (int i = 0; i < PrayerData.PRESETS; i++) {
            data.setPreset(i, names[i], masks[i]);
        }
        data.markSynced();
    }

    public static void write(FriendlyByteBuf buf, PrayerSyncPayload payload) {
        buf.writeDouble(payload.xp);
        buf.writeVarInt(payload.points);
        buf.writeDouble(payload.drain);
        buf.writeBoolean(payload.active);
        buf.writeVarInt(payload.selected);
        buf.writeBoolean(payload.bookEquipped);
        for (int i = 0; i < PrayerData.PRESETS; i++) {
            buf.writeUtf(payload.names[i], PrayerData.MAX_NAME_LENGTH * 4);
            buf.writeVarInt(payload.masks[i]);
        }
    }

    public static PrayerSyncPayload read(FriendlyByteBuf buf) {
        double xp = buf.readDouble();
        int points = buf.readVarInt();
        double drain = buf.readDouble();
        boolean active = buf.readBoolean();
        int selected = buf.readVarInt();
        boolean bookEquipped = buf.readBoolean();
        String[] names = new String[PrayerData.PRESETS];
        int[] masks = new int[PrayerData.PRESETS];
        for (int i = 0; i < PrayerData.PRESETS; i++) {
            names[i] = buf.readUtf(PrayerData.MAX_NAME_LENGTH * 4);
            masks[i] = buf.readVarInt();
        }
        return new PrayerSyncPayload(xp, points, drain, active, selected, bookEquipped, names, masks);
    }

    //? if >=1.21 {
    @Override
    public CustomPacketPayload.Type<PrayerSyncPayload> type() {
        return TYPE;
    }
    //?}
}
