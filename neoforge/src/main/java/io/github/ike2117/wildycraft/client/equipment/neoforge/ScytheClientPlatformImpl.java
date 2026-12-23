package io.github.ike2117.wildycraft.client.equipment.neoforge;

//? if <26.1 {
/*import net.minecraft.client.resources.model.ModelResourceLocation;
import io.github.ike2117.wildycraft.client.equipment.ScytheClientPlatform;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import org.jetbrains.annotations.Nullable;

public final class ScytheClientPlatformImpl {
    private static final ModelResourceLocation HAND = ModelResourceLocation.standalone(ScytheClientPlatform.HAND);

    private ScytheClientPlatformImpl() {
    }

    @Nullable
    public static BakedModel getHandModel(ModelManager manager) {
        // Both loaders answer with the missing model instead of null.
        BakedModel model = manager.getModel(HAND);
        return model == manager.getMissingModel() ? null : model;
    }
}
*///?}
