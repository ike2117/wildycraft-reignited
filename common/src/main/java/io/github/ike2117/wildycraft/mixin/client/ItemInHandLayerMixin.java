package io.github.ike2117.wildycraft.mixin.client;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.equipment.TwoHanded;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/^*
 * Hides the off-hand item of a player who holds a scythe in third person, and both items during a home teleport. No loader has an event for one hand's item;
 * from 26.1 the render state holds it, see {@code AvatarRendererMixin}.
 *
 * <p>Invariant (1.20.1, 1.21.1): {@code render} stores the left arm's stack in its first {@code ItemStack} local and the
 * right arm's in its second, once each, and reads nothing else to choose what either arm holds. Which of them is the off
 * hand depends on the main arm, so both are checked against the very stack in the off hand. Replacing the locals instead
 * of the calls leaves the calls to other mods, and comes before the player's own layer picks out spyglasses.
 ^/
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
    @Unique
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

    @ModifyVariable(method = RENDER, at = @At("STORE"), ordinal = 0)
    private ItemStack wildycraft$leftItem(ItemStack left, PoseStack stack, MultiBufferSource buffers, int light,
            LivingEntity entity) {
        return HomeTeleportClient.INSTANCE.isBusy(entity) ? ItemStack.EMPTY : TwoHanded.visible(entity, left);
    }

    @ModifyVariable(method = RENDER, at = @At("STORE"), ordinal = 1)
    private ItemStack wildycraft$rightItem(ItemStack right, PoseStack stack, MultiBufferSource buffers, int light,
            LivingEntity entity) {
        return HomeTeleportClient.INSTANCE.isBusy(entity) ? ItemStack.EMPTY : TwoHanded.visible(entity, right);
    }
}
*///?}
