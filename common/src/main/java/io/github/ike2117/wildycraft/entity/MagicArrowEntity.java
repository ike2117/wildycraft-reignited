package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 1.7.10 {@code EntityMagicArrow}: the Zaryte Bow's conjured arrow. It flies straight (gravity only in water), leaves a
 * red dust trail while critical, vanishes on hitting a block or after 1200 ticks, and can never be picked up.
 */
public class MagicArrowEntity extends WildyArrowEntity {
    public static final double BASE_DAMAGE = 2.0D;
    public static final int MAX_TICKS_IN_AIR = 1200;

    /** The 1.7.10 crit flag, synced separately from vanilla's so vanilla crit particles never show. */
    private static final EntityDataAccessor<Boolean> DATA_MAGIC_CRIT =
            SynchedEntityData.defineId(MagicArrowEntity.class, EntityDataSerializers.BOOLEAN);

    public MagicArrowEntity(EntityType<? extends MagicArrowEntity> type, Level level) {
        super(type, level, BASE_DAMAGE);
        init();
    }

    public MagicArrowEntity(Level level, LivingEntity shooter) {
        super(ModEntities.MAGIC_ARROW.get(), shooter, level, new ItemStack(Items.ARROW), BASE_DAMAGE);
        init();
    }

    private void init() {
        this.pickup = Pickup.DISALLOWED;
        this.setNoGravity(true);
    }

    //? if >=1.20.5 {
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MAGIC_CRIT, false);
    }
    //?} else {
    /*@Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_MAGIC_CRIT, false);
    }
    *///?}

    @Override
    public void setCritArrow(boolean crit) {
        this.entityData.set(DATA_MAGIC_CRIT, crit);
    }

    public boolean isMagicCrit() {
        return this.entityData.get(DATA_MAGIC_CRIT);
    }

    @Override
    protected boolean isWildyCrit() {
        return isMagicCrit();
    }

    // Never picked up (Pickup.DISALLOWED); a plain arrow keeps the saved pickup stack valid.
    //? if >=1.20.5 {
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
    //?} else {
    /*@Override
    protected ItemStack getPickupItem() {
        return new ItemStack(Items.ARROW);
    }
    *///?}

    @Override
    public void tick() {
        if (this.ticksInAir > MAX_TICKS_IN_AIR) {
            this.discard();
            return;
        }
        Level level = this.level();
        Vec3 motion = this.getDeltaMovement();
        if (level.isClientSide() && isMagicCrit()) {
            for (int i = 0; i < 4; i++) {
                level.addParticle(DustParticleOptions.REDSTONE, this.getX() + motion.x, this.getY() + motion.y,
                        this.getZ() + motion.z, -motion.x, -motion.y + 0.2D, -motion.z);
            }
        }
        super.tick();
        if (!this.isRemoved() && this.isInWater()) {
            // 1.7.10 pulled the arrow down by 0.05 before the 0.8 water drag; vanilla already applied the drag.
            Vec3 m = this.getDeltaMovement();
            this.setDeltaMovement(m.x, m.y - 0.05D * 0.8D, m.z);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        playBowHitSound();
        if (!this.level().isClientSide()) {
            this.discard();
        }
    }
}
