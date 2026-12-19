package io.github.ike2117.wildycraft.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.2 {
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
//?} elif >=1.20.5 {
/**///?} else {
/*import net.minecraft.world.level.Level;
*///?}

/**
 * A piece of jewelry or other gear worn in one of the four Runescape inventory slots (1.7.10 {@code ItemAmulet},
 * {@code ItemRing}, {@code ItemGloves} and {@code ItemShield}). The worn effects live in
 * {@link io.github.ike2117.wildycraft.combat.AccessoryCombatHandler}; the item only carries the 1.7.10 tooltip. Registration
 * gives each one a stack size of 1, and durability where 1.7.10 set a max damage.
 */
public abstract class WildyAccessoryItem extends Item {
    /** One tooltip line: a translation key with its arguments, in a 1.7.10 chat color. */
    public record Line(String key, ChatFormatting color, Object... args) {
        public Component component() {
            return Component.translatable(key, args).withStyle(color);
        }
    }

    private final List<Line> tooltip;

    protected WildyAccessoryItem(Item.Properties properties, List<Line> tooltip) {
        super(properties);
        this.tooltip = List.copyOf(tooltip);
    }

    public List<Line> tooltip() {
        return tooltip;
    }

    /** A translated tooltip line. */
    public static Line line(ChatFormatting color, String key, Object... args) {
        return new Line("tooltip.wildycraft." + key, color, args);
    }

    //? if >=1.21.2 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        tooltip.forEach(line -> lines.accept(line.component()));
    }
    //?} elif >=1.20.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip.forEach(line -> lines.add(line.component()));
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        tooltip.forEach(line -> lines.add(line.component()));
    }
    *///?}
}
