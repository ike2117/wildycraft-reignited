package io.github.ike2117.wildycraft.world;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
//? if >=1.21 {
import net.minecraft.util.datafix.DataFixTypes;
//?}
//? if >=26.1 {
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.world.level.saveddata.SavedDataType;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}

public final class GielinorPortalData extends SavedData {
    private final Set<BlockPos> portals = new HashSet<>();

    private GielinorPortalData() {
    }

    //? if >=26.1 {
    private static final SavedDataType<GielinorPortalData> TYPE = new SavedDataType<>(WildycraftMod.id("portals"),
            GielinorPortalData::new, BlockPos.CODEC.listOf().fieldOf("portals").codec().xmap(list -> {
                var data = new GielinorPortalData();
                data.portals.addAll(list);
                return data;
            }, data -> java.util.List.copyOf(data.portals)), DataFixTypes.SAVED_DATA_FORCED_CHUNKS);
    //?} else {
    /*private static GielinorPortalData load(CompoundTag tag) {
        var data = new GielinorPortalData();
        for (long pos : tag.getLongArray("portals")) data.portals.add(BlockPos.of(pos));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag
            //? if >=1.21 {
            , net.minecraft.core.HolderLookup.Provider registries
            //?}
    ) {
        tag.putLongArray("portals", portals.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }
    *///?}

    public static GielinorPortalData get(ServerLevel level) {
        //? if >=26.1 {
        return level.getDataStorage().computeIfAbsent(TYPE);
        //?} else if >=1.21 {
        /*return level.getDataStorage().computeIfAbsent(new Factory<>(GielinorPortalData::new,
                (tag, lookup) -> load(tag), DataFixTypes.SAVED_DATA_FORCED_CHUNKS), "wildycraft_portals");
        *///?} else {
        /*return level.getDataStorage().computeIfAbsent(GielinorPortalData::load, GielinorPortalData::new, "wildycraft_portals");
        *///?}
    }

    Set<BlockPos> positions() {
        return Set.copyOf(portals);
    }

    public void add(BlockPos pos) {
        if (portals.add(pos.immutable())) setDirty();
    }

    public void removeFrameAt(BlockPos pos, Direction along) {
        for (int y = 0; y < 3; y++) {
            BlockPos candidate = pos.below(y);
            if (portals.remove(candidate)) setDirty();
            if (portals.remove(candidate.relative(along, -1))) setDirty();
        }
    }
}
