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

/**
 * Client to server: a request from the inventory orb, key binding or book screen. The server treats every field as
 * untrusted and checks the Tome slot before acting.
 */
//? if >=1.21 {
public record PrayerActionPayload(int action, int index, String name, int mask) implements CustomPacketPayload {
//?} else {
/*public record PrayerActionPayload(int action, int index, String name, int mask) {
*///?}
    public static final int TOGGLE_ACTIVE = 0;
    public static final int CYCLE_PRESET = 1;
    public static final int SELECT_PRESET = 2;
    public static final int UPDATE_PRESET = 3;

    //? if >=1.21 {
    public static final CustomPacketPayload.Type<PrayerActionPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("prayer_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrayerActionPayload> CODEC =
            StreamCodec.of(PrayerActionPayload::write, PrayerActionPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("prayer_action");
    *///?}

    public static PrayerActionPayload toggle() {
        return new PrayerActionPayload(TOGGLE_ACTIVE, 0, "", 0);
    }

    public static PrayerActionPayload cycle(int delta) {
        return new PrayerActionPayload(CYCLE_PRESET, delta, "", 0);
    }

    public static PrayerActionPayload select(int index) {
        return new PrayerActionPayload(SELECT_PRESET, index, "", 0);
    }

    public static PrayerActionPayload update(int index, String name, int mask) {
        return new PrayerActionPayload(UPDATE_PRESET, index, name, mask);
    }

    public static void write(FriendlyByteBuf buf, PrayerActionPayload payload) {
        buf.writeVarInt(payload.action);
        buf.writeVarInt(payload.index);
        buf.writeUtf(payload.name, PrayerData.MAX_NAME_LENGTH * 4);
        buf.writeVarInt(payload.mask);
    }

    public static PrayerActionPayload read(FriendlyByteBuf buf) {
        int action = buf.readVarInt();
        int index = buf.readVarInt();
        String name = buf.readUtf(PrayerData.MAX_NAME_LENGTH * 4);
        return new PrayerActionPayload(action, index, name, buf.readVarInt());
    }
    //? if >=1.21 {

    @Override
    public CustomPacketPayload.Type<PrayerActionPayload> type() {
        return TYPE;
    }
    //?}
}
