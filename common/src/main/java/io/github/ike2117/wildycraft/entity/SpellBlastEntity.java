package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared projectile for the eight ported 1.7.10 Wildycraft spell blasts ({@code EntityMagicBlast},
 * {@code EntityIceBlast}, {@code EntityAirBlast}, {@code EntityEarthBlast}, {@code EntityWeakenBlast},
 * {@code EntityDeathBlast}, {@code EntityPolyporeBlast}, {@code EntityBloodBlast}).
 */
public class SpellBlastEntity extends AbstractArrow {
    public static final ResourceKey<DamageType> MAGIC_BLAST_DAMAGE_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, WildycraftMod.id("magic_blast"));

    private static final String TAG_SPELL_KNOCKBACK = "SpellKnockback";
    private static final String TAG_SPELL_BASE_DAMAGE = "SpellBaseDamage";

    private final SpellElement element;
    private int spellKnockback;
    private double spellBaseDamage = 2.0D;

    public SpellBlastEntity(EntityType<? extends SpellBlastEntity> type, Level level, SpellElement element) {
        super(type, level);
        this.element = element;
        this.pickup = Pickup.DISALLOWED;
    }

    public SpellBlastEntity(Level level, LivingEntity shooter, SpellElement element) {
        //? if >=1.20.5 {
        super(element.entityType(), shooter, level, new ItemStack(element.pickupRune()), null);
        //?} else {
        /*super(element.entityType(), shooter, level);
        *///?}
        this.element = element;
        this.pickup = Pickup.DISALLOWED;
    }

    public SpellBlastEntity(Level level, double x, double y, double z, SpellElement element) {
        //? if >=1.20.5 {
        super(element.entityType(), x, y, z, level, new ItemStack(element.pickupRune()), null);
        //?} else {
        /*super(element.entityType(), x, y, z, level);
        *///?}
        this.element = element;
        this.pickup = Pickup.DISALLOWED;
    }

    public SpellElement element() {
        return element;
    }

    public int getSpellKnockback() {
        return spellKnockback;
    }

    public void setSpellKnockback(int spellKnockback) {
        this.spellKnockback = spellKnockback;
    }

    @Override
    public void setBaseDamage(double damage) {
        super.setBaseDamage(damage);
        this.spellBaseDamage = damage;
    }

    public double getSpellBaseDamage() {
        return spellBaseDamage;
    }

    public void igniteSpell(int seconds) {
        //? if >=1.20.5 {
        this.igniteForSeconds(seconds);
        //?} else {
        /*this.setSecondsOnFire(seconds);
        *///?}
    }

    //? if >=1.20.5 {
    @Override
    protected ItemStack getDefaultPickupItem() {
        // AbstractArrow's constructor invokes this before our subclass field is assigned.
        return new ItemStack(this.element != null ? this.element.pickupRune() : ModItems.FIRE_RUNE.get());
    }
    //?} else {
    /*@Override
    protected ItemStack getPickupItem() {
        return new ItemStack(this.element != null ? this.element.pickupRune() : ModItems.FIRE_RUNE.get());
    }
    *///?}

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && !isSpellInGround()) {
            Vec3 motion = this.getDeltaMovement();
            if (motion.lengthSqr() > 1.0E-4D) {
                for (int i = 0; i < 4; i++) {
                    this.level().addParticle(
                            element.trailParticle(),
                            this.getX() + motion.x * (double) i / 4.0D,
                            this.getY() + motion.y * (double) i / 4.0D,
                            this.getZ() + motion.z * (double) i / 4.0D,
                            -motion.x,
                            -motion.y + 0.2D,
                            -motion.z
                    );
                }
            }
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
        int dmg = Mth.ceil(Mth.clamp((double) speed * this.spellBaseDamage, 0.0D, Integer.MAX_VALUE));
        if (this.isCritArrow()) {
            dmg += this.random.nextInt(dmg / 2 + 2);
        }

        Entity owner = this.getOwner();
        DamageSource source = createDamageSource(level, owner);

        if (this.isOnFire() && !(target instanceof EnderMan)) {
            igniteTarget(target, 5);
        }

        boolean hurt;
        //? if >=26.1 {
        hurt = target.hurtServer((ServerLevel) level, source, (float) dmg);
        //?} else {
        /*hurt = target.hurt(source, (float) dmg);
        *///?}

        if (hurt && target instanceof LivingEntity living) {
            if (this.spellKnockback > 0) {
                double horiz = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
                if (horiz > 0.0D) {
                    double yLift = this.element == SpellElement.AIR ? 0.5D : 0.1D;
                    living.push(
                            motion.x * (double) this.spellKnockback * 0.6000000238418579D / horiz,
                            yLift,
                            motion.z * (double) this.spellKnockback * 0.6000000238418579D / horiz
                    );
                    living.hurtMarked = true;
                }
            }
            applyElementEffect(level, owner, living, dmg);
        }

        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!this.level().isClientSide()) {
            this.discard();
        }
    }

    private void applyElementEffect(Level level, Entity owner, LivingEntity living, int dmg) {
        switch (this.element) {
            case FIRE -> {
                if (!(living instanceof EnderMan)) {
                    igniteTarget(living, 5);
                }
            }
            case ICE -> living.addEffect(slowness());
            case AIR -> level.playSound(null, this.getX(), this.getY(), this.getZ(), explodeSound(),
                    this.getSoundSource(), 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
            case EARTH -> level.explode(owner != null ? owner : this, this.getX(), this.getY(), this.getZ(),
                    1.0F, Level.ExplosionInteraction.TNT);
            case WEAKEN -> {
                double attack = living.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                        ? living.getAttributeValue(Attributes.ATTACK_DAMAGE)
                        : 0.0D;
                int amp = Math.max((int) ((attack * 3.0D) / 2.0D), 5);
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, amp, true, true));
            }
            case DEATH -> living.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 10, true, true));
            case POLYPORE -> living.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 10, true, true));
            case BLOOD -> {
                if (owner instanceof LivingEntity shooter) {
                    // Exact Java integer division from EntityBloodBlast.java:335.
                    float heal = shooter instanceof Player ? (float) (dmg / 20) : (float) (dmg / 5);
                    if (heal > 0.0F) {
                        shooter.heal(heal);
                    }
                }
            }
        }
    }

    private boolean isSpellInGround() {
        //? if >=1.21.2 {
        return this.isInGround();
        //?} else {
        /*return this.inGround;
        *///?}
    }

    private DamageSource createDamageSource(Level level, Entity owner) {
        //? if >=1.21.2 {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MAGIC_BLAST_DAMAGE_TYPE), this, owner);
        //?} else {
        /*return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MAGIC_BLAST_DAMAGE_TYPE), this, owner);
        *///?}
    }

    private static void igniteTarget(Entity target, int seconds) {
        //? if >=1.20.5 {
        target.igniteForSeconds(seconds);
        //?} else {
        /*target.setSecondsOnFire(seconds);
        *///?}
    }

    private static MobEffectInstance slowness() {
        //? if >=1.21.2 {
        return new MobEffectInstance(MobEffects.SLOWNESS, 200, 5, true, true);
        //?} else {
        /*return new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 5, true, true);
        *///?}
    }

    private static SoundEvent explodeSound() {
        //? if >=1.20.5 {
        return SoundEvents.GENERIC_EXPLODE.value();
        //?} else {
        /*return SoundEvents.GENERIC_EXPLODE;
        *///?}
    }

    //? if >=26.1 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(TAG_SPELL_KNOCKBACK, this.spellKnockback);
        output.putDouble(TAG_SPELL_BASE_DAMAGE, this.spellBaseDamage);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.spellKnockback = input.getIntOr(TAG_SPELL_KNOCKBACK, 0);
        this.spellBaseDamage = input.getDoubleOr(TAG_SPELL_BASE_DAMAGE, 2.0D);
        super.setBaseDamage(this.spellBaseDamage);
        this.pickup = Pickup.DISALLOWED;
    }
    //?} else {
    /*@Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_SPELL_KNOCKBACK, this.spellKnockback);
        tag.putDouble(TAG_SPELL_BASE_DAMAGE, this.spellBaseDamage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.spellKnockback = tag.getInt(TAG_SPELL_KNOCKBACK);
        if (tag.contains(TAG_SPELL_BASE_DAMAGE)) {
            this.spellBaseDamage = tag.getDouble(TAG_SPELL_BASE_DAMAGE);
            super.setBaseDamage(this.spellBaseDamage);
        }
        this.pickup = Pickup.DISALLOWED;
    }
    *///?}
}
