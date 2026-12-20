package io.github.ike2117.wildycraft.prayer.net;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the overhead prayer icon (0 none, 1-6) a player shows to everyone who can see them. */
public record PrayerOverheadPayload(int entityId, int overhead) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PrayerOverheadPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("prayer_overhead"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrayerOverheadPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PrayerOverheadPayload::entityId,
            ByteBufCodecs.VAR_INT, PrayerOverheadPayload::overhead,
            PrayerOverheadPayload::new);

    @Override
    public CustomPacketPayload.Type<PrayerOverheadPayload> type() {
        return TYPE;
    }
}
