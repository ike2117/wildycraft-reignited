package io.github.ike2117.wildycraft.fabric.mixin;

// Before 1.20.5 vanilla builds the worn armor texture from the material name as a path in the minecraft namespace,
// which fails for namespaced names such as wildycraft:rune. Forge and Fabric API resolve the namespace; without Fabric
// API this client-only mixin does. Listed in the mixin config only for those versions.
//? if <1.20.5 {
/*import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin {
    @Unique
    private static final Map<String, ResourceLocation> WILDYCRAFT$ARMOR_LOCATIONS = new ConcurrentHashMap<>();

    @Inject(method = "getArmorLocation", at = @At("HEAD"), cancellable = true)
    private void wildycraft$namespacedArmorLocation(ArmorItem item, boolean innerModel, @Nullable String overlay,
                                                    CallbackInfoReturnable<ResourceLocation> cir) {
        String name = item.getMaterial().getName();
        int separator = name.indexOf(':');
        if (separator < 0) {
            return;
        }
        String key = name + (innerModel ? "#2" : "#1") + (overlay == null ? "" : "_" + overlay);
        cir.setReturnValue(WILDYCRAFT$ARMOR_LOCATIONS.computeIfAbsent(key, ignored -> new ResourceLocation(
                name.substring(0, separator),
                "textures/models/armor/" + name.substring(separator + 1) + "_layer_" + (innerModel ? 2 : 1)
                        + (overlay == null ? "" : "_" + overlay) + ".png")));
    }
}
*///?}
