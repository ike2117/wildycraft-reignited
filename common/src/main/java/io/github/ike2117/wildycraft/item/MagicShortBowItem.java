package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.entity.RuneArrowEntity;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.world.entity.player.Player;
//? if >=26.1 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
//?} else {
/*import net.minecraft.world.entity.projectile.AbstractArrow;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 1.7.10 {@code MagicShortBow}: shoots Rune Arrows (base damage 12). Charge keeps building past a full draw up to twice
 * the normal value, and shots above a full draw are critical. Infinity spares the arrows, as with a vanilla bow.
 */
public class MagicShortBowItem extends WildyBowItem {
    public static final int DURABILITY = 384;
    public static final float MAX_CHARGE = 2.0F;

    public MagicShortBowItem(Properties properties) {
        super(properties, DURABILITY);
    }

    @Override
    protected boolean canDraw(Player player) {
        return player.getAbilities().instabuild || MagicStaffItem.hasItem(player, ModItems.RUNE_ARROW.get());
    }

    @Override
    protected boolean shoot(ItemStack stack, Level level, Player player, float charge) {
        boolean free = player.getAbilities().instabuild || infinity(level, stack) > 0;
        if (!free && !MagicStaffItem.hasItem(player, ModItems.RUNE_ARROW.get())) {
            return false;
        }
        if (charge > MAX_CHARGE) {
            charge = MAX_CHARGE;
        }
        RuneArrowEntity arrow = new RuneArrowEntity(level, player);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, charge * 1.5F, 1.0F);
        if (charge > 1.0F) {
            arrow.setCritArrow(true);
        }
        int power = power(level, stack);
        if (power > 0) {
            arrow.setBaseDamage(arrow.getWildyBaseDamage() + (double) power * 0.5D + 0.5D);
        }
        int punch = punch(level, stack);
        if (punch > 0) {
            arrow.setWildyKnockback(punch);
        }
        if (flame(level, stack) > 0) {
            arrow.ignite(100);
        }
        MagicStaffItem.damageItem(stack, 1, player, MagicStaffItem.handHolding(player, stack));
        playShootSound(level, player, charge);
        if (free) {
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        } else {
            arrow.pickup = AbstractArrow.Pickup.ALLOWED;
            MagicStaffItem.consumeItem(player, ModItems.RUNE_ARROW.get());
            MagicStaffItem.syncInventory(player);
        }
        level.addFreshEntity(arrow);
        return true;
    }
}
