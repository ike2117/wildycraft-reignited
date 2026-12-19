package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import io.github.ike2117.wildycraft.combat.CreatureWeaponBonuses;
import net.minecraft.world.damagesource.DamageTypes;

public final class WerewolfEntity extends WildyMonster implements MorytaniaMob, WildyWerewolf {
    public WerewolfEntity(EntityType<? extends WerewolfEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(30, 0.3, 2);
    }

    public boolean isTransformed() {
        return variant() == 1;
    }

    @Override
    protected void setVariant(int value) {
        super.setVariant(value);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(isTransformed() ? 300 : 30);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(isTransformed() ? 27 : 2);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(isTransformed() ? 0.4 : 0.3);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (!isTransformed() && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) && !CreatureWeaponBonuses.isWolfbaneHit(source)) {
            setVariant(1);
            //? if >=26.1 {
            playSound(net.minecraft.sounds.SoundEvents.WOLF_SOUNDS.get(
                    net.minecraft.world.entity.animal.wolf.WolfSoundVariants.SoundSet.CLASSIC)
                    .adultSounds().growlSound().value(), 1, 1);
            //?} else {
            /*playSound(net.minecraft.sounds.SoundEvents.WOLF_HOWL, 1, 1);
            *///?}
            setHealth(getMaxHealth());
        }
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 990) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 950) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 910) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        } else if (charmRoll > 500) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 90) {
                dropItem(level, Items.CHICKEN, 5);
            } else if (i > 80) {
                dropItem(level, Items.BEEF, 5);
            } else if (i > 70) {
                dropItem(level, Items.BEEF, 5);
            } else if (i > 60) {
                dropItem(level, Items.IRON_AXE, 1);
                dropItem(level, Items.IRON_SWORD, 1);
            } else if (i > 50) {
                dropItem(level, ModItems.MITHRIL_BAR.get(), 3);
            } else if (i > 40) {
                dropStack(level, WildyLoot.awkwardPotion());
            } else if (i > 30) {
                dropItem(level, Items.COAL, 3);
                dropItem(level, Items.IRON_ORE, 5 + random.nextInt(5));
            } else if (i > 20) {
                dropItem(level, Items.FLINT_AND_STEEL, 1);
                dropItem(level, Items.TORCH, 3);
            } else if (i > 10) {
                dropItem(level, Items.RED_MUSHROOM, 3);
                dropItem(level, Items.RED_MUSHROOM, 3);
            } else if (i > 5) {
                dropItem(level, ModItems.MITHRIL_LONGSWORD.get(), 1);
            } else {
                dropItem(level, ModItems.SALVE_CRYSTAL.get(), 1);
            }
        }
    }
}
