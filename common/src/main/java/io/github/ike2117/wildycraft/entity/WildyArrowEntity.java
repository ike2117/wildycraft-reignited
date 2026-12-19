package io.github.ike2117.wildycraft.entity;

import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared base for the 1.7.10 Wildycraft arrows ({@code EntityRuneArrow}, {@code EntityMagicArrow},
 * {@code EntityChinchompaProjectile}), which copied the 1.7.10 {@code EntityArrow} hit logic: damage is
 * {@code ceil(speed * base)} plus a random crit bonus, the source is an arrow, knockback comes from the bow's Punch, and
 * a failed hit bounces the projectile back. The bow's enchantments are applied by the bow when shooting, never again
 * here.
 */
public abstract class WildyArrowEntity extends AbstractArrow {
    private static final String TAG_WILDY_BASE_DAMAGE = "WildyBaseDamage";
    private static final String TAG_WILDY_KNOCKBACK = "WildyKnockback";

    private double wildyBaseDamage;
    private int wildyKnockback;
    protected int ticksInAir;

    protected WildyArrowEntity(EntityType<? extends WildyArrowEntity> type, Level level, double baseDamage) {
        super(type, level);
        setBaseDamage(baseDamage);
    }

    protected WildyArrowEntity(EntityType<? extends WildyArrowEntity> type, LivingEntity shooter, Level level,
                               ItemStack pickup, double baseDamage) {
        //? if >=1.20.5 {
        super(type, shooter, level, pickup, null);
        //?} else {
        /*super(type, shooter, level);
        *///?}
        setBaseDamage(baseDamage);
    }

    protected WildyArrowEntity(EntityType<? extends WildyArrowEntity> type, double x, double y, double z, Level level,
                               ItemStack pickup, double baseDamage) {
        //? if >=1.20.5 {
        super(type, x, y, z, level, pickup, null);
        //?} else {
        /*super(type, x, y, z, level);
        *///?}
        setBaseDamage(baseDamage);
    }

    @Override
    public void setBaseDamage(double damage) {
        super.setBaseDamage(damage);
        this.wildyBaseDamage = damage;
    }

    public double getWildyBaseDamage() {
        return wildyBaseDamage;
    }

    public int getWildyKnockback() {
        return wildyKnockback;
    }

    public void setWildyKnockback(int knockback) {
        this.wildyKnockback = knockback;
    }

    public void ignite(int seconds) {
        //? if >=1.20.5 {
        this.igniteForSeconds(seconds);
        //?} else {
        /*this.setSecondsOnFire(seconds);
        *///?}
    }

    protected boolean isWildyInGround() {
        //? if >=1.21.2 {
        return this.isInGround();
        //?} else {
        /*return this.inGround;
        *///?}
    }

    /** Whether the hit damage gets the random crit bonus. */
    protected boolean isWildyCrit() {
        return this.isCritArrow();
    }

    /** 1.7.10 arrows lost 20% of their speed per tick in water; modern arrows lose 40%. */
    @Override
    protected float getWaterInertia() {
        return 0.8F;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isWildyInGround()) {
            ++this.ticksInAir;
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        Level level = this.level();
        if (level.isClientSide()) {
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        float speed = (float) motion.length();
        int dmg = Mth.ceil(Mth.clamp((double) speed * this.wildyBaseDamage, 0.0D, Integer.MAX_VALUE));
        if (isWildyCrit()) {
            dmg += this.random.nextInt(dmg / 2 + 2);
        }

        Entity owner = this.getOwner();
        DamageSource source = this.damageSources().arrow(this, owner != null ? owner : this);

        if (this.isOnFire() && !(target instanceof EnderMan)) {
            igniteTarget(target, 5);
        }

        boolean hurt;
        //? if >=26.1 {
        hurt = target.hurtServer((ServerLevel) level, source, (float) dmg);
        //?} else {
        /*hurt = target.hurt(source, (float) dmg);
        *///?}

        if (hurt) {
            if (target instanceof LivingEntity living) {
                onLivingHurt(living, owner);
                living.setArrowCount(living.getArrowCount() + 1);
                if (this.wildyKnockback > 0) {
                    double horiz = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
                    if (horiz > 0.0D) {
                        living.push(
                                motion.x * (double) this.wildyKnockback * 0.6000000238418579D / horiz,
                                0.1D,
                                motion.z * (double) this.wildyKnockback * 0.6000000238418579D / horiz
                        );
                        living.hurtMarked = true;
                    }
                }
                if (owner instanceof LivingEntity) {
                    //? if >=1.20.5 {
                    EnchantmentHelper.doPostAttackEffects((ServerLevel) level, living, source);
                    //?} else {
                    /*EnchantmentHelper.doPostHurtEffects(living, owner);
                    EnchantmentHelper.doPostDamageEffects((LivingEntity) owner, living);
                    *///?}
                }
                if (owner instanceof ServerPlayer shooter && target != owner && target instanceof Player) {
                    shooter.connection.send(new ClientboundGameEventPacket(arrowHitPlayerEvent(), 0.0F));
                }
            }
            onEntityHurt(target);
        } else if (canBounce()) {
            this.setDeltaMovement(motion.scale(-0.10000000149011612D));
            this.setYRot(this.getYRot() + 180.0F);
            this.yRotO += 180.0F;
            this.ticksInAir = 0;
        }
    }

    /** Runs before arrow count and knockback when this projectile hurts a living entity. */
    protected void onLivingHurt(LivingEntity living, Entity owner) {
    }

    /** Runs after this projectile hurt {@code target}: rune and magic arrows play the bow-hit sound and vanish. */
    protected void onEntityHurt(Entity target) {
        playBowHitSound();
        if (!(target instanceof EnderMan)) {
            this.discard();
        }
    }

    /** Whether a hit that did no damage bounces the projectile back (1.7.10 rune and magic arrows: always). */
    protected boolean canBounce() {
        return true;
    }

    protected void playBowHitSound() {
        this.playSound(SoundEvents.ARROW_HIT, 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
    }

    private static ClientboundGameEventPacket.Type arrowHitPlayerEvent() {
        //? if >=26.1 {
        return ClientboundGameEventPacket.PLAY_ARROW_HIT_SOUND;
        //?} else {
        /*return ClientboundGameEventPacket.ARROW_HIT_PLAYER;
        *///?}
    }

    protected static void igniteTarget(Entity target, int seconds) {
        //? if >=1.20.5 {
        target.igniteForSeconds(seconds);
        //?} else {
        /*target.setSecondsOnFire(seconds);
        *///?}
    }

    //? if >=26.1 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putDouble(TAG_WILDY_BASE_DAMAGE, this.wildyBaseDamage);
        output.putInt(TAG_WILDY_KNOCKBACK, this.wildyKnockback);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setBaseDamage(input.getDoubleOr(TAG_WILDY_BASE_DAMAGE, this.wildyBaseDamage));
        this.wildyKnockback = input.getIntOr(TAG_WILDY_KNOCKBACK, 0);
    }
    //?} else {
    /*@Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble(TAG_WILDY_BASE_DAMAGE, this.wildyBaseDamage);
        tag.putInt(TAG_WILDY_KNOCKBACK, this.wildyKnockback);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_WILDY_BASE_DAMAGE)) {
            setBaseDamage(tag.getDouble(TAG_WILDY_BASE_DAMAGE));
        }
        this.wildyKnockback = tag.getInt(TAG_WILDY_KNOCKBACK);
    }
    *///?}
}
