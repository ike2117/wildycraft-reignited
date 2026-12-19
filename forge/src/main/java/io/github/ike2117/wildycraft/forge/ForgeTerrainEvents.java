package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;

/** The wood fuel values, which Forge resolves through an event. Gielinor Soil tills in {@link ForgeGielinorSoilBlock}. */
final class ForgeTerrainEvents {
    private ForgeTerrainEvents() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(ForgeTerrainEvents::onFuelBurnTime);
    }

    // Wildycraft's wood burns for 300 ticks, as 1.7.10 burned every wood-material block.
    private static void onFuelBurnTime(FurnaceFuelBurnTimeEvent event) {
        for (Supplier<? extends Item> wood : ModItems.woodFuels()) {
            if (event.getItemStack().is(wood.get())) {
                event.setBurnTime(ModItems.WOOD_BURN_TIME);
                return;
            }
        }
    }
}
