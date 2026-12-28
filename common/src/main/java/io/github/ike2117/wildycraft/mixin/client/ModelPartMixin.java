package io.github.ike2117.wildycraft.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.ike2117.wildycraft.client.teleport.BendingConsumer;
import io.github.ike2117.wildycraft.client.teleport.BentPart;
import io.github.ike2117.wildycraft.client.teleport.LimbBend;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets the limbs of a player bend at the elbow, knee and waist during the home teleport, with everything worn on them.
 * No loader has a hook between a part and its corners. Parts that do not bend are drawn by the game as always.
 *
 * <p>Invariant (all versions): {@code render} moves the stack to the part, gives {@code compile} its own cubes, and then
 * renders its children with the same stack, light, overlay and colour. Every pose starts from {@code loadPose} or, before
 * 26.1, may be taken from another part with {@code copyFrom}. The priority puts this ahead of mods such as Sodium, which
 * draw whole parts themselves from the same place.
 */
@Mixin(value = ModelPart.class, priority = 900)
abstract class ModelPartMixin implements BentPart {
    @Shadow public boolean visible;
    @Shadow public boolean skipDraw;
    @Shadow @Final private Map<String, ModelPart> children;
    @Unique
    @Nullable
    private LimbBend wildycraft$bend;

    @Shadow
    public abstract void translateAndRotate(PoseStack stack);

    @Override
    @Nullable
    public LimbBend wildycraft$bend() {
        return wildycraft$bend;
    }

    @Override
    public void wildycraft$setBend(@Nullable LimbBend bend) {
        wildycraft$bend = bend;
    }

    @Inject(method = "loadPose", at = @At("TAIL"))
    private void wildycraft$straighten(CallbackInfo ci) {
        wildycraft$bend = null;
    }

    //? if <26.1 {
    /*@Inject(method = "copyFrom", at = @At("TAIL"))
    private void wildycraft$copyBend(ModelPart other, CallbackInfo ci) {
        wildycraft$bend = BentPart.of(other).wildycraft$bend();
    }
    *///?}

    //? if >=1.21 {
    @Shadow
    private void compile(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color) {
        throw new AssertionError();
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("HEAD"),
            cancellable = true)
    private void wildycraft$renderBent(PoseStack stack, VertexConsumer out, int light, int overlay, int color, CallbackInfo ci) {
    //?} else {
    /*@Shadow
    private void compile(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, float red, float green, float blue, float alpha) {
        throw new AssertionError();
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V", at = @At("HEAD"),
            cancellable = true)
    private void wildycraft$renderBent(PoseStack stack, VertexConsumer out, int light, int overlay, float red, float green, float blue,
            float alpha, CallbackInfo ci) {
    *///?}
        LimbBend bend = wildycraft$bend;
        BendingConsumer bent = BendingConsumer.INSTANCE;
        if (bend == null || !visible || bent.isBusy()) {
            // Within a part that bends, such as in another mod's model, the game draws it straight and the outer joint bends it.
            return;
        }
        ci.cancel();
        int lit = bend.light(light);
        int over = bend.overlay(overlay);
        stack.pushPose();
        try {
            translateAndRotate(stack);
            PoseStack flat = bent.begin(stack.last(), out, bend);
            if (!skipDraw) {
                //? if >=1.21 {
                compile(flat.last(), bent, lit, over, color);
                //?} else {
                /*compile(flat.last(), bent, lit, over, red, green, blue, alpha);
                *///?}
            }
            for (ModelPart child : children.values()) {
                //? if >=1.21 {
                child.render(flat, bent, lit, over, color);
                //?} else {
                /*child.render(flat, bent, lit, over, red, green, blue, alpha);
                *///?}
            }
        } finally {
            bent.end();
            stack.popPose();
        }
    }
}
