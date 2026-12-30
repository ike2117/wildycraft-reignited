package io.github.ike2117.wildycraft.world.block;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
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
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What the Wilderness's obelisks are made of, besides Forinthry Stone. Each block is complete alone, so that one can build with it. There are
 * no recipes, and nothing drops however one is broken: only the creative mode has them.
 * {@code tools/gielinor/obelisk_blocks.py} lists the same blocks and writes their models and loot.
 */
public final class ObeliskBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);

    public static final RegistrySupplier<Block> EYE_RUNESTONE = add("obelisk_eye_runestone", Shapes.block(), 7, stone());
    public static final RegistrySupplier<Block> TRIDENT_RUNESTONE = add("obelisk_trident_runestone", Shapes.block(), 7, stone());
    public static final RegistrySupplier<Block> INLAY_TILE = add("obelisk_inlay_tile", Shapes.block(), 5, stone());
    public static final RegistrySupplier<Block> LANTERN = add("obelisk_lantern", ObeliskBlock.LANTERN, 14, stone().noOcclusion());
    public static final RegistrySupplier<Block> CAPSTONE = add("obelisk_capstone", ObeliskBlock.CAPSTONE, 0, stone().noOcclusion());

    private ObeliskBlocks() {
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
    }

    /** Harder than Forinthry Stone, but any pickaxe will do. */
    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
                .sound(SoundType.DEEPSLATE_TILES).strength(3, 9).requiresCorrectToolForDrops();
    }

    private static RegistrySupplier<Block> add(String id, VoxelShape shape, int light, BlockBehaviour.Properties properties) {
        properties.lightLevel(state -> light);
        Item.Properties itemProperties = new Item.Properties();
        //? if >=26.1 {
        properties.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
        itemProperties.setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(id))).useBlockDescriptionPrefix();
        //?}
        RegistrySupplier<Block> block = BLOCKS.register(id, () -> new ObeliskBlock(properties, shape, light > 0));
        RegistrySupplier<Item> item = ITEMS.register(id, () -> new BlockItem(block.get(), itemProperties));
        CreativeTabRegistry.appendStack(CreativeModeTabs.BUILDING_BLOCKS, () -> new ItemStack(item.get()));
        return block;
    }
}
