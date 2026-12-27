package io.github.ike2117.wildycraft.neoforge.client;

//? if <26.1 {
/*import com.mojang.datafixers.util.Pair;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

/^* Draws a boat of one of Gielinor's woods: vanilla's oak boat with another picture. ^/
final class GielinorBoatRenderer extends BoatRenderer {
    private final ResourceLocation picture;
    @Nullable
    private Pair<ResourceLocation, ListModel<Boat>> look;

    private GielinorBoatRenderer(EntityRendererProvider.Context context, String wood, boolean chest) {
        super(context, chest);
        this.picture = WildycraftMod.id("textures/entity/" + (chest ? "chest_boat/" : "boat/") + wood + ".png");
    }

    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (GielinorWood wood : GielinorWood.ALL) {
            event.registerEntityRenderer(wood.boats.boat.get(), context -> new GielinorBoatRenderer(context, wood.name(), false));
            event.registerEntityRenderer(wood.boats.chestBoat.get(), context -> new GielinorBoatRenderer(context, wood.name(), true));
        }
    }

    @Override
    public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
        if (look == null) {
            look = Pair.of(picture, super.getModelWithLocation(boat).getSecond());
        }
        return look;
    }
}
*///?}
