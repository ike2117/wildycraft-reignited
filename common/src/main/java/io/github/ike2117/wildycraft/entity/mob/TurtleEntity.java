package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
//? if >=26.1 {
import net.minecraft.world.entity.animal.pig.PigSoundVariants;
//?}
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class TurtleEntity extends WildyAnimal {
    public TurtleEntity(EntityType<? extends TurtleEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        //? if >=26.1 {
        var sounds = SoundEvents.PIG_SOUNDS.get(PigSoundVariants.SoundSet.CLASSIC).adultSounds();
        return sounds.ambientSound().value();
        //?} else {
        /*return SoundEvents.PIG_AMBIENT;
        *///?}
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        //? if >=26.1 {
        var sounds = SoundEvents.PIG_SOUNDS.get(PigSoundVariants.SoundSet.CLASSIC).adultSounds();
        return sounds.ambientSound().value();
        //?} else {
        /*return SoundEvents.PIG_AMBIENT;
        *///?}
    }

    @Override
    protected SoundEvent getDeathSound() {
        //? if >=26.1 {
        var sounds = SoundEvents.PIG_SOUNDS.get(PigSoundVariants.SoundSet.CLASSIC).adultSounds();
        return sounds.deathSound().value();
        //?} else {
        /*return SoundEvents.PIG_DEATH;
        *///?}
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        //? if >=26.1 {
        playSound(SoundEvents.PIG_STEP.value(), 0.15F, 1);
        //?} else {
        /*playSound(SoundEvents.PIG_STEP, 0.15F, 1);
        *///?}
    }

    public static AttributeSupplier.Builder attributes() {
        return animalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = random.nextInt(3) + 1 + random.nextInt(1 + looting);
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 999) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 990) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (charmRoll > 980) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 970) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (charmRoll > 750) {
            dropItem(level, ModItems.TORTOISE_SHELL.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            if (isOnFire()) {
                dropItem(level, Items.COOKED_COD, 1);
            }
            else
            {
                dropItem(level, Items.COD, 1);
            }
        }
    }
}
