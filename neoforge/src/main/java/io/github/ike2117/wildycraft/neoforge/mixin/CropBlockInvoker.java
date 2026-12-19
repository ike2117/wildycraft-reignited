package io.github.ike2117.wildycraft.neoforge.mixin;

//? if <26.1 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// NeoForge's protected crop and stem growth speed, for StemBlockMixin.
@Mixin(CropBlock.class)
public interface CropBlockInvoker {
    @Invoker("getGrowthSpeed")
    static float wildycraft$growthSpeed(BlockState state, BlockGetter level, BlockPos pos) {
        throw new AssertionError();
    }
}
*///?}
