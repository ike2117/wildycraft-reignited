package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only setup: the Magic Leaves tint and the Magic Sapling's cutout layer. Only loaded on the client. */
final class ForgeClientSetup {
    private ForgeClientSetup() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(ForgeClientSetup::onClientSetup);
        modEventBus.addListener(ForgeClientSetup::onBlockColors);
        modEventBus.addListener(ForgeClientSetup::onItemColors);
    }

    @SuppressWarnings("removal")
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemBlockRenderTypes.setRenderLayer(ModBlocks.MAGIC_SAPLING.get(), RenderType.cutout()));
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> MagicLeavesBlock.COLOR, ModBlocks.MAGIC_LEAVES.get());
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> MagicLeavesBlock.COLOR, ModItems.MAGIC_LEAVES.get());
    }
}
