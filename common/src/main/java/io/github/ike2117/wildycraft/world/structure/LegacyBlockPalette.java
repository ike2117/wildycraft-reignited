package io.github.ike2117.wildycraft.world.structure;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Turns the 1.7.10 {@code (block, metadata)} pairs of the Mithion schematic dumps and the procedural Gielinor
 * structures into block states. Names are the upstream Java field names, such as {@code Blocks.stonebrick} or
 * {@code Wildycraft.denseStone}. Upper door halves carry the facing and open bits of the lower half below them in
 * bits 4 to 6 (the schematic converter and the procedural generators fill them in).
 */
public final class LegacyBlockPalette {
    /** {@code Blocks.skull} with a TileEntitySkull set to the wither skeleton type, as FremSeerHouse does. */
    public static final String WITHER_SKULL = "Blocks.skull#wither";

    private static final Block[] WOOL = {Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL, Blocks.MAGENTA_WOOL, Blocks.LIGHT_BLUE_WOOL,
            Blocks.YELLOW_WOOL, Blocks.LIME_WOOL, Blocks.PINK_WOOL, Blocks.GRAY_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.CYAN_WOOL,
            Blocks.PURPLE_WOOL, Blocks.BLUE_WOOL, Blocks.BROWN_WOOL, Blocks.GREEN_WOOL, Blocks.RED_WOOL, Blocks.BLACK_WOOL};
    private static final Block[] CARPET = {Blocks.WHITE_CARPET, Blocks.ORANGE_CARPET, Blocks.MAGENTA_CARPET,
            Blocks.LIGHT_BLUE_CARPET, Blocks.YELLOW_CARPET, Blocks.LIME_CARPET, Blocks.PINK_CARPET, Blocks.GRAY_CARPET,
            Blocks.LIGHT_GRAY_CARPET, Blocks.CYAN_CARPET, Blocks.PURPLE_CARPET, Blocks.BLUE_CARPET, Blocks.BROWN_CARPET,
            Blocks.GREEN_CARPET, Blocks.RED_CARPET, Blocks.BLACK_CARPET};
    private static final Block[] STAINED_GLASS = {Blocks.WHITE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS,
            Blocks.MAGENTA_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS,
            Blocks.PINK_STAINED_GLASS, Blocks.GRAY_STAINED_GLASS, Blocks.LIGHT_GRAY_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS,
            Blocks.PURPLE_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS, Blocks.BROWN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS,
            Blocks.RED_STAINED_GLASS, Blocks.BLACK_STAINED_GLASS};
    private static final Block[] STAINED_PANE = {Blocks.WHITE_STAINED_GLASS_PANE, Blocks.ORANGE_STAINED_GLASS_PANE,
            Blocks.MAGENTA_STAINED_GLASS_PANE, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.YELLOW_STAINED_GLASS_PANE,
            Blocks.LIME_STAINED_GLASS_PANE, Blocks.PINK_STAINED_GLASS_PANE, Blocks.GRAY_STAINED_GLASS_PANE,
            Blocks.LIGHT_GRAY_STAINED_GLASS_PANE, Blocks.CYAN_STAINED_GLASS_PANE, Blocks.PURPLE_STAINED_GLASS_PANE,
            Blocks.BLUE_STAINED_GLASS_PANE, Blocks.BROWN_STAINED_GLASS_PANE, Blocks.GREEN_STAINED_GLASS_PANE,
            Blocks.RED_STAINED_GLASS_PANE, Blocks.BLACK_STAINED_GLASS_PANE};
    private static final Block[] TERRACOTTA = {Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.MAGENTA_TERRACOTTA,
            Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.LIME_TERRACOTTA, Blocks.PINK_TERRACOTTA,
            Blocks.GRAY_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.PURPLE_TERRACOTTA,
            Blocks.BLUE_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.RED_TERRACOTTA,
            Blocks.BLACK_TERRACOTTA};
    private static final Block[] PLANKS = {Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.JUNGLE_PLANKS,
            Blocks.ACACIA_PLANKS, Blocks.DARK_OAK_PLANKS};
    private static final Block[] WOOD_SLAB = {Blocks.OAK_SLAB, Blocks.SPRUCE_SLAB, Blocks.BIRCH_SLAB, Blocks.JUNGLE_SLAB,
            Blocks.ACACIA_SLAB, Blocks.DARK_OAK_SLAB};
    private static final Block[] STONE_SLAB = {Blocks.SMOOTH_STONE_SLAB, Blocks.SANDSTONE_SLAB, Blocks.PETRIFIED_OAK_SLAB,
            Blocks.COBBLESTONE_SLAB, Blocks.BRICK_SLAB, Blocks.STONE_BRICK_SLAB, Blocks.NETHER_BRICK_SLAB, Blocks.QUARTZ_SLAB};
    private static final Block[] LOG = {Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.JUNGLE_LOG};
    private static final Block[] LOG2 = {Blocks.ACACIA_LOG, Blocks.DARK_OAK_LOG, Blocks.ACACIA_LOG, Blocks.DARK_OAK_LOG};
    private static final Block[] LEAVES = {Blocks.OAK_LEAVES, Blocks.SPRUCE_LEAVES, Blocks.BIRCH_LEAVES, Blocks.JUNGLE_LEAVES};
    private static final Block[] STONEBRICK = {Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
            Blocks.CHISELED_STONE_BRICKS};
    private static final Block[] SANDSTONE = {Blocks.SANDSTONE, Blocks.CHISELED_SANDSTONE, Blocks.CUT_SANDSTONE};

    private LegacyBlockPalette() {
    }

    /** The block state of a 1.7.10 block and metadata; throws for a block no Gielinor structure places. */
    public static BlockState resolve(String name, int meta) {
        int low = meta & 15;
        return switch (name) {
            case "Blocks.air" -> Blocks.AIR.defaultBlockState();
            case "Blocks.stone" -> Blocks.STONE.defaultBlockState();
            case "Blocks.grass" -> Blocks.GRASS_BLOCK.defaultBlockState();
            case "Blocks.dirt" -> Blocks.DIRT.defaultBlockState();
            case "Blocks.cobblestone" -> Blocks.COBBLESTONE.defaultBlockState();
            case "Blocks.mossy_cobblestone" -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            case "Blocks.planks" -> PLANKS[low % 6].defaultBlockState();
            case "Blocks.gravel" -> Blocks.GRAVEL.defaultBlockState();
            case "Blocks.sand" -> Blocks.SAND.defaultBlockState();
            case "Blocks.gold_ore" -> Blocks.GOLD_ORE.defaultBlockState();
            case "Blocks.iron_ore" -> Blocks.IRON_ORE.defaultBlockState();
            case "Blocks.coal_ore" -> Blocks.COAL_ORE.defaultBlockState();
            case "Blocks.lapis_ore" -> Blocks.LAPIS_ORE.defaultBlockState();
            case "Blocks.diamond_ore" -> Blocks.DIAMOND_ORE.defaultBlockState();
            case "Blocks.redstone_ore" -> Blocks.REDSTONE_ORE.defaultBlockState();
            case "Blocks.emerald_ore" -> Blocks.EMERALD_ORE.defaultBlockState();
            case "Blocks.quartz_ore" -> Blocks.NETHER_QUARTZ_ORE.defaultBlockState();
            case "Blocks.iron_block" -> Blocks.IRON_BLOCK.defaultBlockState();
            case "Blocks.brick_block" -> Blocks.BRICKS.defaultBlockState();
            case "Blocks.log" -> log(LOG[low & 3], low);
            case "Blocks.log2" -> log(LOG2[low & 3], low);
            case "Blocks.leaves" -> set(LEAVES[low & 3].defaultBlockState(), BlockStateProperties.PERSISTENT, true);
            case "Blocks.sponge" -> Blocks.SPONGE.defaultBlockState();
            case "Blocks.glass" -> Blocks.GLASS.defaultBlockState();
            case "Blocks.glass_pane" -> Blocks.GLASS_PANE.defaultBlockState();
            case "Blocks.stained_glass" -> STAINED_GLASS[low].defaultBlockState();
            case "Blocks.stained_glass_pane" -> STAINED_PANE[low].defaultBlockState();
            // The schematics name the stained clay hardened_clay; the spec keeps their colors.
            case "Blocks.hardened_clay", "Blocks.stained_hardened_clay" -> TERRACOTTA[low].defaultBlockState();
            case "Blocks.wool" -> WOOL[low].defaultBlockState();
            case "Blocks.carpet" -> CARPET[low].defaultBlockState();
            case "Blocks.sandstone" -> SANDSTONE[Math.min(low, 2)].defaultBlockState();
            case "Blocks.stonebrick" -> STONEBRICK[low & 3].defaultBlockState();
            case "Blocks.cobblestone_wall" -> (low == 1 ? Blocks.MOSSY_COBBLESTONE_WALL : Blocks.COBBLESTONE_WALL).defaultBlockState();
            case "Blocks.quartz_block" -> quartz(low);
            case "Blocks.obsidian" -> Blocks.OBSIDIAN.defaultBlockState();
            case "Blocks.netherrack" -> Blocks.NETHERRACK.defaultBlockState();
            case "Blocks.soul_sand" -> Blocks.SOUL_SAND.defaultBlockState();
            case "Blocks.glowstone" -> Blocks.GLOWSTONE.defaultBlockState();
            case "Blocks.nether_brick" -> Blocks.NETHER_BRICKS.defaultBlockState();
            case "Blocks.bookshelf" -> Blocks.BOOKSHELF.defaultBlockState();
            case "Blocks.crafting_table" -> Blocks.CRAFTING_TABLE.defaultBlockState();
            case "Blocks.enchanting_table" -> Blocks.ENCHANTING_TABLE.defaultBlockState();
            case "Blocks.brewing_stand" -> Blocks.BREWING_STAND.defaultBlockState();
            case "Blocks.cauldron" -> Blocks.CAULDRON.defaultBlockState();
            case "Blocks.jukebox" -> Blocks.JUKEBOX.defaultBlockState();
            case "Blocks.flower_pot" -> Blocks.FLOWER_POT.defaultBlockState();
            case "Blocks.redstone_lamp" -> Blocks.REDSTONE_LAMP.defaultBlockState();
            case "Blocks.stone_pressure_plate" -> Blocks.STONE_PRESSURE_PLATE.defaultBlockState();
            case "Blocks.web" -> Blocks.COBWEB.defaultBlockState();
            case "Blocks.iron_bars" -> Blocks.IRON_BARS.defaultBlockState();
            case "Blocks.fence" -> Blocks.OAK_FENCE.defaultBlockState();
            case "Blocks.tnt" -> Blocks.TNT.defaultBlockState();
            case "Blocks.melon_block" -> Blocks.MELON.defaultBlockState();
            case "Blocks.anvil" -> Blocks.ANVIL.defaultBlockState();
            case "Blocks.mob_spawner" -> Blocks.SPAWNER.defaultBlockState();
            case "Blocks.snow" -> Blocks.SNOW_BLOCK.defaultBlockState();
            case "Blocks.snow_layer" -> set(Blocks.SNOW.defaultBlockState(), BlockStateProperties.LAYERS, (low & 7) + 1);
            case "Blocks.hay_block" -> set(Blocks.HAY_BLOCK.defaultBlockState(), BlockStateProperties.AXIS, axis(low >> 2 & 3));
            case "Blocks.farmland" -> set(Blocks.FARMLAND.defaultBlockState(), BlockStateProperties.MOISTURE, low & 7);
            case "Blocks.wheat" -> set(Blocks.WHEAT.defaultBlockState(), BlockStateProperties.AGE_7, low & 7);
            case "Blocks.carrots" -> set(Blocks.CARROTS.defaultBlockState(), BlockStateProperties.AGE_7, low & 7);
            case "Blocks.potatoes" -> set(Blocks.POTATOES.defaultBlockState(), BlockStateProperties.AGE_7, low & 7);
            case "Blocks.tallgrass" -> (low == 2 ? Blocks.FERN : tallGrass()).defaultBlockState();
            case "Blocks.yellow_flower" -> Blocks.DANDELION.defaultBlockState();
            case "Blocks.water" -> set(Blocks.WATER.defaultBlockState(), BlockStateProperties.LEVEL, low);
            case "Blocks.lava" -> set(Blocks.LAVA.defaultBlockState(), BlockStateProperties.LEVEL, low);
            case "Blocks.fire" -> set(Blocks.FIRE.defaultBlockState(), BlockStateProperties.AGE_15, low);
            case "Blocks.redstone_wire" -> set(Blocks.REDSTONE_WIRE.defaultBlockState(), BlockStateProperties.POWER, low);
            case "Blocks.oak_stairs" -> stairs(Blocks.OAK_STAIRS, low);
            case "Blocks.spruce_stairs" -> stairs(Blocks.SPRUCE_STAIRS, low);
            case "Blocks.birch_stairs" -> stairs(Blocks.BIRCH_STAIRS, low);
            case "Blocks.jungle_stairs" -> stairs(Blocks.JUNGLE_STAIRS, low);
            case "Blocks.dark_oak_stairs" -> stairs(Blocks.DARK_OAK_STAIRS, low);
            case "Blocks.stone_stairs" -> stairs(Blocks.COBBLESTONE_STAIRS, low);
            case "Blocks.stone_brick_stairs" -> stairs(Blocks.STONE_BRICK_STAIRS, low);
            case "Blocks.sandstone_stairs" -> stairs(Blocks.SANDSTONE_STAIRS, low);
            case "Blocks.quartz_stairs" -> stairs(Blocks.QUARTZ_STAIRS, low);
            case "Blocks.nether_brick_stairs" -> stairs(Blocks.NETHER_BRICK_STAIRS, low);
            case "Blocks.stone_slab" -> slab(STONE_SLAB[low & 7], (low & 8) != 0 ? SlabType.TOP : SlabType.BOTTOM);
            case "Blocks.double_stone_slab" -> slab(STONE_SLAB[low & 7], SlabType.DOUBLE);
            case "Blocks.wooden_slab" -> slab(WOOD_SLAB[(low & 7) % 6], (low & 8) != 0 ? SlabType.TOP : SlabType.BOTTOM);
            case "Blocks.double_wooden_slab" -> slab(WOOD_SLAB[(low & 7) % 6], SlabType.DOUBLE);
            case "Blocks.wooden_door" -> door(Blocks.OAK_DOOR, meta);
            case "Blocks.iron_door" -> door(Blocks.IRON_DOOR, meta);
            case "Blocks.chest" -> facing(Blocks.CHEST, horizontal(low));
            case "Blocks.trapped_chest" -> facing(Blocks.TRAPPED_CHEST, horizontal(low));
            case "Blocks.ender_chest" -> facing(Blocks.ENDER_CHEST, horizontal(low));
            case "Blocks.furnace" -> facing(Blocks.FURNACE, horizontal(low));
            case "Blocks.ladder" -> facing(Blocks.LADDER, horizontal(low));
            case "Blocks.dispenser" -> facing(Blocks.DISPENSER, Direction.from3DDataValue((low & 7) % 6));
            case "Blocks.torch" -> torch(Blocks.TORCH, Blocks.WALL_TORCH, low, true);
            case "Blocks.redstone_torch" -> torch(Blocks.REDSTONE_TORCH, Blocks.REDSTONE_WALL_TORCH, low, true);
            case "Blocks.unlit_redstone_torch" -> torch(Blocks.REDSTONE_TORCH, Blocks.REDSTONE_WALL_TORCH, low, false);
            case "Blocks.stone_button" -> button(low);
            case "Blocks.lever" -> lever(low);
            case "Blocks.fence_gate" -> set(facing(Blocks.OAK_FENCE_GATE, swne(low)), BlockStateProperties.OPEN, (low & 4) != 0);
            case "Blocks.pumpkin" -> facing(Blocks.CARVED_PUMPKIN, swne(low));
            case "Blocks.lit_pumpkin" -> facing(Blocks.JACK_O_LANTERN, swne(low));
            case "Blocks.bed" -> set(facing(Blocks.RED_BED, swne(low)), BlockStateProperties.BED_PART,
                    (low & 8) != 0 ? BedPart.HEAD : BedPart.FOOT);
            case "Blocks.skull" -> skull(Blocks.SKELETON_SKULL, Blocks.SKELETON_WALL_SKULL, low);
            case WITHER_SKULL -> skull(Blocks.WITHER_SKELETON_SKULL, Blocks.WITHER_SKELETON_WALL_SKULL, low);
            case "Blocks.sticky_piston", "Blocks.piston" -> set(facing(name.equals("Blocks.piston") ? Blocks.PISTON : Blocks.STICKY_PISTON,
                    Direction.from3DDataValue((low & 7) % 6)), BlockStateProperties.EXTENDED, (low & 8) != 0);
            // The Mithion converter names the piston head piston_extension; bit 8 marks a sticky head.
            case "Blocks.piston_extension", "Blocks.piston_head" -> set(facing(Blocks.PISTON_HEAD,
                    Direction.from3DDataValue((low & 7) % 6)), BlockStateProperties.PISTON_TYPE,
                    (low & 8) != 0 ? PistonType.STICKY : PistonType.DEFAULT);
            case "Blocks.tripwire_hook" -> set(set(facing(Blocks.TRIPWIRE_HOOK, swne(low)), BlockStateProperties.ATTACHED,
                    (low & 4) != 0), BlockStateProperties.POWERED, (low & 8) != 0);
            case "Blocks.tripwire" -> set(set(set(Blocks.TRIPWIRE.defaultBlockState(), BlockStateProperties.ATTACHED, (low & 4) != 0),
                    BlockStateProperties.POWERED, (low & 1) != 0), BlockStateProperties.DISARMED, (low & 8) != 0);
            case "Wildycraft.denseStone" -> ModBlocks.DENSE_STONE.get().defaultBlockState();
            case "Wildycraft.rsDirt" -> ModBlocks.GIELINOR_SOIL.get().defaultBlockState();
            case "Wildycraft.rsSand" -> ModBlocks.GIELINOR_SAND.get().defaultBlockState();
            case "Wildycraft.rsAsh" -> ModBlocks.ASH.get().defaultBlockState();
            case "Wildycraft.rsLavastone" -> ModBlocks.BASALT.get().defaultBlockState();
            case "Wildycraft.taintedEarth" -> ModBlocks.TAINTED_EARTH.get().defaultBlockState();
            case "Wildycraft.mithrilOre" -> ModBlocks.MITHRIL_ORE.get().defaultBlockState();
            case "Wildycraft.addyOre" -> ModBlocks.ADAMANTITE_ORE.get().defaultBlockState();
            case "Wildycraft.runeOre" -> ModBlocks.RUNITE_ORE.get().defaultBlockState();
            case "Wildycraft.oreblock" -> ModBlocks.HALLOWEEN_CANDY_BOX.get().defaultBlockState();
            case "Wildycraft.brazier" -> ModBlocks.BRAZIER.get().defaultBlockState();
            default -> throw new IllegalArgumentException("no Gielinor structure block " + name + ":" + meta);
        };
    }

    private static Block tallGrass() {
        //? if >=1.21 {
        return Blocks.SHORT_GRASS;
        //?} else {
        /*return Blocks.GRASS;
        *///?}
    }

    private static <T extends Comparable<T>> BlockState set(BlockState state, Property<T> property, T value) {
        return state.hasProperty(property) ? state.setValue(property, value) : state;
    }

    private static BlockState facing(Block block, Direction facing) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && facing.getAxis().isHorizontal()) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        return set(state, BlockStateProperties.FACING, facing);
    }

    private static Direction.Axis axis(int bits) {
        return bits == 1 ? Direction.Axis.X : bits == 2 ? Direction.Axis.Z : Direction.Axis.Y;
    }

    private static BlockState log(Block block, int meta) {
        return set(block.defaultBlockState(), BlockStateProperties.AXIS, axis(meta >> 2 & 3));
    }

    private static BlockState quartz(int meta) {
        return switch (meta) {
            case 1 -> Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
            case 2 -> Blocks.QUARTZ_PILLAR.defaultBlockState();
            case 3 -> Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
            case 4 -> Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            default -> Blocks.QUARTZ_BLOCK.defaultBlockState();
        };
    }

    /** Chests, furnaces, ladders: 2 north, 3 south, 4 west, 5 east. */
    static Direction horizontal(int meta) {
        return switch (meta & 7) {
            case 3 -> Direction.SOUTH;
            case 4 -> Direction.WEST;
            case 5 -> Direction.EAST;
            default -> Direction.NORTH;
        };
    }

    /** Beds, fence gates, pumpkins, tripwire hooks: 0 south, 1 west, 2 north, 3 east. */
    private static Direction swne(int meta) {
        return Direction.from2DDataValue(meta & 3);
    }

    private static BlockState stairs(Block block, int meta) {
        Direction facing = switch (meta & 3) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.WEST;
            case 2 -> Direction.SOUTH;
            default -> Direction.NORTH;
        };
        return facing(block, facing).setValue(BlockStateProperties.HALF, (meta & 4) != 0 ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, SlabType type) {
        return block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, type);
    }

    private static BlockState door(Block block, int meta) {
        BlockState state = block.defaultBlockState();
        boolean upper = (meta & 8) != 0;
        int lower = upper ? meta >> 4 & 7 : meta & 7;
        Direction facing = switch (lower & 3) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            default -> Direction.NORTH;
        };
        state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.OPEN, (lower & 4) != 0)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
        if (upper) {
            state = state.setValue(BlockStateProperties.DOOR_HINGE, (meta & 1) != 0 ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT)
                    .setValue(BlockStateProperties.POWERED, (meta & 2) != 0);
        }
        return state;
    }

    /** Torches: 1 east, 2 west, 3 south, 4 north (attached to the opposite wall); anything else stands on the floor. */
    private static BlockState torch(Block floor, Block wall, int meta, boolean lit) {
        Direction facing = switch (meta & 7) {
            case 1 -> Direction.EAST;
            case 2 -> Direction.WEST;
            case 3 -> Direction.SOUTH;
            case 4 -> Direction.NORTH;
            default -> null;
        };
        BlockState state = facing == null ? floor.defaultBlockState() : facing(wall, facing);
        return set(state, BlockStateProperties.LIT, lit);
    }

    private static BlockState button(int meta) {
        BlockState state = torchFacing(Blocks.STONE_BUTTON, meta & 7, AttachFace.FLOOR);
        return set(state, BlockStateProperties.POWERED, (meta & 8) != 0);
    }

    /** Levers: 1-4 walls as torches, 5/6 floor, 0/7 ceiling; bit 8 powered. */
    private static BlockState lever(int meta) {
        int kind = meta & 7;
        BlockState state;
        if (kind == 5 || kind == 6) {
            state = Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, kind == 5 ? Direction.NORTH : Direction.EAST);
        } else if (kind == 0 || kind == 7) {
            state = Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.CEILING)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, kind == 7 ? Direction.NORTH : Direction.EAST);
        } else {
            state = torchFacing(Blocks.LEVER, kind, AttachFace.WALL);
        }
        return state.setValue(BlockStateProperties.POWERED, (meta & 8) != 0);
    }

    private static BlockState torchFacing(Block block, int kind, AttachFace fallback) {
        BlockState state = block.defaultBlockState();
        Direction facing = switch (kind) {
            case 1 -> Direction.EAST;
            case 2 -> Direction.WEST;
            case 3 -> Direction.SOUTH;
            case 4 -> Direction.NORTH;
            default -> null;
        };
        if (facing == null) return state.setValue(BlockStateProperties.ATTACH_FACE, fallback);
        return state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    /** Skulls: 1 on the floor (TileEntitySkull rotation 0), 2-5 on a wall facing north, south, west, east. */
    private static BlockState skull(Block floor, Block wall, int meta) {
        int kind = meta & 7;
        if (kind < 2 || kind > 5) return floor.defaultBlockState();
        return facing(wall, horizontal(kind));
    }
}
