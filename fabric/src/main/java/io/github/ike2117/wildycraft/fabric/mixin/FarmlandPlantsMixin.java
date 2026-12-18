package io.github.ike2117.wildycraft.fabric.mixin;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Lets crops, stems, the pitcher crop and the plants that use BushBlock's own check (flowers, saplings, grass and the
// like) stand on Gielinor Farmland, as on vanilla farmland. Bushes that override the check with other soils keep it.
// Before 26.1 these blocks only accept vanilla farmland; from 26.1 they read the supports_crops, supports_stem_crops
// and supports_vegetation tags, which the farmland joins.
@Mixin({BushBlock.class, CropBlock.class, StemBlock.class, AttachedStemBlock.class, PitcherCropBlock.class})
abstract class FarmlandPlantsMixin {
    @Inject(method = "mayPlaceOn", at = @At("HEAD"), cancellable = true)
    private void wildycraft$gielinorFarmland(BlockState state, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (state.is(ModBlocks.GIELINOR_FARMLAND.get())) {
            cir.setReturnValue(true);
        }
    }
}
*///?}
