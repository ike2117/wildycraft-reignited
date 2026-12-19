package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
//? if >=26.1 {
import net.minecraft.world.entity.animal.cow.CowSoundVariants;
//?}
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public final class CamelEntity extends WildyAnimal {
    public CamelEntity(EntityType<? extends CamelEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        //? if >=26.1 {
        var sounds = SoundEvents.COW_SOUNDS.get(CowSoundVariants.SoundSet.CLASSIC);
        return sounds.ambientSound().value();
        //?} else {
        /*return SoundEvents.COW_AMBIENT;
        *///?}
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        //? if >=26.1 {
        var sounds = SoundEvents.COW_SOUNDS.get(CowSoundVariants.SoundSet.CLASSIC);
        return sounds.hurtSound().value();
        //?} else {
        /*return SoundEvents.COW_HURT;
        *///?}
    }

    @Override
    protected SoundEvent getDeathSound() {
        //? if >=26.1 {
        var sounds = SoundEvents.COW_SOUNDS.get(CowSoundVariants.SoundSet.CLASSIC);
        return sounds.hurtSound().value();
        //?} else {
        /*return SoundEvents.COW_HURT;
        *///?}
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        //? if >=26.1 {
        playSound(SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC)
                .stepSound().value(), 0.15F, 1);
        //?} else {
        /*playSound(SoundEvents.COW_STEP, 0.15F, 1);
        *///?}
    }

    public static AttributeSupplier.Builder attributes() {
        return animalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 995) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 982) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (charmRoll > 965) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 930) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        int rolls = random.nextInt(3) + 1 + random.nextInt(1 + looting);
        for (int roll = 0; roll < rolls; ++roll) {
            if (isOnFire()) {
                dropItem(level, ModItems.UGTHANKI_KEBAB.get(), 1);
            }
            else
            {
                dropItem(level, ModItems.RAW_UGTHANKI_MEAT.get(), 1);
            }
        }
    }
}
