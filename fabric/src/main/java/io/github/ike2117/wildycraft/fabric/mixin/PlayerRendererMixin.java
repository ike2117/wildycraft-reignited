package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.client.WildyAccessoryLayer;
import io.github.ike2117.wildycraft.client.WildyArmorModelLayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.1 {
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
//?} else {
/*import net.minecraft.client.renderer.entity.player.PlayerRenderer;
*///?}

/** Adds the worn accessory and custom armor model layers to both player models. */
//? if >=26.1 {
@Mixin(AvatarRenderer.class)
//?} else {
/*@Mixin(PlayerRenderer.class)
*///?}
abstract class PlayerRendererMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void wildycraft$addAccessoryLayer(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        ((LivingEntityRendererInvoker) this).wildycraft$addLayer(new WildyAccessoryLayer((RenderLayerParent) (Object) this));
        ((LivingEntityRendererInvoker) this).wildycraft$addLayer(new WildyArmorModelLayer((RenderLayerParent) (Object) this));
    }
}
