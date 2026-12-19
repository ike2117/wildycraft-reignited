package io.github.ike2117.wildycraft.network;

import io.github.ike2117.wildycraft.WildycraftMod;
//? if >=1.20.5 {
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * {@code wildycraft:open_rs_inventory}, client to server and empty: the player pressed the Runescape inventory key
 * (1.7.10 {@code OpenGuiPacket}).
 */
public record OpenRsInventoryPayload()
        //? if >=1.20.5 {
        implements CustomPacketPayload
        //?}
{
    public static final OpenRsInventoryPayload INSTANCE = new OpenRsInventoryPayload();

    //? if >=1.21.11 {
    public static final Identifier ID = WildycraftMod.id("open_rs_inventory");
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("open_rs_inventory");
    *///?}

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<OpenRsInventoryPayload> TYPE = new CustomPacketPayload.Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, OpenRsInventoryPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<OpenRsInventoryPayload> type() {
        return TYPE;
    }
    //?}
}
