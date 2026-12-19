package io.github.ike2117.wildycraft.neoforge.mixin;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A grown stem's random tick, as NeoForge's, with Gielinor Farmland accepted under the fruit like 1.7.10's
// canSustainPlant check in BlockStem.updateTick. Before 26.1 NeoForge only accepts farmland and dirt there; from 26.1 the
// supports_*_stem_fruit tags accept it through the farmland tags. Stems that are still growing keep NeoForge's tick.
@Mixin(StemBlock.class)
abstract class StemBlockMixin {
    @Shadow
    @Final
    private ResourceKey<Block> fruit;
    @Shadow
    @Final
    private ResourceKey<Block> attachedStem;

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void wildycraft$fruit(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (state.getValue(StemBlock.AGE) < StemBlock.MAX_AGE) {
            return;
        }
        ci.cancel();
        if (!level.isAreaLoaded(pos, 1) || level.getRawBrightness(pos, 0) < 9) {
            return;
        }
        float speed = CropBlockInvoker.wildycraft$growthSpeed(state, level, pos);
        if (!CommonHooks.canCropGrow(level, pos, state, random.nextInt((int) (25.0F / speed) + 1) == 0)) {
            return;
        }
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos target = pos.relative(direction);
        BlockState soil = level.getBlockState(target.below());
        if (level.isEmptyBlock(target) && (soil.getBlock() instanceof FarmBlock || soil.is(BlockTags.DIRT)
                || soil.is(ModBlocks.GIELINOR_FARMLAND.get()))) {
            var blocks = level.registryAccess().registryOrThrow(Registries.BLOCK);
            var fruitBlock = blocks.getOptional(fruit);
            var stemBlock = blocks.getOptional(attachedStem);
            if (fruitBlock.isPresent() && stemBlock.isPresent()) {
                level.setBlockAndUpdate(target, fruitBlock.get().defaultBlockState());
                level.setBlockAndUpdate(pos, stemBlock.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, direction));
            }
        }
        CommonHooks.fireCropGrowPost(level, pos, state);
    }
}
*///?}
