package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class BlackDemonEntity extends WildyMonster implements ZamorakianDemon, WildyDemon {
    public BlackDemonEntity(EntityType<? extends BlackDemonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(450, 0.3, 65);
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
            if (i > 95) {
                dropItem(level, ModItems.RUNE_MED_HELM.get(), 1);
            } else if (i > 93) {
                dropItem(level, ModItems.RUNE_PLATEBODY.get(), 1);
            } else if (i > 90) {
                dropItem(level, ModItems.MITHRIL_SHIELD.get(), 1);
            } else if (i > 80) {
                dropItem(level, ModItems.AGILE_TOP.get(), 1);
            } else if (i > 60) {
                dropItem(level, Items.GOLD_INGOT, 7);
            } else if (i > 45) {
                dropItem(level, ModItems.AIR_RUNE.get(), 50);
                dropItem(level, ModItems.FIRE_RUNE.get(), 37);
                if (random.nextInt(10) > 5) {
                    dropItem(level, ModItems.BLOOD_RUNE.get(), 7);
                }
            } else if (i > 25) {
                double j = random.nextInt(100);
                if (j > 50) {
                    dropItem(level, ModItems.BLACK_LONGSWORD.get(), 1);
                }
                if (j > 50) {
                    dropItem(level, Items.IRON_AXE, 1);
                }
                if (j > 50) {
                    dropItem(level, Items.IRON_SWORD, 1);
                }
            } else if (i > 20) {
                dropItem(level, ModItems.COOKED_SWORDFISH.get(), 3);
            } else if (i > 10) {
                dropItem(level, Items.GOLDEN_APPLE, 2);
            } else {
                dropItem(level, Items.LAVA_BUCKET, 3);
            }
        }
    }
}
