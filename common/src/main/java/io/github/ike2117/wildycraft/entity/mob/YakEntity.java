package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public final class YakEntity extends WildyAnimal {
    public YakEntity(EntityType<? extends YakEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        //? if >=26.1 {
        return SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC)
                .ambientSound().value();
        //?} else {
        /*return SoundEvents.COW_AMBIENT;
        *///?}
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        //? if >=26.1 {
        return SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC)
                .hurtSound().value();
        //?} else {
        /*return SoundEvents.COW_HURT;
        *///?}
    }

    @Override
    protected SoundEvent getDeathSound() {
        //? if >=26.1 {
        return SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC)
                .hurtSound().value();
        //?} else {
        /*return SoundEvents.COW_HURT;
        *///?}
    }

    public static AttributeSupplier.Builder attributes() {
        return animalAttributes().add(Attributes.MAX_HEALTH, 150).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        double k = random.nextInt(1000);
        if (k > 998) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 994) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (k > 988) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 984) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        int rolls = random.nextInt(3) + 1 + random.nextInt(1 + looting);
        for (int roll = 0; roll < rolls; ++roll) {
            if (isOnFire()) {
                dropItem(level, ModItems.COOKED_YAK.get(), 1);
            }
            else {
                dropItem(level, ModItems.RAW_YAK.get(), 1);
            }
        }
        dropItem(level, ModItems.YAKHIDE.get(), 2);
    }
}
