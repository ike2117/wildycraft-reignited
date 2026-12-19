package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.client.WildyKeyMappings;
import java.util.Arrays;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the Runescape inventory key binding to the game options before they are first read, so it is listed in the
 * controls screen and its binding is saved, as Fabric API's key binding module would.
 */
@Mixin(Options.class)
abstract class OptionsMixin {
    @Unique
    private static boolean wildycraft$categoryAdded;

    @Shadow
    @Final
    @Mutable
    public KeyMapping[] keyMappings;

    @Inject(method = "load", at = @At("HEAD"))
    private void wildycraft$addKeyMappings(CallbackInfo ci) {
        if (Arrays.asList(keyMappings).contains(WildyKeyMappings.RS_INVENTORY)) {
            return;
        }
        if (!wildycraft$categoryAdded) {
            wildycraft$categoryAdded = true;
            //? if >=26.1 {
            KeyMapping.Category.register(WildyKeyMappings.CATEGORY.id());
            //?} else {
            /*KeyMappingAccessor.wildycraft$categorySortOrder().computeIfAbsent(WildyKeyMappings.CATEGORY,
                    category -> KeyMappingAccessor.wildycraft$categorySortOrder().size() + 1);
            *///?}
        }
        KeyMapping[] extended = Arrays.copyOf(keyMappings, keyMappings.length + 1);
        extended[keyMappings.length] = WildyKeyMappings.RS_INVENTORY;
        keyMappings = extended;
    }
}
