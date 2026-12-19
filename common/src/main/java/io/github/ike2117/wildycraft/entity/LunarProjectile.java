package io.github.ike2117.wildycraft.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
//?} else {
/*import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
*///?}

abstract class LunarProjectile extends ThrowableItemProjectile {
    LunarProjectile(EntityType<? extends LunarProjectile> type, Level level) {
        super(type, level);
    }

    public void launch(Player player) {
        setOwner(player);
        setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.5F, 1F);
        level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 0.5F, 0.4F / (random.nextFloat() * 0.4F + 0.8F));
        level().addFreshEntity(this);
    }
}
