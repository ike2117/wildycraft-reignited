package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class DreadFowlEntity extends WildyFamiliarEntity implements RangedAttackMob {
    public DreadFowlEntity(EntityType<? extends DreadFowlEntity> type, Level level) {
        super(type, level, ModItems.DREADFOWL_STRIKE_SCROLL, 10, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(30, 12);
    }

    private float flap;
    private float amplitude;
    private float speed = 1;

    @Override
    public void tick() {
        super.tick();
        amplitude = Math.max(0, Math.min(1, amplitude + (onGround() ? -0.3F : 1.2F)));
        if (!onGround()) {
            speed = 1;
            if (getDeltaMovement().y < 0) setDeltaMovement(getDeltaMovement().multiply(1, 0.6, 1));
        }
        speed *= 0.9F;
        flap += speed * 2;
    }

    public float wingRotation() { return ((float)Math.sin(flap) + 1) * amplitude; }

    private void blast(double dx, double dy, double dz, boolean strike) {
        var shot = new SpellBlastEntity(level(), this, SpellElement.AIR);
        shot.setPos(getX(), getEyeY() - 0.1, getZ());
        shot.setSpellKnockback(1);
        shot.setBaseDamage(strike ? 2 : 5);
        shot.shoot(dx, dy, dz, strike ? 2.4F : 1.6F, strike ? 1 : 12);
        level().addFreshEntity(shot);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        blast(dx, target.getEyeY() - getEyeY() - 0.6 + Math.hypot(dx, dz) * 0.2, dz, false);
    }

    @Override
    protected boolean cast(ServerLevel level, Player owner) {
        for (int i = 0; i < 30; ++i) {
            double angle = Math.toRadians(getYRot() + i * 12);
            blast(-Math.sin(angle), 0, Math.cos(angle), true);
        }
        return true;
    }
}
