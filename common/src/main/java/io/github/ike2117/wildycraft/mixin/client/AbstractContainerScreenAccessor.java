package io.github.ike2117.wildycraft.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to the container screen's position, to anchor the inventory prayer orb beside it. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int wildycraft$leftPos();

    @Accessor("topPos")
    int wildycraft$topPos();

    @Accessor("imageWidth")
    int wildycraft$imageWidth();
}
