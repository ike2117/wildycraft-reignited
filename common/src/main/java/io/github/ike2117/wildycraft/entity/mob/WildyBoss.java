package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModEffects;
import io.github.ike2117.wildycraft.registry.ModEntities;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.level.Level;
import java.util.List;

abstract class WildyBoss extends WildyRangedMonster {
    private final ServerBossEvent bar;
    private final float legacyHealth;

    WildyBoss(EntityType<? extends WildyBoss> type, Level level, float health, boolean showBar) {
        super(type, level);
        legacyHealth = health;
        bar = showBar ? new ServerBossEvent(
                //? if >=26.1 {
                java.util.UUID.randomUUID(),
                //?}
                getDisplayName(), BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.PROGRESS) : null;
        if (this instanceof DreamMonster || this instanceof GeneralGraardorEntity || this instanceof ZamorakianDemon) {
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 0, true, false,
                    //? if >=1.21.2 {
                    (target, server) -> enemy(target)));
                    //?} else {
                    /*this::enemy));
                    *///?}
        }
    }

    protected boolean enemy(LivingEntity target) {
        if (this instanceof DreamMonster) return !(target instanceof DreamMonster);
        if (this instanceof ZamorakianDemon) return !(target instanceof ZamorakianDemon);
        return target.getType() != getType();
    }

    protected List<LivingEntity> nearby(double radius, double height) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, height, radius), this::enemy);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bar != null) bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bar != null) bar.removePlayer(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (bar != null) {
                bar.setProgress(getHealth() / getMaxHealth());
                bar.setName(getDisplayName());
            }
            if (isAlive()) encounterTick(server);
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean firstDeath = !dead;
        super.die(source);
        if (!firstDeath || !dead || !(level() instanceof ServerLevel server)) return;
        if ((this instanceof InadequacyEntity || this instanceof ADoubtEntity || this instanceof IllusiveEntity)
                && source.getEntity() instanceof LivingEntity killer) {
            ModEffects.FEAR.removeFrom(killer);
            killer.addEffect(ModEffects.BRAVERY.instance(600, 0));
        }
        if (this instanceof InadequacyEntity) {
            advance(server, new EverlastingEntity(ModEntities.THE_EVERLASTING.get(), server), "How long can you last?...");
        } else if (this instanceof EverlastingEntity) {
            advance(server, new UntouchableEntity(ModEntities.THE_UNTOUCHABLE.get(), server), "Can you overcome the challenge?...");
        } else if (this instanceof UntouchableEntity) {
            advance(server, new IllusiveEntity(ModEntities.THE_ILLUSIVE.get(), server), "Can you finish the fight?...");
        }
    }

    private void advance(ServerLevel server, WildyBoss next, String message) {
        next.setPos(position());
        server.addFreshEntity(next);
        for (var player : server.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class,
                getBoundingBox().inflate(20, 12, 20))) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(message));
        }
    }

    protected void encounterTick(ServerLevel server) {}

    @Override
    protected final boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.onWildyHurt(level, source, amount);
        if (!(this instanceof EverlastingEntity || this instanceof UntouchableEntity ||
                this instanceof ADoubtEntity || this instanceof DelrithEntity)
                && (source.is(DamageTypes.CACTUS) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.FALL))) return false;
        // Vanilla caps max health at 1024 on some targets. Preserve the original damage budget.
        return super.onWildyHurt(level, source, incoming(source, amount) * Math.min(1F, getMaxHealth() / legacyHealth));
    }

    protected float incoming(DamageSource source, float amount) {
        return amount;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {}
}
