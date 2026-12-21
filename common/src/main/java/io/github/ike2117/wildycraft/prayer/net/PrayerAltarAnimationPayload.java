package io.github.ike2117.wildycraft.prayer.net;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** One confirmed altar gesture. Bit zero selects offering, bit one marks saved items. */
public record PrayerAltarAnimationPayload(int entityId, BlockPos altar, byte flags) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PrayerAltarAnimationPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("prayer_altar_animation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrayerAltarAnimationPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PrayerAltarAnimationPayload::entityId,
            BlockPos.STREAM_CODEC, PrayerAltarAnimationPayload::altar,
            ByteBufCodecs.BYTE, PrayerAltarAnimationPayload::flags,
            PrayerAltarAnimationPayload::new);

    public boolean offering() {
        return (flags & 1) != 0;
    }

    public boolean saved() {
        return (flags & 2) != 0;
    }

    @Override
    public CustomPacketPayload.Type<PrayerAltarAnimationPayload> type() {
        return TYPE;
    }
}
