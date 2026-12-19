package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class SuqahEntity extends WildyRangedMonster {
    public SuqahEntity(EntityType<? extends SuqahEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SUQAH_CLEAVER.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        addRangedGoal(1.0F, 30, 10.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1050, 0.45, 70);
    }

    private boolean ranged = random.nextInt(5) > 3;

    @Override
    protected boolean useRanged() {
        return ranged;
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        ranged = random.nextInt(5) > 3;
        return super.onWildyAttack(level, target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        spell(target, SpellElement.ICE, 42, 2);
        ranged = random.nextInt(5) > 3;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(looting + 1);
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 95) {
                dropItem(level, ModItems.SUQAH_CLEAVER.get(), 10);
            } else if (j > 70) {
                dropItem(level, ModItems.SUQAH_HIDE.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.SUQAH_TOOTH.get(), 1);
            } else if (j > 20) {
                dropItem(level, ModItems.ASTRAL_SHARDS.get(), 1);
            } else if (j > 10) {
                dropItem(level, Items.DIAMOND, 5);
            } else {
                dropItem(level, ModItems.ASTRAL_RUNE.get(), 12);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
