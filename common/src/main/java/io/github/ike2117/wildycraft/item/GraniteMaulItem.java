package io.github.ike2117.wildycraft.item;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The Granite Maul, which launches what it hits up and away from the attacker ({@code ItemRSSword.hitEntity}). */
public class GraniteMaulItem extends WildySwordItem {
    private static final float LAUNCH_SPEED = 0.9F;
    private static final double MAX_UPWARD_SPEED = 0.9000000059604645D;

    public GraniteMaulItem(Properties properties) {
        super(WildyToolMaterial.GRANITE, properties);
    }

    //? if >=1.21.2 {
    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        launch(target, attacker);
    }
    //?} else {
    /*@Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        launch(target, attacker);
        return result;
    }
    *///?}

    static void launch(LivingEntity target, LivingEntity attacker) {
        if (target.level().isClientSide()) {
            return;
        }
        RandomSource random = target.getRandom();
        double dx = target.getX() - attacker.getX();
        double dz = target.getZ() - attacker.getZ();
        while (dx * dx + dz * dz < 1.0E-4D) {
            dx = (random.nextDouble() - random.nextDouble()) * 0.01D;
            dz = (random.nextDouble() - random.nextDouble()) * 0.01D;
        }
        double distance = (float) Math.sqrt(dx * dx + dz * dz);
        Vec3 motion = target.getDeltaMovement();
        target.setDeltaMovement(
                motion.x / 2.0D + dx / distance * LAUNCH_SPEED,
                Math.min(motion.y / 2.0D + LAUNCH_SPEED, MAX_UPWARD_SPEED),
                motion.z / 2.0D + dz / distance * LAUNCH_SPEED
        );
        //? if >=1.21.2 {
        target.needsSync = true;
        //?} else {
        /*target.hasImpulse = true;
        *///?}
        // Send the new velocity to clients, including a launched player's own client.
        target.hurtMarked = true;
    }
}
