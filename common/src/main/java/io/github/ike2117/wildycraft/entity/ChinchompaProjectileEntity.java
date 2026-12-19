package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 1.7.10 {@code EntityChinchompaProjectile}: a thrown chinchompa (base damage 10) that explodes (power 2, no block
 * damage) when it hurts a living entity or hits a block. It can never be picked up.
 */
public class ChinchompaProjectileEntity extends WildyArrowEntity {
    public static final double BASE_DAMAGE = 10.0D;
    public static final float EXPLOSION_POWER = 2.0F;

    public ChinchompaProjectileEntity(EntityType<? extends ChinchompaProjectileEntity> type, Level level) {
        super(type, level, BASE_DAMAGE);
        this.pickup = Pickup.DISALLOWED;
    }

    public ChinchompaProjectileEntity(Level level, LivingEntity shooter) {
        super(ModEntities.CHINCHOMPA_PROJECTILE.get(), shooter, level, new ItemStack(ModItems.CHINCHOMPA.get()),
                BASE_DAMAGE);
        this.pickup = Pickup.DISALLOWED;
    }

    //? if >=1.20.5 {
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CHINCHOMPA.get());
    }
    //?} else {
    /*@Override
    protected ItemStack getPickupItem() {
        return new ItemStack(ModItems.CHINCHOMPA.get());
    }
    *///?}

    @Override
    protected void onLivingHurt(LivingEntity living, Entity owner) {
        explode(owner);
    }

    @Override
    protected void onEntityHurt(Entity target) {
        this.discard();
    }

    @Override
    protected boolean canBounce() {
        return this.ticksInAir > 5;
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!this.level().isClientSide()) {
            explode(this.getOwner());
            this.discard();
        }
    }

    private void explode(Entity owner) {
        this.level().explode(owner != null ? owner : this, this.getX(), this.getY(), this.getZ(), EXPLOSION_POWER,
                Level.ExplosionInteraction.NONE);
    }
}
