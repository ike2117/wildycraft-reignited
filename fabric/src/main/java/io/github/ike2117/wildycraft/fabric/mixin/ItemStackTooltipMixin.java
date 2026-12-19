package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.client.BaneTuneTooltip;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ItemStackTooltipMixin {
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void wildycraft$tuned(
            //? if >=1.21 {
            net.minecraft.world.item.Item.TooltipContext context,
            //?}
            net.minecraft.world.entity.player.Player player, net.minecraft.world.item.TooltipFlag flag,
            CallbackInfoReturnable<List<Component>> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (cir.getReturnValue().isEmpty()) return;
        Component line = BaneTuneTooltip.line(stack);
        if (line == null) return;
        List<Component> lines = new java.util.ArrayList<>(cir.getReturnValue());
        lines.add(line);
        cir.setReturnValue(lines);
    }
}
