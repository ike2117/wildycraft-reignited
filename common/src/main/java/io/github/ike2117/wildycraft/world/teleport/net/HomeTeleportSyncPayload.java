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

/**
 * Server to client: what a player's home teleport is doing, sent as each phase begins and to those who start to see them later.
 *
 * @param castId the same from the start of a cast to the end of its arrival, and another for every other cast of that player
 * @param received when it came in, by {@link System#nanoTime}. It is read off the network at once, but a game that is stuck only gets
 *     to it later. Not sent.
 */
//? if >=1.21 {
public record HomeTeleportSyncPayload(int entityId, int castId, int phase, int elapsed, double x, double y, double z, float yaw, long received)
        implements CustomPacketPayload {
//?} else {
/*public record HomeTeleportSyncPayload(int entityId, int castId, int phase, int elapsed, double x, double y, double z, float yaw, long received) {
*///?}
    //? if >=1.21 {
    public static final CustomPacketPayload.Type<HomeTeleportSyncPayload> TYPE = new CustomPacketPayload.Type<>(WildycraftMod.id("home_teleport_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HomeTeleportSyncPayload> CODEC =
            StreamCodec.of(HomeTeleportSyncPayload::write, HomeTeleportSyncPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("home_teleport_sync");
    *///?}

    public HomeTeleportSyncPayload(int entityId, int castId, int phase, int elapsed, double x, double y, double z, float yaw) {
        this(entityId, castId, phase, elapsed, x, y, z, yaw, System.nanoTime());
    }

    public static void write(FriendlyByteBuf buf, HomeTeleportSyncPayload payload) {
        buf.writeVarInt(payload.entityId);
        buf.writeVarInt(payload.castId);
        buf.writeVarInt(payload.phase);
        buf.writeVarInt(payload.elapsed);
        buf.writeDouble(payload.x);
        buf.writeDouble(payload.y);
        buf.writeDouble(payload.z);
        buf.writeFloat(payload.yaw);
    }

    public static HomeTeleportSyncPayload read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int castId = buf.readVarInt();
        int phase = buf.readVarInt();
        int elapsed = buf.readVarInt();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        return new HomeTeleportSyncPayload(entityId, castId, phase, elapsed, x, y, z, buf.readFloat());
    }
    //? if >=1.21 {

    @Override
    public CustomPacketPayload.Type<HomeTeleportSyncPayload> type() {
        return TYPE;
    }
    //?}
}
