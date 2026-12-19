package io.github.ike2117.wildycraft.fabric.mixin;

// Before 1.21.4, bow pulling models read ItemProperties registered via ItemProperties.register.
//? if <1.21.4 {
/*import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemProperties.class)
public interface ItemPropertiesAccessor {
    @Invoker("register")
    static void wildycraft$register(Item item, ResourceLocation id, ClampedItemPropertyFunction function) {
        throw new AssertionError();
    }
}
*///?}
