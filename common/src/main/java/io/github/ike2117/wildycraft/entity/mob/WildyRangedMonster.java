package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.Projectile;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.arrow.Arrow;
//?} else {
/*import net.minecraft.world.entity.projectile.Arrow;
*///?}
import net.minecraft.world.level.Level;

abstract class WildyRangedMonster extends WildyMonster implements RangedAttackMob {
    protected WildyRangedMonster(EntityType<? extends WildyRangedMonster> type, Level level) {
        super(type, level);
    }

    protected boolean useRanged() {
        return true;
    }

    protected void addRangedGoal(double speed, int delay, float range) {
        goalSelector.addGoal(3, new RangedAttackGoal(this, speed, delay, range) {
            @Override
            public boolean canUse() {
                return useRanged() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return useRanged() && super.canContinueToUse();
            }
        });
    }

    protected SpellElement randomElement() {
        return switch (random.nextInt(4)) {
            case 0 -> SpellElement.ICE;
            case 1 -> SpellElement.EARTH;
            case 2 -> SpellElement.AIR;
            default -> SpellElement.FIRE;
        };
    }

    protected void arrow(LivingEntity target, double damage, float spread) {
        Arrow arrow = new Arrow(EntityType.ARROW, level());
        arrow.setOwner(this);
        arrow.setBaseDamage(damage);
        launch(target, arrow, spread);
    }

    protected void spell(LivingEntity target, SpellElement element, double damage, float spread) {
        SpellBlastEntity blast = new SpellBlastEntity(level(), this, element);
        blast.setBaseDamage(damage);
        if (element == SpellElement.FIRE) blast.igniteSpell(5);
        launch(target, blast, spread);
    }

    protected void launch(LivingEntity target, Projectile projectile, float spread) {
        projectile.setPos(getX(), getEyeY() - 0.1, getZ());
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        projectile.shoot(dx, target.getY(0.5) - projectile.getY() + Math.sqrt(dx * dx + dz * dz) * 0.2,
                dz, projectile instanceof TDSplashEntity ? 1F : 1.6F, spread);
        playSound(projectile instanceof Arrow ? net.minecraft.sounds.SoundEvents.ARROW_SHOOT
                : net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, 1, 1 / (random.nextFloat() * 0.4F + 0.8F));
        level().addFreshEntity(projectile);
    }
}
