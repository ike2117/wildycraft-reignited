package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.7.10's ItemSmeltedEvent (Forge and NeoForge fire theirs from the same method): the smelting advancement.
@Mixin(FurnaceResultSlot.class)
abstract class FurnaceResultSlotMixin {
    @Shadow
    @Final
    private Player player;

    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void wildycraft$smelted(ItemStack stack, CallbackInfo ci) {
        WildyAdvancements.onSmelted(player, stack);
    }
}
