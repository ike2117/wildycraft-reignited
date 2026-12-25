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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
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
            log(MapColor.COLOR_BLACK, SoundType.BASALT, 2));
    public static final RegistrySupplier<Block> BLEACHED_LOG = add("bleached_log", GielinorLogBlock::new,
            log(MapColor.SAND, SoundType.WOOD, 2));

    public static final RegistrySupplier<Block> MUSHROOM_STEM = add("fossil_mushroom_stem", GielinorLogBlock::new,
            log(MapColor.QUARTZ, SoundType.WOOD, 0.4F));
    public static final RegistrySupplier<Block> YELLOW_CAP = add("yellow_mushroom_cap", Block::new,
            log(MapColor.SAND, SoundType.WOOD, 0.35F));
    public static final RegistrySupplier<Block> SLATE_CAP = add("slate_mushroom_cap", Block::new,
            log(MapColor.CLAY, SoundType.WOOD, 0.35F));
    public static final RegistrySupplier<Block> TERRACOTTA_CAP = add("terracotta_mushroom_cap", Block::new,
            log(MapColor.TERRACOTTA_RED, SoundType.WOOD, 0.35F));
    public static final RegistrySupplier<Block> TOADSTOOLS = addPlant("fossil_toadstools", FossilToadstoolsBlock::new,
            plant(MapColor.SAND));

    /** The burnt ground of the Wilderness. It takes a pickaxe, as tuff does. */
    public static final RegistrySupplier<Block> FORINTHRY_CINDER = add("forinthry_cinder", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).sound(SoundType.TUFF).strength(1.5F, 6)
                    .requiresCorrectToolForDrops());

    private GielinorBlocks() {
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
    }

    /** Whether a block is part of a giant mushroom. */
    public static boolean isMushroom(BlockState state) {
        return state.is(MUSHROOM_STEM.get()) || state.is(YELLOW_CAP.get()) || state.is(SLATE_CAP.get())
                || state.is(TERRACOTTA_CAP.get());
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

    /** A plant without an item, so that nobody has to store it. */
    private static RegistrySupplier<Block> addPlant(String id, Function<BlockBehaviour.Properties, Block> kind,
            BlockBehaviour.Properties properties) {
        //? if >=26.1
        properties.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
        return BLOCKS.register(id, () -> kind.apply(properties));
    }

    private static BlockBehaviour.Properties log(MapColor color, SoundType sound, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(hardness);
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
