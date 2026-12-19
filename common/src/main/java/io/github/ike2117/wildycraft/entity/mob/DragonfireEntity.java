package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModDamageTypes;
import net.minecraft.core.particles.ParticleTypes;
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

/** Invisible, non-recoverable breath projectile with the green dragon's +10 damage. */
public final class DragonfireEntity extends AbstractArrow {
    private double fireDamage = 12.0;

    public DragonfireEntity(EntityType<? extends DragonfireEntity> type, Level level) {
        super(type, level);
        pickup = Pickup.DISALLOWED;
        setBaseDamage(12.0);
    }

    @Override
    public void setBaseDamage(double damage) {
        super.setBaseDamage(damage);
        this.fireDamage = damage;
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
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            var motion = getDeltaMovement();
            for (int i = 0; i < 4; i++) {
                var pos = position().add(motion.scale(i / 4.0));
                level().addParticle(ParticleTypes.FLAME, pos.x, pos.y, pos.z, -motion.x, -motion.y + 0.2, -motion.z);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level() instanceof ServerLevel server) {
            var target = hit.getEntity();
            float damage = (float) Math.ceil(getDeltaMovement().length() * this.fireDamage);
            //? if >=1.20.5 {
            target.igniteForSeconds(5);
            //?} else {
            /*target.setSecondsOnFire(5);
            *///?}
            //? if >=1.21.2 {
            target.hurtServer(server, ModDamageTypes.dragonfire(server), damage);
            //?} else {
            /*target.hurt(ModDamageTypes.dragonfire(server), damage);
            *///?}
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        discard();
    }
}
