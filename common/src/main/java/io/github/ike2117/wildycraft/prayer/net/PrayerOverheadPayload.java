package io.github.ike2117.wildycraft.prayer.net;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.network.FriendlyByteBuf;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** Server to client: the overhead prayer icon (0 none, 1-6) a player shows to everyone who can see them. */
//? if >=1.21 {
public record PrayerOverheadPayload(int entityId, int overhead) implements CustomPacketPayload {
//?} else {
/*public record PrayerOverheadPayload(int entityId, int overhead) {
*///?}
    //? if >=1.21 {
    public static final CustomPacketPayload.Type<PrayerOverheadPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("prayer_overhead"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrayerOverheadPayload> CODEC =
            StreamCodec.of(PrayerOverheadPayload::write, PrayerOverheadPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("prayer_overhead");
    *///?}

    public static void write(FriendlyByteBuf buf, PrayerOverheadPayload payload) {
        buf.writeVarInt(payload.entityId);
        buf.writeVarInt(payload.overhead);
    }

    public static PrayerOverheadPayload read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        return new PrayerOverheadPayload(entityId, buf.readVarInt());
    }
    //? if >=1.21 {

    @Override
    public CustomPacketPayload.Type<PrayerOverheadPayload> type() {
        return TYPE;
    }
    //?}
}
