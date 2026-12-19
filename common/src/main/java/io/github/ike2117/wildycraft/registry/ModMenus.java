package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.menu.RsInventoryMenu;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;

/** Menu types: the Runescape inventory, opened with its key binding. */
public final class ModMenus {
    public static final Supplier<MenuType<RsInventoryMenu>> RS_INVENTORY =
            PlatformServices.INSTANCE.registerMenuType("rs_inventory", RsInventoryMenu::new);

    private ModMenus() {
    }

    /** Loads this class, which registers its menu types. */
    public static void register() {
    }
}
