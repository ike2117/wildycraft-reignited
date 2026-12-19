package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
//? if >=1.21.2 {
import net.minecraft.world.entity.EntitySpawnReason;
//?} else {
/*import net.minecraft.world.entity.MobSpawnType;
*///?}
//? if <1.21 {
/*import net.minecraft.world.entity.MobType;
*///?}
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}

public abstract class WildyMonster extends Monster {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(WildyMonster.class, EntityDataSerializers.INT);

    /** The killing blow while {@link #dropWildyLoot} runs, for the rare drop advancements. */
    private DamageSource lootSource;

    protected WildyMonster(EntityType<? extends WildyMonster> type, Level level) {
        super(type, level);
    }

    protected static AttributeSupplier.Builder stats(double health, double speed, double attack) {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.ATTACK_DAMAGE, attack);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        boolean hound = this instanceof WildyHound;
        double speed = this instanceof DagannothMotherEntity ? 0.31 : this instanceof GeneralGraardorEntity ? 0.91
                : this instanceof KrilTsutsarothEntity || this instanceof InadequacyEntity ? 0.51
                : hound ? 1.3 : this instanceof GreenDragonEntity ? 0.91 : this instanceof DesertLizardEntity ? 1.1 : 1;
        goalSelector.addGoal(4, new MeleeAttackGoal(this, speed, hound));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        HurtByTargetGoal retaliation = new HurtByTargetGoal(this);
        if (hound || this instanceof MorytaniaMob || this instanceof BlackDemonEntity
                || this instanceof WhiteKnightEntity || this instanceof ImpHunterEntity
                || this instanceof PlayerKillerEntity || this instanceof BlackKnightEntity || this instanceof DagannothEntity) retaliation.setAlertOthers();
        targetSelector.addGoal(1, retaliation);
        if (!(this instanceof WhiteKnightEntity || this instanceof DesertLizardEntity || this instanceof GreenDragonEntity
                || this instanceof BlueDragonEntity || this instanceof AbyssalDemonEntity
                || this instanceof InfernalMageEntity || this instanceof AberrantSpectreEntity
                || this instanceof GargoyleEntity || this instanceof NechryaelEntity
                || this instanceof PlayerKillerEntity || this instanceof BlackKnightEntity
                || this instanceof DagannothEntity || this instanceof DeathSpawnEntity)) {
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 0, true, false, null) {
                @Override
                public boolean canUse() {
                    return (!(WildyMonster.this instanceof ScorpionEntity)
                            || level().getMaxLocalRawBrightness(blockPosition()) > 7) && super.canUse();
                }
            });
        }
    }

    public static boolean checkWildyMonsterSpawnRules(EntityType<? extends Mob> type,
            ServerLevelAccessor level,
            //? if >=1.21.2 {
            EntitySpawnReason reason,
            //?} else {
            /*MobSpawnType reason,
            *///?}
            BlockPos pos, RandomSource random) {
        if (type == io.github.ike2117.wildycraft.registry.ModEntities.RS_GHAST.get())
            return level.getDifficulty() != Difficulty.PEACEFUL && random.nextInt(20) == 0;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (type == io.github.ike2117.wildycraft.registry.ModEntities.DAGANNOTH.get()) {
            var floor = level.getBlockState(pos.below());
            if (floor.is(net.minecraft.tags.BlockTags.PLANKS) || floor.is(Blocks.GRAVEL) || floor.is(Blocks.HAY_BLOCK)) return false;
        }
        if ((type == io.github.ike2117.wildycraft.registry.ModEntities.RS_GHOUL.get()
                || type == io.github.ike2117.wildycraft.registry.ModEntities.WEREWOLF.get())
                && level.getBlockState(pos.below()).is(Blocks.STONE_BRICKS)) return false;
        return Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    @Override
    //? if >=1.21 {
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
    //?} else {
    /*protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        ServerLevel level = (ServerLevel) level();
    *///?}
        lootSource = source;
        try {
            dropWildyLoot(level, source, recentlyHit);
        } finally {
            lootSource = null;
        }
    }

    /** Awards the kill advancements after the drops, as the 1.7.10 {@code onDeath} overrides did after {@code super.onDeath}. */
    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        if (!wasDead && dead && !level().isClientSide()) {
            WildyAdvancements.onMobKilled(this, source);
        }
    }

    protected abstract void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit);

    protected void dropItem(ServerLevel level, ItemLike item, int count) {
        dropStack(level, new ItemStack(item, count));
    }

    protected void dropStack(ServerLevel level, ItemStack stack) {
        WildyAdvancements.onMobDrop(this, lootSource, stack);
        //? if >=1.21.2 {
        spawnAtLocation(level, stack);
        //?} else {
        /*spawnAtLocation(stack);
        *///?}
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return onWildyHurt(level, source, amount);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        return onWildyAttack(level, target);
    }
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        return level() instanceof ServerLevel server && onWildyHurt(server, source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return level() instanceof ServerLevel server && onWildyAttack(server, target);
    }
    *///?}

    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        //? if >=1.21.2 {
        return super.hurtServer(level, source, amount);
        //?} else {
        /*return super.hurt(source, amount);
        *///?}
    }

    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        //? if >=1.21.2 {
        return super.doHurtTarget(level, target);
        //?} else {
        /*return super.doHurtTarget(target);
        *///?}
    }

    //? if <1.21 {
    /*@Override
    public MobType getMobType() {
        if (this instanceof MummyEntity || this instanceof CrawlingHandEntity || this instanceof BansheeEntity
                || this instanceof AberrantSpectreEntity || this instanceof NechryaelEntity || this instanceof DeathSpawnEntity) return MobType.UNDEAD;
        if (this instanceof ImpEntity || this instanceof ScorpionEntity || this instanceof ScarabSwarmEntity
                || this instanceof RockCrabEntity)
            return MobType.ARTHROPOD;
        return super.getMobType();
    }
    *///?}

    @Override
    //? if >=1.20.5 {
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
    //?} else {
    /*protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
    *///?}
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    protected void setVariant(int variant) {
        entityData.set(VARIANT, variant);
    }

    //? if >=26.1 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Type", variant());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setVariant(input.getIntOr("Type", 0));
    }
    //?} else {
    /*@Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Type", variant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Type"));
    }
    *///?}
}
