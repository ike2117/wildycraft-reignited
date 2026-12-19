package io.github.ike2117.wildycraft.item;

import java.util.List;
import net.minecraft.world.item.Item;

/**
 * 1.7.10 {@code ItemGloves}: gloves, vambraces and bracelets, worn in the gloves slot. Gloves are drawn on both hands
 * and bracelets on the right wrist, as {@code getType} chose in 1.7.10.
 */
public class WildyGlovesItem extends WildyAccessoryItem {
    private final boolean bracelet;

    public WildyGlovesItem(Item.Properties properties, boolean bracelet, List<Line> tooltip) {
        super(properties, tooltip);
        this.bracelet = bracelet;
    }

    /** Whether it is drawn with the bracelet model instead of the glove model. */
    public boolean isBracelet() {
        return bracelet;
    }
}
