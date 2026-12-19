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

public final class InadequacyBlastEntity extends AbstractArrow {

    private static final double BLAST_DAMAGE = 37;

    public InadequacyBlastEntity(EntityType<? extends InadequacyBlastEntity> type, Level level) {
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
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) {
            var motion = getDeltaMovement();
            for (int i = 0; i < 4; ++i) {
                var pos = position().add(motion.scale(i / 4.0));
                level().addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, pos.x, pos.y, pos.z,
                        -motion.x, 0.2 - motion.y, -motion.z);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        var target = hit.getEntity();
        var source = damageSources().indirectMagic(this, getOwner());
        int damage = (int)Math.ceil(getDeltaMovement().length() * BLAST_DAMAGE);
        //? if >=1.21.2 {
        boolean hitTarget = !(target instanceof DreamMonster) && target.hurtServer(server, source, damage);
        //?} else {
        /*boolean hitTarget = !(target instanceof DreamMonster) && target.hurt(source, damage);
        *///?}
        if (hitTarget) {
            if (target instanceof net.minecraft.world.entity.LivingEntity victim) InadequacyEntity.fear(victim, true);
            explode();
        } else setDeltaMovement(getDeltaMovement().scale(-0.1));
    }

    private void explode() {
        //? if >=1.21 {
        playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 1, 1);
        //?} else {
        /*playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, 1, 1);
        *///?}
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        explode();
    }
}
