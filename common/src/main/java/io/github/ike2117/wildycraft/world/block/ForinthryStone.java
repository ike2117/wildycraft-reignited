package io.github.ike2117.wildycraft.world.block;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * Forinthry Cinder smelted into stone, and what is built of that. It is for players and structures, and no part of the terrain.
 * {@code tools/gielinor/stones.py} lists the same blocks and writes their models, recipes, loot and tags. The embers of the
 * smouldering ones are a layer of their models that is drawn at full brightness. They give no light and burn nobody.
 */
public final class ForinthryStone {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);

    public static final RegistrySupplier<Block> STONE = add("forinthry_stone", Block::new, smooth());
    public static final RegistrySupplier<Block> STONE_STAIRS = add("forinthry_stone_stairs", stairsOf(STONE), smooth());
    public static final RegistrySupplier<Block> STONE_SLAB = add("forinthry_stone_slab", SlabBlock::new, smooth());
    public static final RegistrySupplier<Block> STONE_WALL = add("forinthry_stone_wall", WallBlock::new, smooth().forceSolidOn());
    public static final RegistrySupplier<Block> BRICKS = add("forinthry_bricks", Block::new, bricks());
    public static final RegistrySupplier<Block> CRACKED_BRICKS = add("cracked_forinthry_bricks", Block::new, bricks());
    public static final RegistrySupplier<Block> SMOULDERING_BRICKS = add("smouldering_forinthry_bricks", Block::new, bricks());
    public static final RegistrySupplier<Block> BRICK_STAIRS = add("forinthry_brick_stairs", stairsOf(BRICKS), bricks());
    public static final RegistrySupplier<Block> BRICK_SLAB = add("forinthry_brick_slab", SlabBlock::new, bricks());
    public static final RegistrySupplier<Block> BRICK_WALL = add("forinthry_brick_wall", WallBlock::new, bricks().forceSolidOn());
    public static final RegistrySupplier<Block> PILLAR = add("forinthry_pillar", RotatedPillarBlock::new, smooth());
    public static final RegistrySupplier<Block> CHISELED = add("chiseled_forinthry_stone", Block::new, smooth());
    public static final RegistrySupplier<Block> SMOULDERING_CHISELED =
            add("smouldering_chiseled_forinthry_stone", Block::new, smooth());

    private ForinthryStone() {
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
    }

    private static Function<BlockBehaviour.Properties, Block> stairsOf(RegistrySupplier<Block> whole) {
        return properties -> new StairBlock(whole.get().defaultBlockState(), properties);
    }

    private static BlockBehaviour.Properties smooth() {
        return stone(SoundType.POLISHED_DEEPSLATE);
    }

    private static BlockBehaviour.Properties bricks() {
        return stone(SoundType.DEEPSLATE_BRICKS);
    }

    /** A little harder than cinder, and like it any pickaxe will do. */
    private static BlockBehaviour.Properties stone(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
                .sound(sound).strength(2, 6).requiresCorrectToolForDrops();
    }

    private static RegistrySupplier<Block> add(String id, Function<BlockBehaviour.Properties, Block> kind,
            BlockBehaviour.Properties properties) {
        Item.Properties itemProperties = new Item.Properties();
        //? if >=26.1 {
        properties.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
        itemProperties.setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(id))).useBlockDescriptionPrefix();
        //?}
        RegistrySupplier<Block> block = BLOCKS.register(id, () -> kind.apply(properties));
        RegistrySupplier<Item> item = ITEMS.register(id, () -> new BlockItem(block.get(), itemProperties));
        CreativeTabRegistry.appendStack(CreativeModeTabs.BUILDING_BLOCKS, () -> new ItemStack(item.get()));
        return block;
    }
}
