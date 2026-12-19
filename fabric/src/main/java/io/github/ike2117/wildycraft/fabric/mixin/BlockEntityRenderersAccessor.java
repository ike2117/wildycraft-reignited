package io.github.ike2117.wildycraft.fabric.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
//? if >=26.1 {
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
//?}

/** Exposes {@code BlockEntityRenderers.register}, private from 1.21.9, so Fabric needs no Fabric API rendering module. */
@Mixin(BlockEntityRenderers.class)
public interface BlockEntityRenderersAccessor {
    @Invoker("register")
    //? if >=26.1 {
    static <T extends BlockEntity, S extends BlockEntityRenderState> void wildycraft$register(
            BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
    //?} else {
    /*static <T extends BlockEntity> void wildycraft$register(BlockEntityType<? extends T> type,
                                                            BlockEntityRendererProvider<T> provider) {
    *///?}
        throw new AssertionError();
    }
}
