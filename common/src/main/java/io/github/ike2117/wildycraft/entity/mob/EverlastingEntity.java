package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class EverlastingEntity extends WildyBoss implements DreamMonster {
    public EverlastingEntity(EntityType<? extends EverlastingEntity> type, Level level) {
        super(type, level, 2300, true);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(2300, 0.3, 160.0).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected float incoming(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.WITCH_RESISTANT_TO)) amount /= 6;
        float health = getHealth() * 2300 / getMaxHealth();
        if (variant() == 0 && (health < 100 || health < amount)) {
            setHealth(getMaxHealth());
            setVariant(1);
        }
        return amount;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int rolls = 1 + random.nextInt(1 + WildyLoot.looting(level, source));
        dropItem(level, ModItems.ASTRAL_SHARDS.get(), 4 + random.nextInt(3));
        dropItem(level, ModItems.LUNAR_LEATHER.get(), 6 + random.nextInt(4));
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 93) {
                dropItem(level, ModItems.LUNAR_RING.get(), 1);
            } else if (j > 80) {
                dropItem(level, ModItems.ASTRAL_RUNE.get(), 20);
            } else if (j > 70) {
                dropItem(level, ModItems.LUNAR_STAFF.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.BRAZIER.get(), 2);
            } else if (j > 40) {
                dropItem(level, ModItems.COOKED_SWORDFISH.get(), 10);
            } else if (j > 20) {
                dropItem(level, Blocks.DIAMOND_BLOCK, 3);
            } else if (j > 10){
                dropItem(level, Items.GOLDEN_APPLE, 2);
            } else {
                dropItem(level, Items.EMERALD, random.nextInt(5) + 5);
            }
        }
    }
}
