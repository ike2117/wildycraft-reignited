package io.github.ike2117.wildycraft.prayer.net;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** One confirmed altar gesture. Bit zero selects offering, bit one marks saved items. */
//? if >=1.21 {
public record PrayerAltarAnimationPayload(int entityId, BlockPos altar, byte flags) implements CustomPacketPayload {
//?} else {
/*public record PrayerAltarAnimationPayload(int entityId, BlockPos altar, byte flags) {
*///?}
    //? if >=1.21 {
    public static final CustomPacketPayload.Type<PrayerAltarAnimationPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("prayer_altar_animation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrayerAltarAnimationPayload> CODEC =
            StreamCodec.of(PrayerAltarAnimationPayload::write, PrayerAltarAnimationPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("prayer_altar_animation");
    *///?}

    public boolean offering() {
        return (flags & 1) != 0;
    }

    public boolean saved() {
        return (flags & 2) != 0;
    }

    public static void write(FriendlyByteBuf buf, PrayerAltarAnimationPayload payload) {
        buf.writeVarInt(payload.entityId);
        buf.writeBlockPos(payload.altar);
        buf.writeByte(payload.flags);
    }

    public static PrayerAltarAnimationPayload read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        BlockPos altar = buf.readBlockPos();
        return new PrayerAltarAnimationPayload(entityId, altar, buf.readByte());
    }
    //? if >=1.21 {

    @Override
    public CustomPacketPayload.Type<PrayerAltarAnimationPayload> type() {
        return TYPE;
    }
    //?}
}
