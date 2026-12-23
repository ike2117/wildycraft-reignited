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

/**
 * Server to client: a player attacked with a scythe, facing this way. {@code hitCount} is how many hits a charged swing
 * landed (1 to 3), or 0 for one that has only begun. {@code impactTicks} is how long the blade takes to connect, which
 * sets the pace of everything that shows the swing.
 */
//? if >=1.21 {
public record ScytheSwingPayload(int entityId, float yaw, float pitch, byte hitCount, byte impactTicks) implements CustomPacketPayload {
//?} else {
/*public record ScytheSwingPayload(int entityId, float yaw, float pitch, byte hitCount, byte impactTicks) {
*///?}
    //? if >=1.21 {
    public static final CustomPacketPayload.Type<ScytheSwingPayload> TYPE =
            new CustomPacketPayload.Type<>(WildycraftMod.id("scythe_swing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScytheSwingPayload> CODEC =
            StreamCodec.of(ScytheSwingPayload::write, ScytheSwingPayload::read);
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("scythe_swing");
    *///?}

    public static void write(FriendlyByteBuf buf, ScytheSwingPayload payload) {
        buf.writeVarInt(payload.entityId);
        buf.writeFloat(payload.yaw);
        buf.writeFloat(payload.pitch);
        buf.writeByte(payload.hitCount);
        buf.writeByte(payload.impactTicks);
    }

    public static ScytheSwingPayload read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        float yaw = buf.readFloat();
        float pitch = buf.readFloat();
        byte hitCount = buf.readByte();
        return new ScytheSwingPayload(entityId, yaw, pitch, hitCount, buf.readByte());
    }
    //? if >=1.21 {

    @Override
    public CustomPacketPayload.Type<ScytheSwingPayload> type() {
        return TYPE;
    }
    //?}
}
