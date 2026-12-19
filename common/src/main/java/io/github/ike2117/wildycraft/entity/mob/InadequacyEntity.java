package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class InadequacyEntity extends WildyBoss implements DreamMonster, WildyFearAttacker {
    public InadequacyEntity(EntityType<? extends InadequacyEntity> type, Level level) {
        super(type, level, 1800, true);
        addRangedGoal(0.51, 15, 12);
        ranged = random.nextBoolean();
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1800, 0.5, 200.0);
    }

    private boolean ranged;

    static void fear(LivingEntity victim, boolean stack) {
        if (ModEffects.BRAVERY.isActive(victim)) return;
        var current = ModEffects.FEAR.on(victim);
        victim.addEffect(ModEffects.FEAR.instance(2400, stack && current != null ? current.getAmplifier() + 1 : 0));
    }

    @Override
    protected boolean useRanged() { return ranged; }

    @Override
    protected void encounterTick(ServerLevel server) {
        for (LivingEntity victim : nearby(6, 0)) fear(victim, false);
        if (tickCount % 240 == 0) {
            ADoubtEntity doubt = new ADoubtEntity(ModEntities.A_DOUBT.get(), server);
            doubt.setPos(position());
            server.addFreshEntity(doubt);
        }
        if (tickCount % 160 == 0) ranged = random.nextBoolean();
    }

    @Override
    protected float incoming(DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            fear(attacker, false);
            if (ModEffects.FEAR.isActive(attacker)) return amount / 10;
        }
        return amount;
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        for (LivingEntity victim : nearby(1, 0)) if (victim != target) super.onWildyAttack(level, victim);
        return super.onWildyAttack(level, target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        for (LivingEntity victim : nearby(12, 6)) {
            var blast = new InadequacyBlastEntity(ModEntities.INADEQUACY_BLAST.get(), level());
            blast.setOwner(this);
            launch(victim, blast, 2);
        }
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int rolls = 1 + random.nextInt(1 + WildyLoot.looting(level, source));
        dropItem(level, ModItems.ASTRAL_SHARDS.get(), 6 + random.nextInt(5));
        dropItem(level, ModItems.LUNAR_LEATHER.get(), 9 + random.nextInt(5));
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 85) {
                dropItem(level, ModItems.LUNAR_RING.get(), 1);
            } else if (j > 80) {
                dropItem(level, ModItems.ASTRAL_RUNE.get(), 20);
            } else if (j > 60) {
                dropItem(level, ModItems.LUNAR_STAFF.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.BRAZIER.get(), 4);
            } else if (j > 40) {
                dropItem(level, ModItems.COOKED_SWORDFISH.get(), 20);
            } else if (j > 20) {
                dropItem(level, Blocks.DIAMOND_BLOCK, 5);
            } else if (j > 10){
                dropItem(level, Items.ENCHANTED_GOLDEN_APPLE, 2);
            } else {
                dropItem(level, Items.EMERALD, random.nextInt(10) + 5);
            }
        }
    }
}
