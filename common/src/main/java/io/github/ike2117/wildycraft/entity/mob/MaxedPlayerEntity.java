package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class MaxedPlayerEntity extends WildyRangedMonster {
    public MaxedPlayerEntity(EntityType<? extends MaxedPlayerEntity> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.MYSTIC_FIRE_STAFF.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        addRangedGoal(0.3F, 30, 10.0F);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, true));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1390, 0.9, 10);
    }

    private int unanswered;
    private int hits = 2;
    private boolean switchWeapon;

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        heal(1);
        if (!switchWeapon && unanswered <= 10) return;
        switchWeapon = false;
        unanswered = 0;
        boolean hard = level().getDifficulty() == net.minecraft.world.Difficulty.HARD;
        int choice = random.nextInt(hard ? 10 : 6);
        Item weapon = switch (choice) {
            case 9 -> ModItems.BODY_STAFF.get();
            case 8 -> ModItems.DEATH_STAFF.get();
            case 7 -> ModItems.BLOOD_STAFF.get();
            case 6 -> ModItems.POLYPORE_STAFF.get();
            case 5 -> ModItems.ZARYTE_BOW.get();
            case 4 -> hard ? ModItems.CHAOTIC_LONGSWORD.get() : ModItems.DRAGON_LONGSWORD.get();
            case 3 -> ModItems.MYSTIC_AIR_STAFF.get();
            case 2 -> ModItems.MYSTIC_ICE_STAFF.get();
            case 1 -> ModItems.MYSTIC_EARTH_STAFF.get();
            default -> ModItems.MYSTIC_FIRE_STAFF.get();
        };
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        if (choice == 4) getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(hard ? 120 : 60);
        setVariant(choice);
    }

    @Override
    protected boolean useRanged() { return variant() != 4; }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        SpellElement element = switch (variant()) {
            case 9 -> SpellElement.WEAKEN;
            case 8 -> SpellElement.DEATH;
            case 7 -> SpellElement.BLOOD;
            case 6 -> SpellElement.POLYPORE;
            case 3 -> SpellElement.AIR;
            case 2 -> SpellElement.ICE;
            case 1 -> SpellElement.EARTH;
            default -> SpellElement.FIRE;
        };
        for (int i = 0; i < 10; i++) {
            if (variant() == 5) arrow(target, 52, 12);
            else spell(target, element, 37, 12);
        }
        switchWeapon = true;
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        if (--hits < 0) {
            switchWeapon = true;
            hits = 2;
        }
        return super.onWildyAttack(level, target);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (!super.onWildyHurt(level, source, amount)) return false;
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) unanswered++;
        return true;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls;
        if (source.getEntity() instanceof Player) {
            double k = random.nextInt(1000);
            if (k > 750) {
                dropItem(level, ModItems.BLUE_CHARM.get(), 20);
            } else if (k > 500) {
                dropItem(level, ModItems.CRIMSON_CHARM.get(), 20);
            } else if (k > 250) {
                dropItem(level, ModItems.GREEN_CHARM.get(), 20);
            } else {
                dropItem(level, ModItems.GOLD_CHARM.get(), 20);
            }
        }
        rolls = 1 + random.nextInt(1 + looting);
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (recentlyHit) {
                if (j > 93) {
                    dropItem(level, ModItems.DRAGON_PLATEBODY.get(), 1);
                } else if (j > 83) {
                    dropStack(level, getMainHandItem().copy());
                } else {
                    dropItem(level, Items.NETHER_STAR, 1);
                }
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.RUNE_BAR.get(), 15);
        }
    }
}
