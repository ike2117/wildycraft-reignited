package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModDamageTypes;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class BlueDragonEntity extends WildyRangedMonster {
    public BlueDragonEntity(EntityType<? extends BlueDragonEntity> type, Level level) {
        super(type, level);
        addRangedGoal(1.0F, 40, 10.0F);
        //? if >=26.1 {
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.cow.Cow.class, true));
        //?} else {
        /*targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.animal.Cow.class, true));
        *///?}
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_AMBIENT;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(450, 0.25, 47);
    }

    private boolean ranged = random.nextInt(10) > 3;

    @Override
    protected boolean useRanged() {
        return ranged;
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        ranged = random.nextInt(10) > 3;
        return super.onWildyAttack(level, target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (random.nextBoolean()) {
            DragonfireEntity fire = new DragonfireEntity(ModEntities.DRAGONFIRE.get(), level());
            fire.setOwner(this);
            fire.setBaseDamage(6);
            launch(target, fire, 2);
        } else {
            spell(target, SpellElement.ICE, 22, 2);
        }
        ranged = random.nextInt(10) > 3;
    }

    private int rebound;

    @Override
    public void tick() {
        super.tick();
        rebound = rebound > -100 ? rebound - 1 : 300;
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (rebound >= 0) return super.onWildyHurt(level, source, amount);
        if (source.getEntity() instanceof LivingEntity attacker) {
            //? if >=1.21.2 {
            attacker.hurtServer(level, ModDamageTypes.recoil(level), amount * 0.8F);
            //?} else {
            /*attacker.hurt(ModDamageTypes.recoil(level), amount * 0.8F);
            *///?}
        }
        return false;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(looting + 1);
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            dropItem(level, ModItems.BLUE_DRAGONHIDE.get(), random.nextInt(4) + 2);
            if (j > 80) {
                dropItem(level, Items.BONE, 10);
            } else if (j > 65) {
                dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.BODY_RUNE.get(), 20);
            } else if (j > 40) {
                dropItem(level, ModItems.DEATH_RUNE.get(), 17);
            } else if (j > 37) {
                dropItem(level, ModItems.ANTI_DRAGON_SHIELD.get(), 1);
            } else if (j > 34) {
                dropItem(level, ModItems.RUNE_BAR.get(), 1);
            } else if (j > 12) {
                dropItem(level, Items.GOLD_INGOT, 10);
            } else if (j > 6) {
                dropItem(level, Items.IRON_AXE, 1);
            } else if (j > 5) {
                dropItem(level, ModItems.DRACONIC_VISAGE.get(), 1);
            } else {
                dropItem(level, Items.BEEF, 15);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
