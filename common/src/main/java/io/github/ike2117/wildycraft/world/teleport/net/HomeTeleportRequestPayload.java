package io.github.ike2117.wildycraft.world.teleport.net;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.network.FriendlyByteBuf;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** Client to server: about the sender's own home teleport. True once their game shows the place they came to, false to break off. */
//? if >=1.21 {
public record HomeTeleportRequestPayload(boolean ready) implements CustomPacketPayload {
//?} else {
/*public record HomeTeleportRequestPayload(boolean ready) {
*///?}
    //? if >=1.21 {
    public static final CustomPacketPayload.Type<HomeTeleportRequestPayload> TYPE = new CustomPacketPayload.Type<>(WildycraftMod.id("home_teleport_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HomeTeleportRequestPayload> CODEC =
            StreamCodec.of(HomeTeleportRequestPayload::write, HomeTeleportRequestPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("home_teleport_request");
    *///?}

    public static void write(FriendlyByteBuf buf, HomeTeleportRequestPayload payload) {
        buf.writeBoolean(payload.ready);
    }

    public static HomeTeleportRequestPayload read(FriendlyByteBuf buf) {
        return new HomeTeleportRequestPayload(buf.readBoolean());
    }
    //? if >=1.21 {

    @Override
    public CustomPacketPayload.Type<HomeTeleportRequestPayload> type() {
        return TYPE;
    }
    //?}
}
