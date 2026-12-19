package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class GeneralGraardorEntity extends WildyBoss {
    public GeneralGraardorEntity(EntityType<? extends GeneralGraardorEntity> type, Level level) {
        super(type, level, 2550, true);
        addRangedGoal(0.91, 30, 6);
        chooseAttack();
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(2550, 0.5, 50.0);
    }

    private boolean quake;
    private boolean ranged;

    private void chooseAttack() {
        ranged = random.nextBoolean();
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(60 + random.nextInt(600));
    }

    @Override
    protected boolean useRanged() { return ranged; }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (quake) return;
        quake = true;
        setDeltaMovement(getDeltaMovement().x, 0.82, getDeltaMovement().z);
        setOnGround(false);
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        if (!super.onWildyAttack(level, target)) return false;
        setVariant(10);
        chooseAttack();
        return true;
    }

    @Override
    protected void encounterTick(ServerLevel server) {
        if (variant() > 0) setVariant(variant() - 1);
        if (!quake) return;
        if (getDeltaMovement().y < 0) setDeltaMovement(getDeltaMovement().add(0, -0.2, 0));
        if (!onGround()) return;
        quake = false;
        //? if >=1.21 {
        playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 1, 1);
        //?} else {
        /*playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, 1, 1);
        *///?}
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 12, 3, 0.1, 3, 0);
        int damage = 30 + random.nextInt(40);
        for (LivingEntity victim : nearby(6, 6)) {
            if (victim.getY() < getY() + 0.5) {
                //? if >=1.21.2 {
                victim.hurtServer(server, damageSources().thrown(this, this), damage);
                //?} else {
                /*victim.hurt(damageSources().thrown(this, this), damage);
                *///?}
            }
        }
        chooseAttack();
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        if (source.getEntity() instanceof Player){
            double k = random.nextInt(1000);
            if (k > 750) {
                dropItem(level, ModItems.BLUE_CHARM.get(), 5);
            } else if (k > 500) {
                dropItem(level, ModItems.CRIMSON_CHARM.get(), 5);
            } else if (k > 250) {
                dropItem(level, ModItems.GREEN_CHARM.get(), 5);
            } else {
                dropItem(level, ModItems.GOLD_CHARM.get(), 5);
            }
        }
        int rolls = 1 + random.nextInt(1 + WildyLoot.looting(level, source));
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 90) {
                dropItem(level, ModItems.BANDOS_GODSWORD.get(), 1);
            } else if (j > 85) {
                dropItem(level, ModItems.BANDOS_CHESTPLATE.get(), 1);
            } else if (j > 80) {
                dropItem(level, ModItems.BANDOS_TASSETS.get(), 1);
            } else if (j > 72) {
                dropItem(level, ModItems.BANDOS_BOOTS.get(), 1);
            } else if (j > 68) {
                dropItem(level, ModItems.DRAGON_MED_HELM.get(), 1);
            } else if (j > 60) {
                dropItem(level, ModBlocks.RUNITE_ORE.get(), 24);
            } else if (j > 50) {
                dropItem(level, ModBlocks.ADAMANTITE_ORE.get(), 30);
            } else if (j > 40) {
                dropItem(level, ModItems.COOKED_CAVEFISH.get(), 30);
            } else if (j > 30) {
                dropItem(level, Blocks.COAL_BLOCK, 40);
            } else if (j > 24) {
                dropItem(level, Blocks.DIAMOND_BLOCK, 5);
            } else if (j > 10){
                dropItem(level, Items.GOLDEN_APPLE, 15);
            } else {
                dropItem(level, Items.EMERALD, random.nextInt(60) + 30);
            }
        }
        if(random.nextInt(5) == 0){
            dropItem(level, ModItems.FROZEN_KEY_BANDOS.get(), 1);
        }
        if (recentlyHit && random.nextInt(200) - WildyLoot.looting(level, source) < 5) dropItem(level, ModItems.RUNE_BAR.get(), 15);
    }
}
