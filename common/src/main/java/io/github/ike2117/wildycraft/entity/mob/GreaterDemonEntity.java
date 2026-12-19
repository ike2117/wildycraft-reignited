package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class GreaterDemonEntity extends WildyMonster implements ZamorakianDemon, WildyDemon {
    public GreaterDemonEntity(EntityType<? extends GreaterDemonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(270, 0.3, 32);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        int charmRoll = random.nextInt(100);
        if (charmRoll > 98) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 97) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 95) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (charmRoll > 92) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 97) {
                dropItem(level, ModItems.RUNE_MED_HELM.get(), 1);
            } else if (i > 93) {
                dropItem(level, ModItems.RUNE_SHIELD.get(), 1);
            } else if (i > 85) {
                dropItem(level, ModItems.AGILE_LEGS.get(), 1);
            } else if (i > 80) {
                dropItem(level, ModItems.ADAMANT_PLATELEGS.get(), 1);
            } else if (i > 60) {
                dropItem(level, Items.GOLD_INGOT, 3);
            } else if (i > 45) {
                if (random.nextInt(10) > 5) {
                    dropItem(level, ModItems.FIRE_RUNE.get(), 37);
                } else {
                    dropItem(level, ModItems.FIRE_RUNE.get(), 37);
                    dropItem(level, ModItems.FIRE_RUNE.get(), 38);
                }
            } else if (i > 25) {
                double j = random.nextInt(100);
                if (j > 50) {
                    dropItem(level, ModItems.MITHRIL_SHIELD.get(), 1);
                }
                if (j > 50) {
                    dropItem(level, Items.IRON_AXE, 1);
                }
                if (j > 50) {
                    dropItem(level, Items.IRON_SWORD, 1);
                }
            } else if (i > 20) {
                dropItem(level, ModItems.DEATH_RUNE.get(), 25);
            } else if (i > 10) {
                dropItem(level, Items.TORCH, 15);
            } else {
                dropItem(level, Items.LAVA_BUCKET, 1);
            }
        }
    }
}
