package io.github.ike2117.wildycraft.mixin.client;

//? if >=26.1 {
import io.github.ike2117.wildycraft.client.world.GielinorAirBlend;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rivers, beaches and the sea take the fog, the sky and the light of the lands around them. NeoForge has events for the fog, but none for
 * the colour of the sky's light and the clouds, or for what biomes are blended. Invariant (26.1.2): the camera's probe is the only one,
 * {@code tick} fills {@code biomeInterpolator} anew with the weight of each biome, 4096 in all, as the last thing it does, and nothing
 * reads an attribute before that is done.
 */
@Mixin(EnvironmentAttributeProbe.class)
abstract class EnvironmentAttributeProbeMixin {
    @Shadow
    @Final
    private SpatialAttributeInterpolator biomeInterpolator;
    @Unique
    private final GielinorAirBlend wildycraft$air = new GielinorAirBlend();

    @Inject(method = "tick", at = @At("TAIL"))
    private void wildycraft$airOfTheLands(Level level, Vec3 position, CallbackInfo ci) {
        wildycraft$air.blend(level, position, biomeInterpolator);
    }
}
//?}
