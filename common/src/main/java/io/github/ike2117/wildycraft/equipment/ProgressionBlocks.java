package io.github.ike2117.wildycraft.equipment;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.BlockKind;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.MetalBlock;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * The Mithril, Adamantite and Runite ores with their storage blocks. The ores are plain blocks, as they give XP when
 * smelted and not when mined. They do not generate: Creative is the only source for now.
 */
final class ProgressionBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);

    private ProgressionBlocks() {
    }

    static void register() {
        for (MetalBlock metal : MetalBlock.values()) {
            RegistrySupplier<Block> block = BLOCKS.register(metal.id(), () -> new Block(properties(metal)));
            RegistrySupplier<Item> item = ITEMS.register(metal.id(), () -> new BlockItem(block.get(), itemProperties(metal)));
            CreativeTabRegistry.appendStack(metal.kind() == BlockKind.ORE ? CreativeModeTabs.NATURAL_BLOCKS
                    : CreativeModeTabs.BUILDING_BLOCKS, () -> new ItemStack(item.get()));
        }
        BLOCKS.register();
        ITEMS.register();
    }

    /** Block properties; from 26.1 they carry the block's registry key. */
    private static BlockBehaviour.Properties properties(MetalBlock metal) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
        //? if >=26.1 {
        properties.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(metal.id())));
        //?}
        boolean refined = metal.kind() == BlockKind.METAL;
        return properties.mapColor(refined ? MapColor.METAL : MapColor.STONE).sound(refined ? SoundType.METAL : SoundType.STONE)
                .strength(metal.hardness(), metal.resistance()).requiresCorrectToolForDrops();
    }

    /** Item properties; from 26.1 they carry the item's registry key. */
    private static Item.Properties itemProperties(MetalBlock metal) {
        //? if >=26.1 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(metal.id())))
                .useBlockDescriptionPrefix();
        //?} else {
        /*return new Item.Properties();
        *///?}
    }
}
