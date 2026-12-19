package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class InfernalMageEntity extends WildyRangedMonster implements MorytaniaMob {
    public InfernalMageEntity(EntityType<? extends InfernalMageEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.FIRE_STAFF.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        addRangedGoal(1.0F, 25, 10.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(150, 0.3, 10);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (random.nextInt(5) == 0) {
            for (int i = 0; i < 30; i++) {
                double yaw = Math.toRadians(getYRot() + 12 * i);
                SpellBlastEntity blast = new SpellBlastEntity(level(), this, SpellElement.FIRE);
                blast.setBaseDamage(9);
                blast.setSpellKnockback(1);
                blast.igniteSpell(5);
                blast.shoot(-Math.sin(yaw), 0, Math.cos(yaw), 1.05F, 1);
                level().addFreshEntity(blast);
            }
            playSound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, 1, 1 / (random.nextFloat() * 0.4F + 0.8F));
        } else {
            spell(target, SpellElement.FIRE, 9, 2);
        }
    }

    private int nextHeal;

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof SpellBlastEntity spell && spell.element() == SpellElement.FIRE) return false;
        if (!source.is(DamageTypeTags.IS_FIRE)) return super.onWildyHurt(level, source, amount);
        if (tickCount >= nextHeal) {
            heal(amount);
            nextHeal = tickCount + 5;
        }
        return true;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        double k = random.nextInt(1000);
        if (k > 998) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 991) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 791) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (k > 781) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 70) {
                dropItem(level, ModItems.FIRE_RUNE.get(), random.nextInt(18) + 4);
            } else if (i > 60) {
                dropItem(level, ModItems.AIR_RUNE.get(), 8);
            } else if (i > 45) {
                dropItem(level, ModItems.BODY_RUNE.get(), 4);
            } else if (i > 37) {
                dropItem(level, ModItems.DEATH_RUNE.get(), 4);
            } else if (i > 29) {
                dropItem(level, ModItems.WATER_RUNE.get(), 2);
            } else if (i > 8) {
                dropItem(level, Items.EXPERIENCE_BOTTLE, 3);
            } else {
                dropItem(level, ModItems.DARK_MYSTIC_HAT.get(), 1);
            }
        }
    }
}
