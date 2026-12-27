package io.github.ike2117.wildycraft.world.block;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * What the trees and mushrooms of Gielinor are made of where vanilla has nothing like it, and the burnt ground of the Wilderness. {@code tools/gielinor/blocks.py}
 * lists the same blocks and writes their models, loot and tags. All other ground is made of vanilla's blocks, so that nobody
 * has to store a second kind of dirt.
 */
public final class GielinorBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);

    public static final RegistrySupplier<Block> WILLOW_LOG = add("willow_log", GielinorLogBlock::new,
            log(MapColor.COLOR_GRAY, SoundType.WOOD, 2));
    public static final RegistrySupplier<Block> WILLOW_LEAVES = add("willow_leaves", GielinorLeavesBlock::new,
            leaves(MapColor.PLANT));
    public static final RegistrySupplier<Block> YEW_LOG = add("yew_log", GielinorLogBlock::new,
            log(MapColor.COLOR_BROWN, SoundType.WOOD, 2.5F));
    public static final RegistrySupplier<Block> YEW_LEAVES = add("yew_leaves", GielinorLeavesBlock::new,
            leaves(MapColor.COLOR_GREEN));
    public static final RegistrySupplier<Block> CHARRED_LOG = add("charred_log", GielinorLogBlock::new,
            burntLog(MapColor.COLOR_BLACK, SoundType.BASALT, 2));
    public static final RegistrySupplier<Block> BLEACHED_LOG = add("bleached_log", GielinorLogBlock::new,
            log(MapColor.SAND, SoundType.WOOD, 2));
    public static final RegistrySupplier<Block> MAPLE_LOG = add("maple_log", GielinorLogBlock::new,
            log(MapColor.TERRACOTTA_ORANGE, SoundType.WOOD, 2));
    public static final RegistrySupplier<Block> MAPLE_LEAVES = add("maple_leaves", GielinorLeavesBlock::new,
            leaves(MapColor.COLOR_ORANGE));
    public static final RegistrySupplier<Block> PALM_LOG = add("palm_log", GielinorLogBlock::new,
            log(MapColor.SAND, SoundType.WOOD, 2));
    public static final RegistrySupplier<Block> PALM_LEAVES = add("palm_leaves", GielinorLeavesBlock::new,
            leaves(MapColor.PLANT));
    public static final RegistrySupplier<Block> MAGIC_LOG = add("magic_log", GielinorLogBlock::new,
            log(MapColor.TERRACOTTA_YELLOW, SoundType.WOOD, 3));
    public static final RegistrySupplier<Block> MAGIC_LEAVES = add("magic_leaves", MagicLeavesBlock::new,
            leaves(MapColor.PLANT));

    public static final RegistrySupplier<Block> YELLOW_CAP = add("yellow_mushroom_cap", Block::new,
            cap(MapColor.SAND, SoundType.WOOD, 0.35F));
    public static final RegistrySupplier<Block> SLATE_CAP = add("slate_mushroom_cap", Block::new,
            cap(MapColor.CLAY, SoundType.WOOD, 0.35F));
    public static final RegistrySupplier<Block> TERRACOTTA_CAP = add("terracotta_mushroom_cap", Block::new,
            cap(MapColor.TERRACOTTA_RED, SoundType.WOOD, 0.35F));
    public static final RegistrySupplier<Block> TEAL_CAP = add("teal_mushroom_cap", Block::new,
            cap(MapColor.COLOR_CYAN, SoundType.WOOD, 0.35F));
    public static final RegistrySupplier<Block> TOADSTOOLS = addPlant("fossil_toadstools", FossilToadstoolsBlock::new,
            plant(MapColor.SAND));

    /** The burnt ground of the Wilderness. It takes a pickaxe, as tuff does. */
    public static final RegistrySupplier<Block> FORINTHRY_CINDER = add("forinthry_cinder", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).sound(SoundType.TUFF).strength(1.5F, 6)
                    .requiresCorrectToolForDrops());

    public static final List<RegistrySupplier<Block>> LEAVES =
            List.of(WILLOW_LEAVES, YEW_LEAVES, MAPLE_LEAVES, PALM_LEAVES, MAGIC_LEAVES);

    /** So much rarer than vanilla's saplings do magic ones grow. */
    private static final int MAGIC_SLOWNESS = 10;
    // They come last, so that the blocks that worlds already have keep their order, by which trees that meet are merged.
    public static final RegistrySupplier<Block> WILLOW_SAPLING = addSapling("willow", 1, false, MapColor.PLANT);
    public static final RegistrySupplier<Block> YEW_SAPLING = addSapling("yew", 1, false, MapColor.COLOR_GREEN);
    public static final RegistrySupplier<Block> MAPLE_SAPLING = addSapling("maple", 1, false, MapColor.COLOR_ORANGE);
    public static final RegistrySupplier<Block> PALM_SAPLING = addSapling("palm", 1, true, MapColor.PLANT);
    public static final RegistrySupplier<Block> MAGIC_SAPLING = addSapling("magic", MAGIC_SLOWNESS, false, MapColor.PLANT);

    public static final List<RegistrySupplier<Block>> SAPLINGS =
            List.of(WILLOW_SAPLING, YEW_SAPLING, MAPLE_SAPLING, PALM_SAPLING, MAGIC_SAPLING);

    private GielinorBlocks() {
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
    }

    /** Whether a block is part of a giant mushroom. Their stems and one of the caps are vanilla's. */
    public static boolean isMushroom(BlockState state) {
        return state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(YELLOW_CAP.get()) || state.is(SLATE_CAP.get())
                || state.is(TERRACOTTA_CAP.get()) || state.is(TEAL_CAP.get());
    }

    private static RegistrySupplier<Block> add(String id, Function<BlockBehaviour.Properties, Block> kind,
            BlockBehaviour.Properties properties) {
        //? if >=26.1 {
        properties.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
        Item.Properties itemProperties = new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(id))).useBlockDescriptionPrefix();
        //?} else {
        /*Item.Properties itemProperties = new Item.Properties();
        *///?}
        RegistrySupplier<Block> block = BLOCKS.register(id, () -> kind.apply(properties));
        RegistrySupplier<Item> item = ITEMS.register(id, () -> new BlockItem(block.get(), itemProperties));
        CreativeTabRegistry.appendStack(CreativeModeTabs.NATURAL_BLOCKS, () -> new ItemStack(item.get()));
        return block;
    }

    /** A sapling, and the same in a flower pot, which has no item. */
    private static RegistrySupplier<Block> addSapling(String tree, int slowness, boolean onSand, MapColor color) {
        RegistrySupplier<Block> sapling = add(tree + "_sapling",
                properties -> GielinorSaplingBlock.of(tree, slowness, onSand, properties), plant(color).randomTicks());
        // It tells the empty pot about itself, for which the sapling has to be there already.
        addPlant("potted_" + tree + "_sapling", properties -> new FlowerPotBlock(sapling.get(), properties),
                BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY));
        return sapling;
    }

    /** A plant without an item, so that nobody has to store it. */
    private static RegistrySupplier<Block> addPlant(String id, Function<BlockBehaviour.Properties, Block> kind,
            BlockBehaviour.Properties properties) {
        //? if >=26.1
        properties.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
        return BLOCKS.register(id, () -> kind.apply(properties));
    }

    private static BlockBehaviour.Properties cap(MapColor color, SoundType sound, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(hardness);
    }

    /** A log that fire does not take, as the stems of the Nether. */
    private static BlockBehaviour.Properties burntLog(MapColor color, SoundType sound, float hardness) {
        return cap(color, sound, hardness).instrument(NoteBlockInstrument.BASS);
    }

    private static BlockBehaviour.Properties log(MapColor color, SoundType sound, float hardness) {
        return burntLog(color, sound, hardness).ignitedByLava();
    }

    /** As vanilla's leaves, but for the mobs that may stand on them. */
    private static BlockBehaviour.Properties leaves(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(SoundType.GRASS).strength(0.2F).randomTicks()
                .noOcclusion().isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false).pushReaction(PushReaction.DESTROY)
                .isRedstoneConductor((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties plant(MapColor color) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(color).sound(SoundType.GRASS)
                .instabreak().pushReaction(PushReaction.DESTROY);
        //? if >=26.1 {
        return properties.noCollision();
        //?} else {
        /*return properties.noCollission();
        *///?}
    }
}
