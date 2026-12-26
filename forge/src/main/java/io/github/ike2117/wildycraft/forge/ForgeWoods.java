package io.github.ike2117.wildycraft.forge;

import dev.architectury.hooks.item.tool.AxeItemHooks;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * What Gielinor's logs, leaves and saplings are good for besides building. Stripping and composting are data files on NeoForge, which
 * {@code tools/gielinor/blocks.py} writes. Keep the two in step.
 */
final class ForgeWoods {
    private static final float COMPOST = 0.3F;

    private ForgeWoods() {
    }

    static void onSetup(FMLCommonSetupEvent event) {
        // Other mods write to the same tables, and setup runs for several mods at once.
        event.enqueueWork(ForgeWoods::register);
    }

    private static void register() {
        GielinorBlocks.LEAVES.forEach(leaves -> ComposterBlock.COMPOSTABLES.put(leaves.get().asItem(), COMPOST));
        GielinorBlocks.SAPLINGS.forEach(sapling -> ComposterBlock.COMPOSTABLES.put(sapling.get().asItem(), COMPOST));
        strip(GielinorBlocks.WILLOW_LOG.get(), Blocks.STRIPPED_SPRUCE_LOG);
        strip(GielinorBlocks.YEW_LOG.get(), Blocks.STRIPPED_MANGROVE_LOG);
        strip(GielinorBlocks.CHARRED_LOG.get(), Blocks.STRIPPED_DARK_OAK_LOG);
        strip(GielinorBlocks.BLEACHED_LOG.get(), Blocks.STRIPPED_BIRCH_LOG);
        strip(GielinorBlocks.MAPLE_LOG.get(), Blocks.STRIPPED_JUNGLE_LOG);
        strip(GielinorBlocks.PALM_LOG.get(), Blocks.STRIPPED_ACACIA_LOG);
        strip(GielinorBlocks.MAGIC_LOG.get(), Blocks.STRIPPED_BIRCH_LOG);
    }

    /** To the wood of the planks that the log makes, so that nobody has to store another kind. */
    private static void strip(Block log, Block stripped) {
        AxeItemHooks.addStrippable(log, stripped);
    }
}
