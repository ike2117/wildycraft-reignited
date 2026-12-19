package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
//?} else {
/*import net.minecraft.world.entity.projectile.Snowball;
*///?}
import net.minecraft.world.effect.MobEffects;

public final class DesertLizardEntity extends WildyMonster {
    public DesertLizardEntity(EntityType<? extends DesertLizardEntity> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) setVariant(random.nextInt(5));
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(50, 0.35, 15);
    }

    @Override
    protected void setVariant(int value) {
        super.setVariant(Math.max(0, Math.min(4, value)));
        int size = variant() * variant();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(50 + 10 * size);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(15 + size);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide()) refreshDimensions();
    }

    public float renderScale() {
        return switch (variant()) {
            case 1 -> 0.8F;
            case 2 -> 1F;
            case 3 -> 1.2F;
            case 4 -> 1.5F;
            default -> 0.5F;
        };
    }

    @Override
    //? if >=1.20.5 {
    public EntityDimensions getDefaultDimensions(Pose pose) {
    //?} else {
    /*public EntityDimensions getDimensions(Pose pose) {
    *///?}
        return switch (variant()) {
            case 1 -> EntityDimensions.scalable(1.4F, 1.1F);
            case 2 -> EntityDimensions.scalable(1.9F, 1.5F);
            case 3 -> EntityDimensions.scalable(2.2F, 1.7F);
            case 4 -> EntityDimensions.scalable(3F, 2F);
            default -> EntityDimensions.scalable(1F, 0.8F);
        };
    }

    @Override
    public void tick() {
        super.tick();
        //? if >=26.1 {
        removeEffect(MobEffects.SLOWNESS);
        //?} else {
        /*removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        *///?}
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof SpellBlastEntity spell && spell.element() == SpellElement.ICE)
            amount *= 1.5F;
        else if (source.getDirectEntity() instanceof Snowball) amount = 5;
        else amount /= 1.5F;
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(looting + 1);
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (j > 80) {
                dropItem(level, Items.BONE, 5);
            } else if (j > 65) {
                dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
            } else if (j > 50) {
                dropItem(level, ModItems.MITHRIL_BAR.get(), 3);
            } else if (j > 40) {
                dropItem(level, ModItems.FIRE_RUNE.get(), 8);
            } else if (j > 30) {
                dropItem(level, ModItems.LIGHT_MYSTIC_GLOVES.get(), 1);
            } else if (j > 25) {
                dropItem(level, ModItems.RUNE_BAR.get(), 1);
            } else if (j > 10) {
                dropItem(level, Items.GOLD_INGOT, 5);
            } else if (j > 5) {
                dropItem(level, Items.COAL, 5);
            } else {
                dropItem(level, ModItems.UGTHANKI_KEBAB.get(), 1);
            }
        }
        if (recentlyHit && random.nextInt(200) < 5 + looting) {
            dropItem(level, ModItems.ADAMANT_BAR.get(), 1);
        }
    }
}
