package io.github.ike2117.wildycraft.equipment.net;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.network.FriendlyByteBuf;
//? if >=1.21 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/** Private hit confirmation. Include the last position in case the killing blow already despawned the target. */
//? if >=1.21 {
public record ScytheDropsPayload(int entityId, double x, double y, double z,
        float width, float height, byte hitCount) implements CustomPacketPayload {
//?} else {
/*public record ScytheDropsPayload(int entityId, double x, double y, double z,
        float width, float height, byte hitCount) {
*///?}
    //? if >=1.21 {
    public static final CustomPacketPayload.Type<ScytheDropsPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("scythe_drops"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScytheDropsPayload> CODEC =
            StreamCodec.of(ScytheDropsPayload::write, ScytheDropsPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("scythe_drops");
    *///?}

    public static void write(FriendlyByteBuf buf, ScytheDropsPayload payload) {
        buf.writeVarInt(payload.entityId);
        buf.writeDouble(payload.x);
        buf.writeDouble(payload.y);
        buf.writeDouble(payload.z);
        buf.writeFloat(payload.width);
        buf.writeFloat(payload.height);
        buf.writeByte(payload.hitCount);
    }

    public static ScytheDropsPayload read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        return new ScytheDropsPayload(entityId, x, y, z, buf.readFloat(), buf.readFloat(), buf.readByte());
    }
    //? if >=1.21 {

    @Override
    public CustomPacketPayload.Type<ScytheDropsPayload> type() {
        return TYPE;
    }
    //?}
}
