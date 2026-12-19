package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.client.TreasureTrailScreen;
import io.github.ike2117.wildycraft.client.RsInventoryScreen;
import io.github.ike2117.wildycraft.menu.TreasureTrailMenu;
import io.github.ike2117.wildycraft.menu.RsInventoryMenu;
import io.github.ike2117.wildycraft.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Opens the Runescape inventory screen for its menu. Vanilla's screen registry takes a constructor type that is not
 * public, so the screen is created here the way vanilla creates registered ones.
 */
@Mixin(MenuScreens.class)
abstract class MenuScreensMixin {
    @Inject(method = "create", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$createScreen(MenuType<?> type, Minecraft minecraft, int containerId, Component title,
                                                CallbackInfo ci) {
        if (type != null && type == ModMenus.TREASURE_TRAIL.get() && minecraft.player != null) {
            TreasureTrailScreen screen = new TreasureTrailScreen(new TreasureTrailMenu(containerId, minecraft.player.getInventory()),
                    minecraft.player.getInventory(), title);
            minecraft.player.containerMenu = screen.getMenu();
            minecraft.setScreen(screen);
            ci.cancel();
        }
        if (type != null && type == ModMenus.RS_INVENTORY.get() && minecraft.player != null) {
            RsInventoryScreen screen = new RsInventoryScreen(new RsInventoryMenu(containerId, minecraft.player.getInventory()),
                    minecraft.player.getInventory(), title);
            minecraft.player.containerMenu = screen.getMenu();
            minecraft.setScreen(screen);
            ci.cancel();
        }
    }
}
