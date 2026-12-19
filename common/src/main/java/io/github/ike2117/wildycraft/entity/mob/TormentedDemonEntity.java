package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.combat.CreatureWeaponBonuses;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class TormentedDemonEntity extends WildyRangedMonster implements WildyDemon {
    public TormentedDemonEntity(EntityType<? extends TormentedDemonEntity> type, Level level) {
        super(type, level);
        setVariant(320);
        addRangedGoal(1.0F, 30, 15.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1000, 0.3, 60);
    }

    // The shared tracked integer carries the combat timers and styles to the model.
    public int attackTimer() { return variant() & 511; }
    public int animationTimer() { return (variant() >> 9) & 31; }
    public int attackStyle() { return (variant() >> 14) & 3; }
    private int protection() { return (variant() >> 16) & 3; }
    private int shieldDelay() { return variant() >>> 18; }
    private final float[] incoming = new float[3];
    private int shieldFlash;

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        int timer = attackTimer();
        int style = attackStyle();
        if (timer == 0) {
            timer = 320;
            style = protection() == 0 ? 1 + random.nextInt(2) : random.nextInt(3);
        } else {
            if (timer == 20) playSound(net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, 1, 1);
            timer--;
        }
        if (shieldDelay() == 0 && shieldFlash > 0) {
            shieldFlash--;
            for (int i = 0; i < 50; i++) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                        getX() + 2 * Math.cos(i / 4.0), getY() + i * 0.1, getZ() + 2 * Math.sin(i / 4.0),
                        1, 0, 0, 0, 0);
            }
        }
        setVariant(timer | Math.max(0, animationTimer() - 1) << 9 | style << 14
                | protection() << 16 | Math.max(0, shieldDelay() - 1) << 18);
    }

    @Override
    protected boolean useRanged() {
        return attackStyle() != 0;
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        if (animationTimer() != 0) return false;
        setVariant((variant() & ~(31 << 9)) | 30 << 9);
        return super.onWildyAttack(level, target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        setVariant((variant() & ~(31 << 9)) | 10 << 9);
        if (attackStyle() == 2) spell(target, SpellElement.FIRE, 62, 2);
        else arrow(target, 62, 2);
        if (attackTimer() < 40) {
            TDSplashEntity splash = new TDSplashEntity(ModEntities.TD_SPLASH.get(), level());
            splash.setOwner(this);
            launch(target, splash, 1);
        }
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.onWildyHurt(level, source, amount);
        }
        int style = source.getDirectEntity() instanceof SpellBlastEntity || source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                ? 2 : source.is(DamageTypeTags.IS_PROJECTILE) ? 1 : 0;
        if (style == protection()) return false;
        incoming[style] += amount;
        if (incoming[0] + incoming[1] + incoming[2] > 70) {
            int next = incoming[1] > incoming[0] ? (incoming[1] > incoming[2] ? 1 : 2)
                    : (incoming[2] > incoming[0] ? 2 : 0);
            setVariant((variant() & ~(3 << 16)) | next << 16);
            java.util.Arrays.fill(incoming, 0);
        }
        if (CreatureWeaponBonuses.isSilverlightHit(source)) setVariant((variant() & 0x3ffff) | 1200 << 18);
        shieldFlash = 10;
        return super.onWildyHurt(level, source, shieldDelay() == 0 ? amount * 0.25F : amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1;
        if (random.nextInt(100) < looting * 3) {
            rolls++;
        }
        double k = random.nextInt(100);
        if (k > 60) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 3);
        } else if (k > 50) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 3);
        } else if (k > 35) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 3);
        } else if (k > 20) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 3);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 80) {
                dropItem(level, ModItems.DRAGON_PLATEBODY.get(), 1);
            } else if (i > 60) {
                dropItem(level, ModItems.ADAMANT_HATCHET.get(), 1);
                dropItem(level, ModItems.RUNE_LONGSWORD.get(), 1);
                dropItem(level, ModItems.RUNE_PLATEBODY.get(), 1);
                dropItem(level, ModItems.RUNE_SHIELD.get(), 1);
                dropItem(level, ModItems.RUNE_MED_HELM.get(), 1);
            } else if (i > 40) {
                dropItem(level, Items.MELON_SEEDS, 10);
                dropItem(level, Items.GOLDEN_APPLE, 5);
                dropItem(level, Items.PUMPKIN_PIE, 4);
                dropItem(level, ModItems.COOKED_SWORDFISH.get(), 10);
                dropItem(level, Items.COOKIE, 15);
                dropItem(level, Items.GOLD_INGOT, 5);
            } else if (i > 20) {
                dropItem(level, ModItems.SAPPHIRE.get(), 2);
                dropItem(level, Items.EMERALD, 15);
                dropItem(level, ModItems.RUBY.get(), 2);
                dropItem(level, Items.DIAMOND, 4);
                dropItem(level, Items.IRON_INGOT, 15);
                dropItem(level, Items.COAL, 25);
                dropItem(level, ModItems.ADAMANT_BAR.get(), 4);
                dropItem(level, ModItems.RUNE_BAR.get(), 8);
            } else {
                dropItem(level, ModItems.BLOOD_RUNE.get(), 40);
                dropItem(level, ModItems.DEATH_RUNE.get(), 40);
                dropItem(level, ModItems.SOUL_RUNE.get(), 40);
                dropItem(level, Items.BLAZE_ROD, 5);
                dropItem(level, Items.GOLD_INGOT, 10);
                dropItem(level, Items.DIAMOND, 2);
            }
        }
    }
}
