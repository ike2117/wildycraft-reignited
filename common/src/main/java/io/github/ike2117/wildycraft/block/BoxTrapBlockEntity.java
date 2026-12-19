package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Box Trap and Admin Box Trap ({@code TileEntityBoxTrap}): holds the type and save data of the creature it caught,
 * and closes its sides over {@link #MAX_CLOSE_TIME} ticks before the caught creature leaves the world.
 */
public class BoxTrapBlockEntity extends EncounterBlockEntity {
    public static final int MAX_CLOSE_TIME = 4;
    /** Item custom data keys, shared with {@code BoxTrapItem}. */
    public static final String ENTITY_NAME = "entityName";
    public static final String ENTITY_DATA = "trappedEntity";
    // Creatures caught in the ticks before they leave the world, so a second trap cannot catch them again.
    private static final Set<LivingEntity> CAUGHT = Collections.newSetFromMap(new WeakHashMap<>());

    private String entityTypeName = "";
    private CompoundTag entityData = new CompoundTag();
    private boolean holding;
    private int closeTime;
    private LivingEntity trappedEntity;

    public BoxTrapBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOX_TRAP.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BoxTrapBlockEntity trap) {
        if (!trap.holding) {
            return;
        }
        if (trap.closeTime < MAX_CLOSE_TIME) {
            trap.closeTime++;
        } else if (trap.trappedEntity != null) {
            trap.trappedEntity.discard();
            trap.trappedEntity = null;
            trap.setChanged();
        }
    }

    /** Catches a creature that walked in, if this trap is still open. */
    public boolean capture(LivingEntity entity) {
        if (holding || entity.isRemoved() || CAUGHT.contains(entity)) {
            return false;
        }
        CAUGHT.add(entity);
        entityTypeName = EncounterData.typeId(entity);
        entityData = EncounterData.save(entity);
        trappedEntity = entity;
        holding = true;
        sync();
        return true;
    }

    public boolean isClosed() {
        return holding;
    }

    public boolean isAdmin() {
        return getBlockState().getBlock() instanceof BoxTrapBlock block && block.isAdmin();
    }

    public int closeTime() {
        return closeTime;
    }

    public String entityTypeName() {
        return entityTypeName;
    }

    /** Drops this trap as an item, carrying the caught creature, as {@code BlockBoxTrap.breakBlock}. */
    public void dropAsItem() {
        if (level == null || level.isClientSide()) {
            return;
        }
        ItemStack stack = new ItemStack(getBlockState().getBlock().asItem());
        if (holding) {
            CompoundTag tag = new CompoundTag();
            tag.putString(ENTITY_NAME, entityTypeName);
            tag.put(ENTITY_DATA, entityData.copy());
            EncounterData.setCustomData(stack, tag);
        }
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
        // Dropped once: a later removal hook must not drop the trap again.
        holding = false;
        entityTypeName = "";
        entityData = new CompoundTag();
        dropped = true;
    }

    private boolean dropped;

    //? if >=26.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!dropped) {
            dropAsItem();
        }
    }
    //?}

    boolean hasDropped() {
        return dropped;
    }

    @Override
    protected void read(Data data) {
        entityTypeName = data.getString(ENTITY_NAME);
        holding = data.getBoolean("holdingFlag");
        closeTime = data.getInt("closeTime", 0);
        entityData = holding ? data.getCompound(ENTITY_DATA) : new CompoundTag();
    }

    @Override
    protected void write(Data data) {
        data.putString(ENTITY_NAME, entityTypeName);
        data.putBoolean("holdingFlag", holding);
        data.putBoolean("adminFlag", isAdmin());
        data.putInt("closeTime", closeTime);
        if (holding) {
            data.putCompound(ENTITY_DATA, entityData);
        }
    }
}
