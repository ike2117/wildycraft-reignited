package io.github.ike2117.wildycraft.fabric.mixin;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.fabric.CropGrowth;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Counts Gielinor Farmland like vanilla farmland in crop and stem growth speed (see CropGrowth).
@Mixin(CropBlock.class)
abstract class CropBlockMixin {
    @Inject(method = "getGrowthSpeed", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$gielinorFarmland(Block block, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (CropGrowth.onGielinorFarmland(level, pos)) {
            cir.setReturnValue(CropGrowth.growthSpeed(block, level, pos));
        }
    }
}
*///?}
