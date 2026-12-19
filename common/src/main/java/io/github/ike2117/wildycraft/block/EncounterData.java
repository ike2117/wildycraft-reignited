package io.github.ike2117.wildycraft.block;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
//?} else {
/*import net.minecraft.world.entity.MobSpawnType;
*///?}
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
//?}

/**
 * Version-neutral helpers for the encounter blocks: saving whole entities to tags and back, reading tag values, the
 * custom data of item stacks, and the spawner's spawn finalization.
 */
public final class EncounterData {
    private EncounterData() {
    }

    /** The registry id of an entity's type, such as {@code wildycraft:chinchompa}. */
    public static String typeId(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    public static Optional<EntityType<?>> type(String id) {
        return EntityType.byString(id);
    }

    /** The entity's full save data, including its type id. */
    public static CompoundTag save(Entity entity) {
        //? if >=26.1 {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.save(output);
        return output.buildResult();
        //?} else {
        /*CompoundTag tag = new CompoundTag();
        entity.save(tag);
        return tag;
        *///?}
    }

    /** Recreates an entity from {@link #save} data, without adding it to the level. */
    public static Entity load(CompoundTag tag, Level level) {
        //? if >=26.1 {
        return EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag), level,
                EntitySpawnReason.LOAD).orElse(null);
        //?} else {
        /*return EntityType.create(tag, level).orElse(null);
        *///?}
    }

    /** A fresh entity of a type, for spawners and the Box Trap's knife recipe. */
    public static Entity create(EntityType<?> type, Level level) {
        //? if >=26.1 {
        return type.create(level, EntitySpawnReason.SPAWNER);
        //?} else {
        /*return type.create(level);
        *///?}
    }

    /** 1.7.10 {@code onSpawnWithEgg}, as a spawner calls it. */
    public static void finalizeSpawnerSpawn(ServerLevel level, Mob mob) {
        //? if >=26.1 {
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.SPAWNER, null);
        //?} elif >=1.21 {
        /*mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.SPAWNER, null);
        *///?} else {
        /*mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.SPAWNER, null, null);
        *///?}
    }

    public static String getString(CompoundTag tag, String key) {
        //? if >=26.1 {
        return tag.getStringOr(key, "");
        //?} else {
        /*return tag.getString(key);
        *///?}
    }

    public static boolean getBoolean(CompoundTag tag, String key) {
        //? if >=26.1 {
        return tag.getBooleanOr(key, false);
        //?} else {
        /*return tag.getBoolean(key);
        *///?}
    }

    public static int getInt(CompoundTag tag, String key, int fallback) {
        //? if >=26.1 {
        return tag.getIntOr(key, fallback);
        //?} else {
        /*return tag.contains(key) ? tag.getInt(key) : fallback;
        *///?}
    }

    public static CompoundTag getCompound(CompoundTag tag, String key) {
        //? if >=26.1 {
        return tag.getCompoundOrEmpty(key);
        //?} else {
        /*return tag.getCompound(key);
        *///?}
    }

    /** A copy of a stack's custom data (the item tag before 1.20.5), empty when it has none. */
    public static CompoundTag customData(ItemStack stack) {
        //? if >=1.21 {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
        //?} else {
        /*CompoundTag tag = stack.getTag();
        return tag == null ? new CompoundTag() : tag.copy();
        *///?}
    }

    /** Replaces a stack's custom data; an empty tag removes it. */
    public static void setCustomData(ItemStack stack, CompoundTag tag) {
        //? if >=1.21 {
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        //?} else {
        /*stack.setTag(tag.isEmpty() ? null : tag);
        *///?}
    }
}
