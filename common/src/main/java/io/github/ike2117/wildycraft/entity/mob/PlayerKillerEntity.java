package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class PlayerKillerEntity extends WildyMonster {
    public PlayerKillerEntity(EntityType<? extends PlayerKillerEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.DRAGON_LONGSWORD.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        int roll = random.nextInt(10);
        setVariant(roll < 8 ? roll / 2 : roll - 4);
        setHealth(getMaxHealth());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(400, 0.5, 5);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && variant() == 3) heal(1);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || source.is(net.minecraft.world.damagesource.DamageTypes.CACTUS)) return false;
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void setVariant(int value) {
        super.setVariant(value);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(variant() == 2 || variant() >= 4 ? 990 : 400);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(variant() == 0 ? 75 : variant() == 1 || variant() == 5 ? 35 : 5);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = random.nextInt(2 + looting);
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextDouble() * 100;
            if (i > 65) {
                dropItem(level, ModItems.DRAGON_BOOTS.get(), 1);
            } else if (i > 30) {
                dropItem(level, ModItems.ADAMANT_BOOTS.get(), 1);
            } else {
                dropItem(level, Items.IRON_BOOTS, 1);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.DRAGON_PLATEBODY.get(), 1);
        }
    }
}
