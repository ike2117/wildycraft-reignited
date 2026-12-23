package io.github.ike2117.wildycraft.equipment.net;

import io.github.ike2117.wildycraft.WildycraftMod;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * Client to server: the player swung a scythe at the air or a block, which the server cannot tell from the other reasons
 * a client swings its arm. It carries nothing; the server decides whether and how to show it.
 */
//? if >=1.21 {
public record ScytheMissPayload() implements CustomPacketPayload {
    public static final ScytheMissPayload INSTANCE = new ScytheMissPayload();
    public static final CustomPacketPayload.Type<ScytheMissPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("scythe_miss"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScytheMissPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<ScytheMissPayload> type() {
        return TYPE;
    }
}
//?} else {
/*public final class ScytheMissPayload {
    public static final ResourceLocation ID = WildycraftMod.id("scythe_miss");

    private ScytheMissPayload() {
    }
}
*///?}
