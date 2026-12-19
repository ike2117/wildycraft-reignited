package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.entity.MagicArrowEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 1.7.10 {@code ZaryteBow}: conjures its own Magic Arrows, so it needs no ammunition. Every shot past the minimum draw
 * flies at full power, is critical, and deals base damage 32.
 */
public class ZaryteBowItem extends WildyBowItem {
    public static final int DURABILITY = 7000;
    public static final double BONUS_DAMAGE = 30.0D;

    public ZaryteBowItem(Properties properties) {
        super(properties, DURABILITY);
    }

    @Override
    protected boolean canDraw(Player player) {
        return true;
    }

    @Override
    protected boolean shoot(ItemStack stack, Level level, Player player, float charge) {
        charge = 1.0F;
        MagicArrowEntity arrow = new MagicArrowEntity(level, player);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, charge * 1.5F, 1.0F);
        arrow.setCritArrow(true);
        arrow.setBaseDamage(arrow.getWildyBaseDamage() + BONUS_DAMAGE);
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
        level.addFreshEntity(arrow);
        return true;
    }
}
