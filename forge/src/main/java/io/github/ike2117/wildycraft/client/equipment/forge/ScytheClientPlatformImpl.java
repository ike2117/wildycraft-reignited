package io.github.ike2117.wildycraft.client.equipment.forge;

import io.github.ike2117.wildycraft.client.equipment.ScytheClientPlatform;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import org.jetbrains.annotations.Nullable;

public final class ScytheClientPlatformImpl {
    private ScytheClientPlatformImpl() {
    }

    @Nullable
    public static BakedModel getHandModel(ModelManager manager) {
        // Both loaders answer with the missing model instead of null.
        BakedModel model = manager.getModel(ScytheClientPlatform.HAND);
        return model == manager.getMissingModel() ? null : model;
    }
}
