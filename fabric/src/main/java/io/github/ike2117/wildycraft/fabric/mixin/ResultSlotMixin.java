package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.7.10's ItemCraftedEvent (Forge and NeoForge fire theirs from the same method): the crafting advancements.
@Mixin(ResultSlot.class)
abstract class ResultSlotMixin {
    @Shadow
    @Final
    private Player player;

    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void wildycraft$crafted(ItemStack stack, CallbackInfo ci) {
        WildyAdvancements.onCrafted(player, stack);
    }
}
