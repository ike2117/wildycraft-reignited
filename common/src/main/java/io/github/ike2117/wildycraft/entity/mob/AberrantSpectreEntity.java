package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class AberrantSpectreEntity extends WildyRangedMonster
        //? if <26.1 {
        /*implements net.minecraft.world.entity.PowerableMob
        *///?}
{
    //? if <26.1 {
    /*@Override
    public boolean isPowered() { return !isInvisible(); }
    *///?}

    public AberrantSpectreEntity(EntityType<? extends AberrantSpectreEntity> type, Level level) {
        super(type, level);
        addRangedGoal(1.0F, 25, 10.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(320, 0.3, 10);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        spell(target, SpellElement.POLYPORE, 7, 2);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (tickCount % 11 == 1) heal(1);
            SlayerAura.apply(server, this, ModItems.NOSEPEG.get());
        }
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
        } else if (k > 891) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (k > 881) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 70) {
                dropItem(level, Items.WHEAT_SEEDS, random.nextInt(6) + 1);
            } else if (i > 60) {
                dropItem(level, Items.PUMPKIN_SEEDS, random.nextInt(6) + 1);
            } else if (i > 45) {
                dropItem(level, Items.MELON_SEEDS, random.nextInt(6) + 1);
            } else if (i > 37) {
                dropItem(level, Items.RED_MUSHROOM, random.nextInt(4) + 1);
            } else if (i > 29) {
                dropItem(level, ModItems.FIRE_RUNE.get(), 5);
            } else if (i > 8) {
                dropItem(level, Items.EXPERIENCE_BOTTLE, 3);
            } else {
                dropItem(level, ModItems.DARK_MYSTIC_ROBE_BOTTOM.get(), 1);
            }
        }
    }
}
