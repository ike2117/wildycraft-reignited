package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;

public final class MummyEntity extends WildyMonster {
    public MummyEntity(EntityType<? extends MummyEntity> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) setVariant(random.nextInt(2));
        setHealth(getMaxHealth());
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(500, 0.3, 4);
    }

    @Override
    protected void setVariant(int value) {
        super.setVariant(value);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(value == 1 ? 10 : 500);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(value == 1 ? 70 : 4);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (tickCount % 306 == 1 || tickCount % 306 == 6))
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(tickCount % 306 == 1 ? 0.9 : 0.3);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof SpellBlastEntity spell && spell.element() == SpellElement.FIRE)
            amount *= 4;
        else if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) amount *= 8;
        else amount /= 10;
        return super.onWildyHurt(level, source, amount);
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        int looting = WildyLoot.looting(level, source);
        int rolls = 1 + random.nextInt(1 + looting);
        int charmRoll = random.nextInt(1000);
        if (charmRoll > 960) {
            dropItem(level, ModItems.BLUE_CHARM.get(), 1);
        } else if (charmRoll > 950) {
            dropItem(level, ModItems.GREEN_CHARM.get(), 1);
        } else if (charmRoll > 930) {
            dropItem(level, ModItems.GOLD_CHARM.get(), 1);
        } else if (charmRoll > 900) {
            dropItem(level, ModItems.CRIMSON_CHARM.get(), 1);
        }
        for (int roll = 0; roll < rolls; ++roll) {
            double i = random.nextInt(100);
            if (i > 60) {
                dropItem(level, Items.ROTTEN_FLESH, random.nextInt(3) + 2);
            } else if (i > 57) {
                dropItem(level, ModItems.EMERALD_AMULET.get(), 1);
            } else if (i > 54) {
                dropItem(level, ModItems.EMERALD_RING.get(), 1);
            } else if (i > 51) {
                dropItem(level, ModItems.AMULET_OF_MAGIC.get(), 1);
            } else if (i > 48) {
                dropItem(level, ModItems.EMERALD_AMULET.get(), 1);
            } else if (i > 45) {
                dropItem(level, ModItems.SAPPHIRE_RING.get(), 1);
            } else if (i > 40) {
                dropItem(level, ModItems.RUNE_LONGSWORD.get(), 1);
            } else if (i > 38) {
                dropItem(level, ModItems.BLOOD_STAFF.get(), 1);
            } else if (i > 36) {
                dropItem(level, ModItems.RUNE_SHIELD.get(), 1);
            } else if (i > 30) {
                dropItem(level, Items.PAPER, 10);
            } else if (i > 25) {
                dropItem(level, Items.GOLD_INGOT, 5);
            } else if (i > 15) {
                dropItem(level, Items.STRING, 5);
                dropItem(level, ModItems.ASH.get(), 1);
                dropItem(level, Items.BLAZE_POWDER, 1);
            } else {
                dropItem(level, ModItems.ANCIENT_STAFF_PIECE.get(), 1);
            }
        }
    }
}
