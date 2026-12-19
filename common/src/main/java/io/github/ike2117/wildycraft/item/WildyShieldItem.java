package io.github.ike2117.wildycraft.item;

import java.util.List;
import net.minecraft.world.item.Item;

/** 1.7.10 {@code ItemShield}: square shields, worn in the off-hand slot and drawn on the left arm. Damageable ones
 * wear down as they absorb damage. */
public class WildyShieldItem extends WildyAccessoryItem {
    public WildyShieldItem(Item.Properties properties, List<Line> tooltip) {
        super(properties, tooltip);
    }
}
