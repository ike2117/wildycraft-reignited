package io.github.ike2117.wildycraft.client.equipment.fabric;

//? if <26.1 {
/*import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import io.github.ike2117.wildycraft.client.equipment.ScytheClientPlatform;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import org.jetbrains.annotations.Nullable;

public final class ScytheClientPlatformImpl {
    private ScytheClientPlatformImpl() {
    }

    @Nullable
    public static BakedModel getHandModel(ModelManager manager) {
        return ((FabricBakedModelManager) manager).getModel(ScytheClientPlatform.HAND);
    }
}
*///?}
