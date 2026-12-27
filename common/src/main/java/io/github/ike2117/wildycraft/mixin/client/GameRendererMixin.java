package io.github.ike2117.wildycraft.mixin.client;

//? if >=26.1 {
import io.github.ike2117.wildycraft.client.world.DistantFog;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The distant fog has to know where on the screen the world was drawn. No event has the matrix for that, and the camera's own one lacks
 * the movement of steps and hits and the twist of nausea. Invariant (26.1.2): {@code renderLevel} works that matrix out in a local
 * variable and hands it to {@code ProjectionMatrixBuffer.getBuffer(Matrix4f)}, which it calls once, before it draws anything.
 */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;"
            + "getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    private Matrix4f wildycraft$showProjection(Matrix4f projection) {
        DistantFog.INSTANCE.projection(projection);
        return projection;
    }
}
//?}
