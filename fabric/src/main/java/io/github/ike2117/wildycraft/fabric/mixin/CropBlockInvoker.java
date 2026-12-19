package io.github.ike2117.wildycraft.fabric.mixin;

//? if <26.1 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// Vanilla's protected crop and stem growth speed, for StemBlockMixin.
@Mixin(CropBlock.class)
public interface CropBlockInvoker {
    @Invoker("getGrowthSpeed")
    static float wildycraft$growthSpeed(Block block, BlockGetter level, BlockPos pos) {
        throw new AssertionError();
    }
}
*///?}
