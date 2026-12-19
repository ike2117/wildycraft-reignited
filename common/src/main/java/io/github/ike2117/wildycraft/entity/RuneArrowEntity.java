package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 1.7.10 {@code EntityRuneArrow}: a heavy arrow (base damage 12) shot by the Magic Short Bow or a dispenser. It sticks
 * in blocks like a vanilla arrow and can be picked back up as a Rune Arrow.
 */
public class RuneArrowEntity extends WildyArrowEntity {
    public static final double BASE_DAMAGE = 12.0D;

    public RuneArrowEntity(EntityType<? extends RuneArrowEntity> type, Level level) {
        super(type, level, BASE_DAMAGE);
    }

    public RuneArrowEntity(Level level, LivingEntity shooter) {
        super(ModEntities.RUNE_ARROW.get(), shooter, level, new ItemStack(ModItems.RUNE_ARROW.get()), BASE_DAMAGE);
    }

    public RuneArrowEntity(Level level, double x, double y, double z) {
        super(ModEntities.RUNE_ARROW.get(), x, y, z, level, new ItemStack(ModItems.RUNE_ARROW.get()), BASE_DAMAGE);
    }

    //? if >=1.20.5 {
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.RUNE_ARROW.get());
    }
    //?} else {
    /*@Override
    protected ItemStack getPickupItem() {
        return new ItemStack(ModItems.RUNE_ARROW.get());
    }
    *///?}
}
