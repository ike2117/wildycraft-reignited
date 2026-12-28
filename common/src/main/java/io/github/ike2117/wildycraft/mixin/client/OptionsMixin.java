package io.github.ike2117.wildycraft.mixin.client;

import io.github.ike2117.wildycraft.client.equipment.WeaponModelPack;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
abstract class OptionsMixin {
    @Shadow public List<String> resourcePacks;

    /** Vanilla discards unavailable ids here, before client setup. Both loaders derive the id from the jar folder. */
    @Inject(method = "loadSelectedResourcePacks", at = @At("HEAD"))
    private void wildycraft$migrateWeaponPack(PackRepository packs, CallbackInfo callback) {
        int old = resourcePacks.indexOf("mod/wildycraft:resourcepacks/scythe_3d");
        String id = "mod/wildycraft:" + WeaponModelPack.FOLDER;
        if (old >= 0 && packs.getPack(id) != null && !resourcePacks.contains(id)) {
            resourcePacks.set(old, id);
        }
    }

    /**
     * Skips first person during a home teleport, so that the key for the view goes from the back to the front and back. All
     * changes of the view, whoever makes them, go through this one setter; no loader has an event for them.
     */
    @ModifyVariable(method = "setCameraType", at = @At("HEAD"), argsOnly = true)
    private CameraType wildycraft$stayBehind(CameraType type) {
        return type == CameraType.FIRST_PERSON && HomeTeleportClient.INSTANCE.holdsCamera() ? CameraType.THIRD_PERSON_BACK : type;
    }
}
