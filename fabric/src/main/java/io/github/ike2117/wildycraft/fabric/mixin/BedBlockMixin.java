package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.world.GielinorSleepHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BedBlock.class)
abstract class BedBlockMixin {
    //? if >=1.21 {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    //?} else {
    /*@Inject(method = "use", at = @At("HEAD"), cancellable = true)
    *///?}
    private void wildycraft$use(BlockState state, Level level, BlockPos pos, Player player,
            //? if <1.21 {
            /*net.minecraft.world.InteractionHand hand,
            *///?}
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (GielinorSleepHandler.explodeBed(level, pos)) cir.setReturnValue(InteractionResult.SUCCESS);
    }
}
