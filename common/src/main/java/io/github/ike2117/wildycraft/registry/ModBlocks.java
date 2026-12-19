package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.block.BoxTrapBlock;
import io.github.ike2117.wildycraft.block.BrazierBlock;
import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.block.SingleMobSpawnerBlock;
import io.github.ike2117.wildycraft.block.TrophyBlock;
import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.block.MagicSaplingBlock;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.block.RsPortalBlock;
import io.github.ike2117.wildycraft.block.RuniteOreBlock;
import io.github.ike2117.wildycraft.block.TaintedEarthBlock;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Blocks ported from 1.7.10 Wildycraft. Explosion resistance is the 1.7.10 {@code setResistance} value times 3/5,
 * which is how 1.7.10 stored it internally and how modern {@code strength} expects it.
 */
public final class ModBlocks {
    // Ores: Material.rock in 1.7.10, harvest level 2 (iron) for mithril and 3 (diamond) for adamantite and runite.
    public static final Supplier<Block> MITHRIL_ORE = ore("mithril_ore", 7.0F, 30.0F);
    public static final Supplier<Block> ADAMANTITE_ORE = ore("adamantite_ore", 10.0F, 42.0F);
    public static final Supplier<Block> RUNITE_ORE = PlatformServices.INSTANCE.registerBlock("runite_ore",
            () -> new RuniteOreBlock(oreProperties("runite_ore", 20.0F, 90.0F)));

    // Storage blocks: Material.iron in 1.7.10, so any pickaxe harvests them.
    public static final Supplier<Block> MITHRIL_BLOCK = storageBlock("mithril_block", 10.0F, 900.0F);
    public static final Supplier<Block> ADAMANT_BLOCK = storageBlock("adamant_block", 10.0F, 1500.0F);
    public static final Supplier<Block> RUNE_BLOCK = storageBlock("rune_block", 20.0F, 2400.0F);

    // Terrain (stage 3). Map colors, note block instruments and piston behavior follow the 1.7.10 materials.
    // BlockCondensedCobble, Material.rock: any pickaxe harvests it.
    public static final Supplier<Block> DENSE_STONE = PlatformServices.INSTANCE.registerBlock("dense_stone",
            () -> new Block(RegistryHelpers.blockProperties("dense_stone")
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .sound(SoundType.STONE)
                    .strength(4.0F, 18.0F)
                    .requiresCorrectToolForDrops()));
    public static final Supplier<Block> HALLOWEEN_CANDY_BOX = PlatformServices.INSTANCE.registerBlock("halloween_candy_box",
            () -> new Block(RegistryHelpers.blockProperties("halloween_candy_box").mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM).sound(SoundType.STONE)
                    .strength(1.0F, 0.6F).requiresCorrectToolForDrops()));
    public static final Supplier<Block> KALPHITE_SAND = PlatformServices.INSTANCE.registerBlock("kalphite_sand",
            () -> new Block(RegistryHelpers.blockProperties("kalphite_sand").mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.SNARE).sound(SoundType.SAND)
                    .strength(30.0F, 30.0F)));
    public static final Supplier<Block> KALPHITE_HIVE = PlatformServices.INSTANCE.registerBlock("kalphite_hive",
            () -> new Block(RegistryHelpers.blockProperties("kalphite_hive").mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM).sound(SoundType.STONE)
                    .strength(50.0F, 60.0F).requiresCorrectToolForDrops()));
    // BlockRSDirt, Material.ground. Its 1.7.10 canSustainPlant accepted every bush; the dirt tag covers vanilla plants.
    public static final Supplier<Block> GIELINOR_SOIL = PlatformServices.INSTANCE.registerBlock("gielinor_soil",
            () -> PlatformServices.INSTANCE.createGielinorSoil(RegistryHelpers.blockProperties("gielinor_soil")
                    .mapColor(MapColor.DIRT)
                    .sound(SoundType.GRASS)
                    .strength(1.0F, 18.0F)));
    // BlockRSFarmland, Material.ground with the sand step sound; tilled from Gielinor Soil.
    public static final Supplier<GielinorFarmlandBlock> GIELINOR_FARMLAND = PlatformServices.INSTANCE.registerBlock("gielinor_farmland",
            () -> PlatformServices.INSTANCE.createGielinorFarmland(RegistryHelpers.blockProperties("gielinor_farmland")
                    .mapColor(MapColor.DIRT)
                    .randomTicks()
                    .sound(SoundType.SAND)
                    .strength(1.0F, 18.0F)
                    .isViewBlocking((state, level, pos) -> true)
                    .isSuffocating((state, level, pos) -> true)));
    // BlockRSSand and BlockRSAsh, Material.sand: plain blocks that do not fall.
    public static final Supplier<Block> GIELINOR_SAND = PlatformServices.INSTANCE.registerBlock("gielinor_sand",
            () -> new Block(RegistryHelpers.blockProperties("gielinor_sand")
                    .mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.SNARE)
                    .sound(SoundType.SAND)
                    .strength(1.0F, 3.0F)));
    public static final Supplier<Block> ASH = PlatformServices.INSTANCE.registerBlock("ash",
            () -> new Block(RegistryHelpers.blockProperties("ash")
                    .mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.SNARE)
                    .sound(SoundType.SNOW)
                    .strength(1.0F, 24.0F)));
    public static final Supplier<Block> BASALT = PlatformServices.INSTANCE.registerBlock("basalt",
            () -> new Block(RegistryHelpers.blockProperties("basalt").mapColor(MapColor.COLOR_BLACK)
                    .instrument(NoteBlockInstrument.BASEDRUM).sound(SoundType.STONE)
                    .strength(10.0F, 900.0F).requiresCorrectToolForDrops()));
    public static final Supplier<TaintedEarthBlock> TAINTED_EARTH = PlatformServices.INSTANCE.registerBlock("tainted_earth",
            () -> new TaintedEarthBlock(RegistryHelpers.blockProperties("tainted_earth")
                    .mapColor(MapColor.TERRACOTTA_GREEN).sound(SoundType.GRASS).strength(1.0F, 12.0F)));
    public static final Supplier<RsPortalBlock> RS_PORTAL = PlatformServices.INSTANCE.registerBlock("rs_portal",
            () -> new RsPortalBlock(RegistryHelpers.blockProperties("rs_portal").strength(-1.0F)
                    .sound(SoundType.GLASS).lightLevel(state -> 11)
                    //? if >=26.1 {
                    .noCollision()
                    //?} else {
                    /*.noCollission()
                    *///?}
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK).noLootTable()));
    // BlockRSWood metadata 0 and 1, Material.wood. Plain blocks: they keep their orientation and cannot be stripped.
    public static final Supplier<Block> BLOOD_WOOD = wood("blood_wood", 4.0F);
    public static final Supplier<Block> MAGIC_WOOD = wood("magic_wood", 4.0F);
    // BlockRSLeaves, Material.leaves.
    public static final Supplier<MagicLeavesBlock> MAGIC_LEAVES = PlatformServices.INSTANCE.registerBlock("magic_leaves",
            () -> new MagicLeavesBlock(RegistryHelpers.blockProperties("magic_leaves")
                    .mapColor(MapColor.PLANT)
                    .strength(1.0F, 6.0F)
                    .randomTicks()
                    .sound(SoundType.GRASS)
                    .noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .pushReaction(PushReaction.DESTROY)
                    .isRedstoneConductor((state, level, pos) -> false)));
    // BlockMagicSapling, a BlockFlower with hardness 1.
    public static final Supplier<MagicSaplingBlock> MAGIC_SAPLING = PlatformServices.INSTANCE.registerBlock("magic_sapling",
            () -> new MagicSaplingBlock(noCollision(RegistryHelpers.blockProperties("magic_sapling"))
                    .mapColor(MapColor.PLANT)
                    .randomTicks()
                    .strength(1.0F, 6.0F)
                    .sound(SoundType.GRASS)
                    .pushReaction(PushReaction.DESTROY)));
    public static final Supplier<Block> MAGIC_PLANKS = wood("magic_planks", 1.0F);

    // Encounter blocks (stage 8). The traps are Material.wood with 1.7.10's default stone step sound; creatures walk
    // through them, and breaking one drops it with its catch from the block entity instead of a loot table.
    public static final Supplier<BoxTrapBlock> BOX_TRAP = boxTrap("box_trap", false);
    public static final Supplier<BoxTrapBlock> ADMIN_BOX_TRAP = boxTrap("admin_box_trap", true);
    // A monster spawner (Material.rock, metal step sound) that drops only experience.
    public static final Supplier<SingleMobSpawnerBlock> SINGLE_MOB_SPAWNER = PlatformServices.INSTANCE.registerBlock(
            "single_mob_spawner", () -> new SingleMobSpawnerBlock(RegistryHelpers.blockProperties("single_mob_spawner")
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .sound(SoundType.METAL)
                    .strength(5.0F, 15.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .noLootTable()));
    // BlockGeneral, Material.rock: a pickaxe harvests them.
    public static final Supplier<BrazierBlock> BRAZIER = PlatformServices.INSTANCE.registerBlock("brazier",
            () -> new BrazierBlock(decoration("brazier")));
    public static final Supplier<TrophyBlock> TROPHY = PlatformServices.INSTANCE.registerBlock("trophy",
            () -> new TrophyBlock(decoration("trophy")));

    private ModBlocks() {
    }

    /** Loads this class, which registers its blocks. */
    public static void register() {
    }

    private static Supplier<BoxTrapBlock> boxTrap(String path, boolean admin) {
        return PlatformServices.INSTANCE.registerBlock(path, () -> new BoxTrapBlock(RegistryHelpers.blockProperties(path)
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .sound(SoundType.STONE)
                .strength(1.0F, 3.0F)
                .noOcclusion()
                .noLootTable(), admin));
    }

    private static BlockBehaviour.Properties decoration(String path) {
        return RegistryHelpers.blockProperties(path)
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .sound(SoundType.STONE)
                .strength(1.0F, 3.0F)
                .requiresCorrectToolForDrops()
                .noOcclusion();
    }

    private static Supplier<Block> ore(String path, float hardness, float resistance) {
        return PlatformServices.INSTANCE.registerBlock(path, () -> new Block(oreProperties(path, hardness, resistance)));
    }

    private static BlockBehaviour.Properties oreProperties(String path, float hardness, float resistance) {
        return RegistryHelpers.blockProperties(path)
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .sound(SoundType.STONE)
                .strength(hardness, resistance)
                .requiresCorrectToolForDrops();
    }

    private static Supplier<Block> wood(String path, float hardness) {
        return PlatformServices.INSTANCE.registerBlock(path, () -> new Block(RegistryHelpers.blockProperties(path)
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .sound(SoundType.WOOD)
                .strength(hardness, 6.0F)));
    }

    private static BlockBehaviour.Properties noCollision(BlockBehaviour.Properties properties) {
        //? if >=1.21.2 {
        return properties.noCollision();
        //?} else {
        /*return properties.noCollission();
        *///?}
    }

    private static Supplier<Block> storageBlock(String path, float hardness, float resistance) {
        return PlatformServices.INSTANCE.registerBlock(path, () -> new Block(RegistryHelpers.blockProperties(path)
                .mapColor(MapColor.METAL)
                .sound(SoundType.METAL)
                .strength(hardness, resistance)
                .requiresCorrectToolForDrops()));
    }
}
