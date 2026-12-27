package io.github.ike2117.wildycraft.client.world;

//? if >=26.1 {
import dev.architectury.registry.client.level.entity.EntityModelLayerRegistry;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;

/** Draws the boats of Gielinor's woods. Before 26.1 only the loaders let a boat have its own picture, so they do this there. */
public final class GielinorBoatRenderers {
    private GielinorBoatRenderers() {
    }

    public static void register() {
        for (GielinorWood wood : GielinorWood.ALL) {
            // Vanilla finds the picture by the name of the model.
            ModelLayerLocation boat = layer("boat/" + wood.name());
            ModelLayerLocation chestBoat = layer("chest_boat/" + wood.name());
            EntityModelLayerRegistry.register(boat, BoatModel::createBoatModel);
            EntityModelLayerRegistry.register(chestBoat, BoatModel::createChestBoatModel);
            EntityRendererRegistry.register(wood.boats.boat, context -> new BoatRenderer(context, boat));
            EntityRendererRegistry.register(wood.boats.chestBoat, context -> new BoatRenderer(context, chestBoat));
        }
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(WildycraftMod.id(name), "main");
    }
}
//?}
