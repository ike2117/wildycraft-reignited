package io.github.ike2117.wildycraft.mixin.client;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.equipment.ScytheClientPlatform;
import io.github.ike2117.wildycraft.equipment.EquipmentContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/^*
 * While the 3D scythe resource pack is on, shows its hand model instead of its inventory icon wherever the scythe is
 * held or worn. Item models can choose by display context themselves from 26.1; before that only NeoForge and Forge have
 * a model loader for it, not Fabric.
 *
 * <p>Invariant (1.20.1, 1.21.1): every item model on screen goes through {@code ItemRenderer#render(ItemStack,
 * ItemDisplayContext, boolean, PoseStack, MultiBufferSource, int, int, BakedModel)}, whose only {@code BakedModel}
 * argument is read after HEAD for both the display transform and the quads. A model that is not loaded, as when
 * the pack is off, keeps the original.
 ^/
@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private BakedModel wildycraft$handModel(BakedModel original, ItemStack stack, ItemDisplayContext context) {
        if (!stack.is(EquipmentContent.SCYTHE_OF_VITUR.get()) || context == ItemDisplayContext.GUI
                || context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED) {
            return original;
        }
        BakedModel hand = ScytheClientPlatform.getHandModel(Minecraft.getInstance().getModelManager());
        return hand == null ? original : hand;
    }
}
*///?}
