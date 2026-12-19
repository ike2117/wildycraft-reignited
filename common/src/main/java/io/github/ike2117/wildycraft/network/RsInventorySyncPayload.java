package io.github.ike2117.wildycraft.network;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.player.WildyExtendedInventory;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.network.FriendlyByteBuf;
*///?}
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}

/**
 * {@code wildycraft:sync_rs_inventory}, server to client: the four Runescape slots of a player, for the player and for
 * everyone tracking them, who draws the worn accessories. Every slot is sent, empty ones included.
 */
public record RsInventorySyncPayload(int entityId, List<ItemStack> stacks)
        //? if >=1.20.5 {
        implements CustomPacketPayload
        //?}
{
    //? if >=1.21.11 {
    public static final Identifier ID = WildycraftMod.id("sync_rs_inventory");
    //?} else {
    /*public static final ResourceLocation ID = WildycraftMod.id("sync_rs_inventory");
    *///?}

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<RsInventorySyncPayload> TYPE = new CustomPacketPayload.Type<>(ID);
    // Encoded through the methods below, so ItemStack is not loaded while payload types are collected.
    public static final StreamCodec<RegistryFriendlyByteBuf, RsInventorySyncPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> payload.write(buf), RsInventorySyncPayload::read);

    @Override
    public CustomPacketPayload.Type<RsInventorySyncPayload> type() {
        return TYPE;
    }

    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY);
        }
    }

    public static RsInventorySyncPayload read(RegistryFriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        List<ItemStack> stacks = new ArrayList<>(WildyExtendedInventory.SIZE);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            stacks.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
        }
        return new RsInventorySyncPayload(entityId, stacks);
    }
    //?} else {
    /*public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            buf.writeItem(slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY);
        }
    }

    public static RsInventorySyncPayload read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        List<ItemStack> stacks = new ArrayList<>(WildyExtendedInventory.SIZE);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            stacks.add(buf.readItem());
        }
        return new RsInventorySyncPayload(entityId, stacks);
    }
    *///?}
}
