package io.github.ike2117.wildycraft.fabric.mixin;

// Before 26.1: renders the Magic Sapling and Single Mob Spawner with cutout transparency, which vanilla assigns per block in
// ItemBlockRenderTypes. From 26.1 the chunk layer follows the texture's transparency. Forge and NeoForge set the layer
// in their client setup.
//? if <26.1 {
/*import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemBlockRenderTypes.class)
abstract class ItemBlockRenderTypesMixin {
    @Inject(method = "getChunkRenderType", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$cutoutSapling(BlockState state, CallbackInfoReturnable<RenderType> cir) {
        if (state.is(ModBlocks.RS_PORTAL.get())) {
            cir.setReturnValue(RenderType.translucent());
        } else if (state.is(ModBlocks.MAGIC_SAPLING.get()) || state.is(ModBlocks.SINGLE_MOB_SPAWNER.get())) {
            cir.setReturnValue(RenderType.cutout());
        }
    }
}
*///?}
