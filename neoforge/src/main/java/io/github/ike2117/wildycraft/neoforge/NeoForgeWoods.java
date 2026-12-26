package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** What NeoForge has to be told about Gielinor's woods. What it reads from data files, {@code tools/gielinor/blocks.py} writes. */
final class NeoForgeWoods {
    private NeoForgeWoods() {
    }

    static void init(IEventBus modEventBus) {
        // Architectury makes the blocks at the same event, and the lists of woods come before them.
        modEventBus.addListener(EventPriority.HIGHEST, NeoForgeWoods::onRegister);
        modEventBus.addListener(NeoForgeWoods::onBlockEntities);
        // Other mods write to the same tables, and setup runs for several mods at once.
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(GielinorWood::afterRegistration));
    }

    /** Before the blocks are made: vanilla's lists of the kinds of wood. */
    private static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.BLOCK)) {
            return;
        }
        for (GielinorWood wood : GielinorWood.ALL) {
            BlockSetType.register(wood.type().setType());
            WoodType.register(wood.type());
        }
    }

    /** Signs hold their text, and shelves their items, in vanilla's block entities. */
    private static void onBlockEntities(BlockEntityTypeAddBlocksEvent event) {
        allow(event, BlockEntityType.SIGN, GielinorWood.signBlocks());
        allow(event, BlockEntityType.HANGING_SIGN, GielinorWood.hangingSignBlocks());
        //? if >=26.1
        allow(event, BlockEntityType.SHELF, GielinorWood.ALL.stream().map(wood -> wood.shelf.get()).toList());
    }

    private static void allow(BlockEntityTypeAddBlocksEvent event, BlockEntityType<?> type, List<Block> blocks) {
        event.modify(type, blocks.toArray(Block[]::new));
    }
}
