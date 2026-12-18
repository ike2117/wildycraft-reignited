package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.client.color.block.BlockColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.1 {
import java.util.List;
import net.minecraft.client.color.block.BlockTintSources;
//?}

/**
 * Tints Magic Leaves their fixed purple in the world, which 1.7.10 returned regardless of biome. Forge and NeoForge use
 * their color handler events.
 */
@Mixin(BlockColors.class)
abstract class BlockColorsMixin {
    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void wildycraft$magicLeaves(CallbackInfoReturnable<BlockColors> cir) {
        //? if >=26.1 {
        cir.getReturnValue().register(List.of(BlockTintSources.constant(MagicLeavesBlock.COLOR)), ModBlocks.MAGIC_LEAVES.get());
        //?} else {
        /*cir.getReturnValue().register((state, level, pos, tintIndex) -> MagicLeavesBlock.COLOR, ModBlocks.MAGIC_LEAVES.get());
        *///?}
    }
}
