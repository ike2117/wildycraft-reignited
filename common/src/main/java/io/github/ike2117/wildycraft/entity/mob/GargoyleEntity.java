package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class GargoyleEntity extends WildyRangedMonster implements MorytaniaMob {
    public GargoyleEntity(EntityType<? extends GargoyleEntity> type, Level level) {
        super(type, level);
        addRangedGoal(1.0F, 40, 10.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(450, 0.3, 70).add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, 10);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        arrow(target, 19.5, 1);
    }

    @Override
    public void tick() {
        super.tick();
        var motion = getDeltaMovement().multiply(1, 0.6, 1);
        LivingEntity target = getTarget();
        if (target != null) {
            if (getY() < target.getY() + 2) motion = new net.minecraft.world.phys.Vec3(
                    motion.x, Math.max(0, motion.y) * 0.4 + 0.3, motion.z);
            double dx = target.getX() - getX();
            double dz = target.getZ() - getZ();
            double distance = dx * dx + dz * dz;
            if (distance > 0 && (distance < 12 || distance > 40)) {
                double factor = 0.5 / Math.sqrt(distance);
                double adjust = distance < 12 ? -0.6 : 0.6;
                motion = motion.add((dx * factor - motion.x) * adjust, 0, (dz * factor - motion.z) * adjust);
            }
        }
        setDeltaMovement(motion);
        if (level() instanceof ServerLevel && tickCount % 11 == 1
                && level().getBlockState(blockPosition().below()).is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)) heal(1);
    }

    @Override
    protected boolean onWildyHurt(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL) || (source.is(DamageTypeTags.IS_PROJECTILE)
                && !(source.getDirectEntity() instanceof SpellBlastEntity))) return false;
        return super.onWildyHurt(level, source, amount);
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
            if (i > 70) {
                dropItem(level, Items.STONE, random.nextInt(24) + 4);
            } else if (i > 60) {
                dropItem(level, ModItems.MITHRIL_BAR.get(), 3);
            } else if (i > 50) {
                dropItem(level, Items.IRON_INGOT, 3);
            } else if (i > 40) {
                dropItem(level, Items.GOLD_INGOT, 1);
            } else if (i > 30) {
                dropItem(level, ModItems.FIRE_RUNE.get(), 15);
            } else if (i > 20) {
                dropItem(level, ModItems.ADAMANT_SHIELD.get(), 1);
            } else if (i > 8) {
                dropItem(level, Items.EXPERIENCE_BOTTLE, 5);
            } else {
                dropItem(level, ModItems.GRANITE_MAUL.get(), 1);
            }
        }
    }
}
