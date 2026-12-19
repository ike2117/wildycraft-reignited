package io.github.ike2117.wildycraft.item;

import java.util.List;
import net.minecraft.world.item.Item;

/** 1.7.10 {@code ItemRing}: rings, worn in the ring slot. Rings are not drawn on the player. */
public class WildyRingItem extends WildyAccessoryItem {
    public WildyRingItem(Item.Properties properties, List<Line> tooltip) {
        super(properties, tooltip);
    }
}
