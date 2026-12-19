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

public final class KrilTsutsarothEntity extends WildyBoss implements ZamorakianDemon, WildyDemon {
    public KrilTsutsarothEntity(EntityType<? extends KrilTsutsarothEntity> type, Level level) {
        super(type, level, 2550, true);
        addRangedGoal(0.51, 15, 12);
        chooseAttack();
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(2550, 0.5, 50.0);
    }

    private int flames;

    // The synchronized variant packs the attacking hand and the remaining animation ticks.
    public int hand() { return variant() / 11; }
    public int attackTimer() { return variant() % 11; }
    private boolean ranged;
    private Entity windupTarget;

    private void chooseAttack() {
        ranged = random.nextInt(10) < nearby(10, 0).size() - 1;
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(60 + random.nextInt(250));
    }

    @Override
    protected boolean useRanged() { return ranged; }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        flames = 10;
        setVariant(32);
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        if (attackTimer() != 0) return false;
        windupTarget = target;
        setVariant(hand() == 0 ? 21 : 10);
        return true;
    }

    @Override
    protected void encounterTick(ServerLevel server) {
        ModEffects.POISON.removeFrom(this);
        ModEffects.SUPER_POISON.removeFrom(this);
        if (attackTimer() > 0) setVariant(variant() - 1);
        if (attackTimer() == 3 && windupTarget != null) {
            if (windupTarget instanceof LivingEntity victim && distanceToSqr(victim) < 36 && super.onWildyAttack(server, victim)) {
                victim.knockback(1, getX() - victim.getX(), getZ() - victim.getZ());
                victim.addEffect(ModEffects.SUPER_POISON.instance(1200, 3));
            }
            windupTarget = null;
            chooseAttack();
        }
        if (flames == 0) return;
        --flames;
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, getX(), getY(), getZ(),
                300, (10 - flames) * 0.5, 0.25, (10 - flames) * 0.5, 0);
        int damage = 30 + random.nextInt(40);
        for (LivingEntity victim : nearby(10 - flames, 0)) {
            //? if >=1.21.2 {
            victim.hurtServer(server, damageSources().indirectMagic(this, this), damage);
            //?} else {
            /*victim.hurt(damageSources().indirectMagic(this, this), damage);
            *///?}
            //? if >=1.21 {
            victim.igniteForSeconds(100);
            //?} else {
            /*victim.setSecondsOnFire(100);
            *///?}
        }
        if (flames == 0) chooseAttack();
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
                dropItem(level, ModItems.ZAMORAK_GODSWORD.get(), 1);
            } else if (j > 86) {
                dropItem(level, ModItems.SUBJUGATION_HOOD.get(), 1);
            } else if (j > 82) {
                dropItem(level, ModItems.SUBJUGATION_GOWN.get(), 1);
            } else if (j > 78) {
                dropItem(level, ModItems.SUBJUGATION_HOOD.get(), 1);
            } else if (j > 72) {
                dropItem(level, ModItems.SUBJUGATION_BOOTS.get(), 1);
            } else if (j > 68) {
                dropItem(level, ModItems.KRILS_CLEAVER.get(), 1);
            } else if (j > 64) {
                dropItem(level, ModItems.ZAMORAKIAN_SPEAR.get(), 1);
            } else if (j > 60) {
                dropItem(level, ModBlocks.RUNITE_ORE.get(), 12);
            } else if (j > 50) {
                dropItem(level, Blocks.GOLD_BLOCK, 7);
            } else if (j > 40) {
                dropItem(level, ModItems.COOKED_SWORDFISH.get(), 10);
            } else if (j > 30) {
                dropItem(level, ModItems.WINE_OF_ZAMORAK.get(), 4);
            } else if (j > 24) {
                dropItem(level, Blocks.DIAMOND_BLOCK, 3);
            } else if (j > 10){
                dropItem(level, Items.ENCHANTED_GOLDEN_APPLE, 2);
            } else {
                dropItem(level, Items.EMERALD, random.nextInt(30) + 15);
            }
        }
        if(random.nextInt(5) == 0){
            dropItem(level, ModItems.FROZEN_KEY_ZAMORAK.get(), 1);
        }
        if (recentlyHit && random.nextInt(200) - WildyLoot.looting(level, source) < 5) dropItem(level, ModItems.RUNE_BAR.get(), 15);
    }
}
