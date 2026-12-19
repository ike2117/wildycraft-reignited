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

public final class CrawlingHandEntity extends WildyMonster {
    public CrawlingHandEntity(EntityType<? extends CrawlingHandEntity> type, Level level) {
        super(type, level);
        setVariant(random.nextInt(3));
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(50, 0.3, 7);
    }

    @Override
    protected void setVariant(int value) {
        super.setVariant(value);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(variant() == 1 ? 15 : variant() == 2 ? 70 : 50);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(variant() == 1 ? 3 : variant() == 2 ? 15 : 7);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide()) refreshDimensions();
    }

    @Override
    //? if >=1.20.5 {
    public EntityDimensions getDefaultDimensions(Pose pose) {
    //?} else {
    /*public EntityDimensions getDimensions(Pose pose) {
    *///?}
        return switch (variant()) {
            case 1 -> EntityDimensions.scalable(0.2F, 0.4F);
            case 2 -> EntityDimensions.scalable(1.2F, 2.4F);
            default -> EntityDimensions.scalable(0.8F, 1.3F);
        };
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        double k = random.nextInt(1000);
        if (k > 998) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (k > 991) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (k > 791) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (k > 781) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 42) {
                dropItem(level, Items.ROTTEN_FLESH, random.nextInt(2) + 1);
            } else if (i > 40) {
                dropItem(level, ModItems.DARK_MYSTIC_GLOVES.get(), 1);
            } else if (i > 32) {
                dropItem(level, ModItems.YELLOW_GLOVES.get(), 1);
            } else if (i > 24) {
                dropItem(level, ModItems.RED_GLOVES.get(), 1);
            } else if (i > 16) {
                dropItem(level, ModItems.PURPLE_GLOVES.get(), 1);
            } else if (i > 8) {
                dropItem(level, ModItems.TEAL_GLOVES.get(), 1);
            } else {
                dropItem(level, ModItems.GREY_GLOVES.get(), 1);
            }
        }
    }
}
