package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
//?} else {
/*import net.minecraft.world.entity.projectile.LargeFireball;
*///?}
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class RSFireballEntity extends LargeFireball {
    public RSFireballEntity(EntityType<? extends RSFireballEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        if (hit instanceof EntityHitResult entityHit) {
            var source = damageSources().fireball(this, getOwner());
            //? if >=1.21.2 {
            entityHit.getEntity().hurtServer(server, source, 6);
            //?} else {
            /*entityHit.getEntity().hurt(source, 6);
            *///?}
        }
        server.explode(null, getX(), getY(), getZ(), 10, true, Level.ExplosionInteraction.TNT);
        discard();
    }
}
