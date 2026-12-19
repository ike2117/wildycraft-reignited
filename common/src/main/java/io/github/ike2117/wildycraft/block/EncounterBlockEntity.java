package io.github.ike2117.wildycraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21 {
import net.minecraft.core.HolderLookup;
//?}
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

/**
 * Base of the encounter block entities. Subclasses read and write their fields through {@link Data}, which this class
 * adapts to each Minecraft version's save format, and their whole save data is sent to clients, like the 1.7.10
 * description packets.
 */
public abstract class EncounterBlockEntity extends BlockEntity {
    protected EncounterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract void read(Data data);

    protected abstract void write(Data data);

    /** Saves the change and sends it to clients. */
    protected void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    //? if >=26.1 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        read(new Data() {
            public int getInt(String key, int fallback) { return input.getIntOr(key, fallback); }
            public boolean getBoolean(String key) { return input.getBooleanOr(key, false); }
            public String getString(String key) { return input.getStringOr(key, ""); }
            public CompoundTag getCompound(String key) { return input.read(key, CompoundTag.CODEC).orElseGet(CompoundTag::new); }
            public void putInt(String key, int value) { throw new UnsupportedOperationException(); }
            public void putBoolean(String key, boolean value) { throw new UnsupportedOperationException(); }
            public void putString(String key, String value) { throw new UnsupportedOperationException(); }
            public void putCompound(String key, CompoundTag value) { throw new UnsupportedOperationException(); }
        });
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        write(new Data() {
            public int getInt(String key, int fallback) { throw new UnsupportedOperationException(); }
            public boolean getBoolean(String key) { throw new UnsupportedOperationException(); }
            public String getString(String key) { throw new UnsupportedOperationException(); }
            public CompoundTag getCompound(String key) { throw new UnsupportedOperationException(); }
            public void putInt(String key, int value) { output.putInt(key, value); }
            public void putBoolean(String key, boolean value) { output.putBoolean(key, value); }
            public void putString(String key, String value) { output.putString(key, value); }
            public void putCompound(String key, CompoundTag value) { output.store(key, CompoundTag.CODEC, value); }
        });
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    //?} elif >=1.21 {
    /*@Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        read(new TagData(tag));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(new TagData(tag));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    *///?} else {
    /*@Override
    public void load(CompoundTag tag) {
        super.load(tag);
        read(new TagData(tag));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        write(new TagData(tag));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
    *///?}

    /** The fields of one save, in the version's save format. */
    public interface Data {
        int getInt(String key, int fallback);

        boolean getBoolean(String key);

        String getString(String key);

        CompoundTag getCompound(String key);

        void putInt(String key, int value);

        void putBoolean(String key, boolean value);

        void putString(String key, String value);

        void putCompound(String key, CompoundTag value);
    }

    /** {@link Data} backed by a compound tag; also used for item custom data. */
    public static final class TagData implements Data {
        private final CompoundTag tag;

        public TagData(CompoundTag tag) {
            this.tag = tag;
        }

        public int getInt(String key, int fallback) { return EncounterData.getInt(tag, key, fallback); }
        public boolean getBoolean(String key) { return EncounterData.getBoolean(tag, key); }
        public String getString(String key) { return EncounterData.getString(tag, key); }
        public CompoundTag getCompound(String key) { return EncounterData.getCompound(tag, key); }
        public void putInt(String key, int value) { tag.putInt(key, value); }
        public void putBoolean(String key, boolean value) { tag.putBoolean(key, value); }
        public void putString(String key, String value) { tag.putString(key, value); }
        public void putCompound(String key, CompoundTag value) { tag.put(key, value); }
    }
}
