package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
//? if >=26.1 {
import java.util.List;
import net.minecraft.client.color.block.BlockTintSources;
//?} else {
/*import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
*///?}

/**
 * Client-only setup: the Magic Leaves tint and, before 26.1, the Magic Sapling's cutout layer and the leaves item tint.
 * From 26.1 the chunk layer follows the texture's transparency and the item definition carries the item tint.
 */
@Mod(value = WildycraftMod.MOD_ID, dist = Dist.CLIENT)
public final class WildycraftNeoForgeClient {
    public WildycraftNeoForgeClient(IEventBus modEventBus) {
        //? if >=26.1 {
        modEventBus.addListener(WildycraftNeoForgeClient::onBlockTints);
        //?} else {
        /*modEventBus.addListener(WildycraftNeoForgeClient::onClientSetup);
        modEventBus.addListener(WildycraftNeoForgeClient::onBlockColors);
        modEventBus.addListener(WildycraftNeoForgeClient::onItemColors);
        *///?}
    }

    //? if >=26.1 {
    private static void onBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(BlockTintSources.constant(MagicLeavesBlock.COLOR)), ModBlocks.MAGIC_LEAVES.get());
    }
    //?} else {
    /*@SuppressWarnings("deprecation")
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemBlockRenderTypes.setRenderLayer(ModBlocks.MAGIC_SAPLING.get(), RenderType.cutout()));
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> MagicLeavesBlock.COLOR, ModBlocks.MAGIC_LEAVES.get());
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> MagicLeavesBlock.COLOR, ModItems.MAGIC_LEAVES.get());
    }
    *///?}
}
