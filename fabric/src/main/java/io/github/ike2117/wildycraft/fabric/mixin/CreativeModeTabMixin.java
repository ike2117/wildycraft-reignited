package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.fabric.FabricPlatformServices;
import java.util.Collection;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Appends Wildycraft items to vanilla creative tabs, the job Fabric API's item group module would otherwise do.
 */
@Mixin(CreativeModeTab.class)
abstract class CreativeModeTabMixin {
    @Shadow
    private Collection<ItemStack> displayItems;

    @Shadow
    private Set<ItemStack> displayItemsSearchTab;

    @Inject(method = "buildContents", at = @At("TAIL"))
    private void wildycraft$appendEntries(CreativeModeTab.ItemDisplayParameters parameters, CallbackInfo ci) {
        BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey((CreativeModeTab) (Object) this).ifPresent(key -> {
            for (Supplier<? extends ItemLike> entry : FabricPlatformServices.CREATIVE_TAB_CONTENTS.get(key)) {
                ItemStack stack = new ItemStack(entry.get());
                if (stack.isItemEnabled(parameters.enabledFeatures())) {
                    displayItems.add(stack);
                    displayItemsSearchTab.add(stack.copy());
                }
            }
        });
    }
}
