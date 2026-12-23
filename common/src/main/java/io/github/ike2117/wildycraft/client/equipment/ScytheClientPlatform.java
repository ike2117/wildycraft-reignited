package io.github.ike2117.wildycraft.client.equipment;

//? if <26.1 {
/*import dev.architectury.injectables.annotations.ExpectPlatform;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

public final class ScytheClientPlatform {
    /^* The model that only {@link ScythePack} (or another resource pack) supplies. ^/
    public static final ResourceLocation HAND = WildycraftMod.id("item/scythe_of_vitur_in_hand");
    private static final ResourceLocation HAND_FILE = WildycraftMod.id("models/" + HAND.getPath() + ".json");

    private ScytheClientPlatform() {
    }

    /^* Whether the {@link #HAND} model should be loaded: asking for one that no pack has would load a broken model. ^/
    public static boolean hasHandModel(ResourceManager resources) {
        return resources.getResource(HAND_FILE).isPresent();
    }

    /^* The baked {@link #HAND} model, asked for every frame. Null if it is not loaded. ^/
    @Nullable
    @ExpectPlatform
    public static BakedModel getHandModel(ModelManager manager) {
        throw new AssertionError();
    }
}
*///?}
