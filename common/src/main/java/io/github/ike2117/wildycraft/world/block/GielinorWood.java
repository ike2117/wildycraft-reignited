package io.github.ike2117.wildycraft.world.block;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.mixin.FireBlockInvoker;
import io.github.ike2117.wildycraft.world.boat.GielinorBoats;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
//? if >=26.1 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SignItem;
//? if >=26.1 {
import net.minecraft.world.item.component.ItemContainerContents;
//?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
//? if >=26.1 {
import net.minecraft.world.level.block.ShelfBlock;
//?}
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * One of Gielinor's own woods, with everything that vanilla makes of a wood but buttons and pressure plates. All of it behaves as
 * vanilla's does. {@code tools/gielinor/woods.py} lists the same things and writes their models, recipes, loot and tags.
 */
public final class GielinorWood {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);

    public static final GielinorWood WILLOW = new GielinorWood("willow", GielinorBlocks.WILLOW_LOG, 2, MapColor.COLOR_GRAY,
            MapColor.COLOR_LIGHT_GRAY, Sound.PLAIN);
    public static final GielinorWood YEW = new GielinorWood("yew", GielinorBlocks.YEW_LOG, 2.5F, MapColor.COLOR_BROWN,
            MapColor.DIRT, Sound.PLAIN);
    /** It has burnt already: neither fire nor furnaces take it, like the woods of the Nether. */
    public static final GielinorWood CHARRED = new GielinorWood("charred", GielinorBlocks.CHARRED_LOG, 2, MapColor.COLOR_BLACK,
            MapColor.TERRACOTTA_GRAY, Sound.BURNT);
    public static final GielinorWood BLEACHED = new GielinorWood("bleached", GielinorBlocks.BLEACHED_LOG, 2, MapColor.SAND,
            MapColor.WOOL, Sound.PLAIN);
    public static final GielinorWood MAPLE = new GielinorWood("maple", GielinorBlocks.MAPLE_LOG, 2, MapColor.TERRACOTTA_ORANGE,
            MapColor.COLOR_ORANGE, Sound.PLAIN);
    public static final GielinorWood PALM = new GielinorWood("palm", GielinorBlocks.PALM_LOG, 2, MapColor.SAND,
            MapColor.SAND, Sound.PLAIN);
    public static final GielinorWood MAGIC = new GielinorWood("magic", GielinorBlocks.MAGIC_LOG, 3, MapColor.TERRACOTTA_YELLOW,
            MapColor.WARPED_STEM, Sound.PLAIN);

    public static final List<GielinorWood> ALL = List.of(WILLOW, YEW, CHARRED, BLEACHED, MAPLE, PALM, MAGIC);

    /** What a wood sounds like: as its log, which was there first. */
    private enum Sound {
        PLAIN, BURNT;

        /** Vanilla's wood whose sounds it has. */
        BlockSetType set() {
            return switch (this) {
                case PLAIN -> BlockSetType.OAK;
                case BURNT -> BlockSetType.CRIMSON;
            };
        }

        /** That of the log and all that is cut from it. As in the Nether, only the boards sound like wood where the log does not. */
        SoundType log() {
            return this == BURNT ? SoundType.BASALT : SoundType.WOOD;
        }

        WoodType wood() {
            return switch (this) {
                case PLAIN -> WoodType.OAK;
                case BURNT -> WoodType.CRIMSON;
            };
        }
    }

    private final String name;
    private final boolean burns;
    private final MapColor color;
    private final SoundType sound;
    private final BlockSetType set;
    private final WoodType type;

    public final RegistrySupplier<Block> log;
    public final RegistrySupplier<Block> wood;
    public final RegistrySupplier<Block> strippedLog;
    public final RegistrySupplier<Block> strippedWood;
    public final RegistrySupplier<Block> planks;
    public final RegistrySupplier<Block> stairs;
    public final RegistrySupplier<Block> slab;
    public final RegistrySupplier<Block> fence;
    public final RegistrySupplier<Block> fenceGate;
    public final RegistrySupplier<Block> door;
    public final RegistrySupplier<Block> trapdoor;
    public final RegistrySupplier<Block> sign;
    public final RegistrySupplier<Block> wallSign;
    public final RegistrySupplier<Block> hangingSign;
    public final RegistrySupplier<Block> wallHangingSign;
    //? if >=26.1 {
    public final RegistrySupplier<Block> shelf;
    //?}
    public final GielinorBoats boats;

    private GielinorWood(String name, RegistrySupplier<Block> log, float logHardness, MapColor bark, MapColor color, Sound sound) {
        String id = WildycraftMod.id(name).toString();
        this.name = name;
        this.burns = sound != Sound.BURNT;
        this.color = color;
        this.set = blockSet(id, sound.set());
        this.type = woodType(id, set, sound.wood());
        this.sound = set.soundType();
        this.log = log;
        CreativeTabRegistry.appendStack(CreativeModeTabs.BUILDING_BLOCKS, () -> new ItemStack(log.get()));
        wood = building("%s_wood", RotatedPillarBlock::new, () -> pillar(bark, sound, logHardness));
        strippedLog = building("stripped_%s_log", RotatedPillarBlock::new, () -> pillar(color, sound, logHardness));
        strippedWood = building("stripped_%s_wood", RotatedPillarBlock::new, () -> pillar(color, sound, logHardness));
        planks = building("%s_planks", Block::new, () -> board().strength(2, 3));
        stairs = building("%s_stairs", properties -> new StairBlock(planks.get().defaultBlockState(), properties),
                () -> board().strength(2, 3));
        slab = building("%s_slab", SlabBlock::new, () -> board().strength(2, 3));
        fence = building("%s_fence", FenceBlock::new, () -> board().forceSolidOn().strength(2, 3));
        fenceGate = building("%s_fence_gate", this::gate, () -> board().forceSolidOn().strength(2, 3));
        door = add("%s_door", this::door, () -> board().strength(3).noOcclusion().pushReaction(PushReaction.DESTROY),
                CreativeModeTabs.BUILDING_BLOCKS, DoubleHighBlockItem::new, UnaryOperator.identity());
        trapdoor = building("%s_trapdoor", this::trapdoor,
                () -> board().strength(3).noOcclusion().isValidSpawn((state, level, pos, mob) -> false));
        //? if >=26.1 {
        shelf = add("%s_shelf", ShelfBlock::new, () -> board().sound(SoundType.SHELF).strength(2, 3), CreativeModeTabs.FUNCTIONAL_BLOCKS,
                BlockItem::new, item -> item.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
        //?}
        sign = add("%s_sign", this::standingSign, this::signs, CreativeModeTabs.FUNCTIONAL_BLOCKS, this::signItem,
                item -> item.stacksTo(16));
        wallSign = block("%s_wall_sign", this::wallSign, () -> onWall(sign.get()));
        hangingSign = add("%s_hanging_sign", this::ceilingSign, this::signs, CreativeModeTabs.FUNCTIONAL_BLOCKS, this::hangingSignItem,
                item -> item.stacksTo(16));
        wallHangingSign = block("%s_wall_hanging_sign", this::wallHangingSign, () -> onWall(hangingSign.get()));
        boats = new GielinorBoats(name, planks);
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
        GielinorBoats.register();
    }

    /** Tells vanilla's tables about the woods. The loaders call it once all is registered, one mod at a time. */
    public static void afterRegistration() {
        FireBlockInvoker fire = (FireBlockInvoker) Blocks.FIRE;
        for (GielinorWood wood : ALL) {
            wood.boats.letDispensersPlaceThem();
            if (wood.burns) {
                List.of(wood.planks, wood.stairs, wood.slab, wood.fence, wood.fenceGate)
                        .forEach(block -> fire.wildycraft$setFlammable(block.get(), 5, 20));
                List.of(wood.wood, wood.strippedLog, wood.strippedWood)
                        .forEach(block -> fire.wildycraft$setFlammable(block.get(), 5, 5));
                //? if >=26.1 {
                fire.wildycraft$setFlammable(wood.shelf.get(), 30, 20);
                //?}
            }
        }
        VillageBlocks.letFireBurn(fire);
    }

    /** What it is called in the names of its blocks. */
    public String name() {
        return name;
    }

    /** What its signs are drawn with. The loaders add it to vanilla's list, which only they can. */
    public WoodType type() {
        return type;
    }

    /** The blocks that hold the text of a sign. */
    public static List<Block> signBlocks() {
        return ALL.stream().flatMap(wood -> List.of(wood.sign.get(), wood.wallSign.get()).stream()).toList();
    }

    /** The same for hanging signs. */
    public static List<Block> hangingSignBlocks() {
        return ALL.stream().flatMap(wood -> List.of(wood.hangingSign.get(), wood.wallHangingSign.get()).stream()).toList();
    }

    private BlockBehaviour.Properties board() {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(color).sound(sound)
                .instrument(NoteBlockInstrument.BASS);
        return burns ? properties.ignitedByLava() : properties;
    }

    private BlockBehaviour.Properties pillar(MapColor side, Sound like, float hardness) {
        return board().mapColor(side).sound(like.log()).strength(hardness);
    }

    private BlockBehaviour.Properties signs() {
        BlockBehaviour.Properties properties = board().forceSolidOn().strength(1);
        //? if >=26.1 {
        return properties.noCollision();
        //?} else {
        /*return properties.noCollission();
        *///?}
    }

    /** A sign on a wall, which drops the standing one and is called the same. */
    private BlockBehaviour.Properties onWall(Block standing) {
        //? if >=26.1 {
        return signs().overrideLootTable(standing.getLootTable()).overrideDescription(standing.getDescriptionId());
        //?} else {
        /*return signs().dropsLike(standing);
        *///?}
    }

    private RegistrySupplier<Block> building(String id, Function<BlockBehaviour.Properties, Block> kind,
            Supplier<BlockBehaviour.Properties> properties) {
        return add(id, kind, properties, CreativeModeTabs.BUILDING_BLOCKS, BlockItem::new, UnaryOperator.identity());
    }

    private RegistrySupplier<Block> add(String id, Function<BlockBehaviour.Properties, Block> kind, Supplier<BlockBehaviour.Properties> properties,
            ResourceKey<CreativeModeTab> tab, BiFunction<Block, Item.Properties, Item> itemKind, UnaryOperator<Item.Properties> itemProperties) {
        RegistrySupplier<Block> block = block(id, kind, properties);
        String path = id.formatted(name);
        RegistrySupplier<Item> item = ITEMS.register(path, () -> {
            Item.Properties own = itemProperties.apply(new Item.Properties());
            //? if >=26.1
            own.setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(path))).useBlockDescriptionPrefix();
            return itemKind.apply(block.get(), own);
        });
        CreativeTabRegistry.appendStack(tab, () -> new ItemStack(item.get()));
        return block;
    }

    private RegistrySupplier<Block> block(String id, Function<BlockBehaviour.Properties, Block> kind,
            Supplier<BlockBehaviour.Properties> properties) {
        String path = id.formatted(name);
        return BLOCKS.register(path, () -> {
            if (WoodType.values().noneMatch(type::equals)) {
                throw new IllegalStateException("The loader makes " + path + " before it has listed its wood");
            }
            BlockBehaviour.Properties own = properties.get();
            //? if >=26.1
            own.setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(path)));
            return kind.apply(own);
        });
    }

    // Vanilla changed the order of what these take twice.
    //? if >=1.21 {
    private Block door(BlockBehaviour.Properties properties) {
        return new DoorBlock(set, properties);
    }

    private Block trapdoor(BlockBehaviour.Properties properties) {
        return new TrapDoorBlock(set, properties);
    }

    private Block gate(BlockBehaviour.Properties properties) {
        return new FenceGateBlock(type, properties);
    }

    private Block standingSign(BlockBehaviour.Properties properties) {
        return new StandingSignBlock(type, properties);
    }

    private Block wallSign(BlockBehaviour.Properties properties) {
        return new WallSignBlock(type, properties);
    }

    private Block ceilingSign(BlockBehaviour.Properties properties) {
        return new CeilingHangingSignBlock(type, properties);
    }

    private Block wallHangingSign(BlockBehaviour.Properties properties) {
        return new WallHangingSignBlock(type, properties);
    }
    //?} else {
    /*private Block door(BlockBehaviour.Properties properties) {
        return new DoorBlock(properties, set);
    }

    private Block trapdoor(BlockBehaviour.Properties properties) {
        return new TrapDoorBlock(properties, set);
    }

    private Block gate(BlockBehaviour.Properties properties) {
        return new FenceGateBlock(properties, type);
    }

    private Block standingSign(BlockBehaviour.Properties properties) {
        return new StandingSignBlock(properties, type);
    }

    private Block wallSign(BlockBehaviour.Properties properties) {
        return new WallSignBlock(properties, type);
    }

    private Block ceilingSign(BlockBehaviour.Properties properties) {
        return new CeilingHangingSignBlock(properties, type);
    }

    private Block wallHangingSign(BlockBehaviour.Properties properties) {
        return new WallHangingSignBlock(properties, type);
    }
    *///?}

    private Item signItem(Block standing, Item.Properties properties) {
        //? if >=26.1 {
        return new SignItem(standing, wallSign.get(), properties);
        //?} else {
        /*return new SignItem(properties, standing, wallSign.get());
        *///?}
    }

    private Item hangingSignItem(Block ceiling, Item.Properties properties) {
        return new HangingSignItem(ceiling, wallHangingSign.get(), properties);
    }

    private static WoodType woodType(String id, BlockSetType set, WoodType like) {
        return new WoodType(id, set, like.soundType(), like.hangingSignSoundType(), like.fenceGateClose(), like.fenceGateOpen());
    }

    private static BlockSetType blockSet(String id, BlockSetType like) {
        //? if >=1.21 {
        return new BlockSetType(id, like.canOpenByHand(), like.canOpenByWindCharge(), like.canButtonBeActivatedByArrows(),
                like.pressurePlateSensitivity(), like.soundType(), like.doorClose(), like.doorOpen(), like.trapdoorClose(),
                like.trapdoorOpen(), like.pressurePlateClickOff(), like.pressurePlateClickOn(), like.buttonClickOff(), like.buttonClickOn());
        //?} else {
        /*return new BlockSetType(id, like.canOpenByHand(), like.soundType(), like.doorClose(), like.doorOpen(), like.trapdoorClose(),
                like.trapdoorOpen(), like.pressurePlateClickOff(), like.pressurePlateClickOn(), like.buttonClickOff(), like.buttonClickOn());
        *///?}
    }
}
