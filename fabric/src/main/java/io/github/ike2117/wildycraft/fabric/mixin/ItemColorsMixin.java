package io.github.ike2117.wildycraft.fabric.mixin;

// Before 1.21.4: tints the Magic Leaves item like the block. From 1.21.4 the item definition carries the tint.
//? if <1.21.4 {
/*import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemColors.class)
abstract class ItemColorsMixin {
    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void wildycraft$magicLeaves(BlockColors blockColors, CallbackInfoReturnable<ItemColors> cir) {
        cir.getReturnValue().register((stack, tintIndex) -> MagicLeavesBlock.COLOR, ModItems.MAGIC_LEAVES.get());
    }
}
*///?}
