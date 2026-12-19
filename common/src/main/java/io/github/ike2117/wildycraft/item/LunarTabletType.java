package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;

public enum LunarTabletType {
    CURE_OTHER(() -> ModItems.CURE_OTHER_TABLET.get()),
    CURE_ME(() -> ModItems.CURE_ME_TABLET.get()),
    CURE_GROUP(() -> ModItems.CURE_GROUP_TABLET.get()),
    FERTILE_SOIL(() -> ModItems.FERTILE_SOIL_TABLET.get()),
    INSTANT_FARM(() -> ModItems.INSTANT_FARM_TABLET.get()),
    DISRUPTION_SHIELD(() -> ModItems.DISRUPTION_SHIELD_TABLET.get()),
    HEAL_OTHER(() -> ModItems.HEAL_OTHER_TABLET.get()),
    VENGEANCE_OTHER(() -> ModItems.VENGEANCE_OTHER_TABLET.get()),
    VENGEANCE(() -> ModItems.VENGEANCE_TABLET.get()),
    VENGEANCE_GROUP(() -> ModItems.VENGEANCE_GROUP_TABLET.get()),
    HEAL_GROUP(() -> ModItems.HEAL_GROUP_TABLET.get());

    private final Supplier<Item> item;

    LunarTabletType(Supplier<Item> item) {
        this.item = item;
    }

    public Item item() {
        return item.get();
    }
}
