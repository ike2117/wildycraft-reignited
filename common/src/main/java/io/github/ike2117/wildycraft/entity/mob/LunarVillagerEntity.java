package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

public final class LunarVillagerEntity extends WildyMerchant {
    public LunarVillagerEntity(EntityType<? extends LunarVillagerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(600, 0.4, 60);
    }

    @Override
    //? if >=1.21.2 {
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*public boolean hurt(DamageSource source, float amount) {
    *///?}
        if (!level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            attacker.teleportTo(attacker.getX() + random.nextDouble() * 50 - 25,
                    attacker.getY() + random.nextDouble() * 10 + 20, attacker.getZ() + random.nextDouble() * 50 - 25);
        }
        //? if >=1.21.2 {
        return super.hurtServer(level, source, amount);
        //?} else {
        /*return super.hurt(source, amount);
        *///?}
    }
}
