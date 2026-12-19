package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public final class TDSplashEntity extends AbstractArrow {

    public TDSplashEntity(EntityType<? extends TDSplashEntity> type, Level level) {
        super(type, level);
        pickup = Pickup.DISALLOWED;
    }

    @Override
    //? if >=1.20.5 {
    protected ItemStack getDefaultPickupItem() {
    //?} else {
    /*protected ItemStack getPickupItem() {
    *///?}
        return new ItemStack(Items.FIRE_CHARGE);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        // The original splash deals area damage only on impact with terrain.
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        for (var target : server.getEntities(this, getBoundingBox().inflate(3))) {
            if (target.getY() >= getY() + 0.5) continue;
            var source = damageSources().indirectMagic(this, getOwner());
            //? if >=1.21.2 {
            target.hurtServer(server, source, 62);
            //?} else {
            /*target.hurt(source, 62);
            *///?}
        }
        discard();
    }
}
