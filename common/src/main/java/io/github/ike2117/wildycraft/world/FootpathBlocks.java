package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What footpaths, their bridges and the marks at their forks are made of in each land. All of it is there already in some way: earth, stone and wood of that land. */
enum FootpathBlocks {
    HEARTLAND(mix(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.COARSE_DIRT), mix(Blocks.COARSE_DIRT, Blocks.DIRT_PATH, Blocks.COARSE_DIRT), Blocks.DIRT,
            mix(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE), () -> Blocks.OAK_SLAB, () -> Blocks.OAK_FENCE, () -> Blocks.OAK_LOG,
            Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_WALL, true),
    KANDARIN(mix(Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.GRAVEL, Blocks.COARSE_DIRT), mix(Blocks.COARSE_DIRT, Blocks.GRAVEL), Blocks.DIRT,
            mix(Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.COBBLESTONE), GielinorWood.MAPLE, Blocks.COBBLESTONE, Blocks.COBBLESTONE_WALL, true),
    DESERT(mix(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.SMOOTH_SANDSTONE), mix(Blocks.SMOOTH_SANDSTONE, Blocks.DIRT_PATH), Blocks.SANDSTONE,
            mix(Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE), GielinorWood.PALM, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_WALL, false),
    SAVANNAH(mix(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.PACKED_MUD), mix(Blocks.COARSE_DIRT, Blocks.DIRT_PATH), Blocks.DIRT,
            mix(Blocks.TERRACOTTA, Blocks.GRANITE), () -> Blocks.ACACIA_SLAB, () -> Blocks.ACACIA_FENCE, () -> Blocks.ACACIA_LOG,
            Blocks.TERRACOTTA, Blocks.GRANITE_WALL, true),
    HAUNTED(mix(Blocks.COARSE_DIRT, Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT), mix(Blocks.PODZOL, Blocks.COARSE_DIRT), Blocks.DIRT,
            mix(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLED_DEEPSLATE), () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_FENCE, () -> Blocks.DARK_OAK_LOG,
            Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE_WALL, true),
    BOG(mix(Blocks.PACKED_MUD, Blocks.COARSE_DIRT, Blocks.PACKED_MUD), mix(Blocks.COARSE_DIRT, Blocks.MUD, Blocks.MUD), Blocks.MUD,
            mix(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLED_DEEPSLATE), () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_FENCE, () -> Blocks.DARK_OAK_LOG,
            Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_WALL, true),
    NORTH(mix(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.GRAVEL), mix(Blocks.COARSE_DIRT, Blocks.GRAVEL), Blocks.DIRT,
            mix(Blocks.ANDESITE, Blocks.COBBLESTONE), () -> Blocks.SPRUCE_SLAB, () -> Blocks.SPRUCE_FENCE, () -> Blocks.SPRUCE_LOG,
            Blocks.ANDESITE, Blocks.COBBLESTONE_WALL, false),
    ELVEN(mix(Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.MOSS_BLOCK), mix(Blocks.MOSS_BLOCK, Blocks.PODZOL), Blocks.DIRT,
            mix(Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE), () -> Blocks.DARK_OAK_SLAB, () -> Blocks.DARK_OAK_FENCE, () -> Blocks.DARK_OAK_LOG,
            Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_WALL, false),
    WILD(mix(Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.COARSE_DIRT), mix(Blocks.COARSE_DIRT, Blocks.TUFF), Blocks.BLACKSTONE,
            mix(Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT), GielinorWood.CHARRED, Blocks.BLACKSTONE, Blocks.BLACKSTONE_WALL, false);

    private final Block[] middle;
    private final Block[] edge;
    private final Block below;
    private final Block[] stones;
    private final Supplier<Block> slab;
    private final Supplier<Block> fence;
    private final Supplier<Block> log;
    private final Block foot;
    private final Block wall;
    private final boolean isLit;

    FootpathBlocks(Block[] middle, Block[] edge, Block below, Block[] stones, GielinorWood wood, Block foot, Block wall, boolean isLit) {
        this(middle, edge, below, stones, wood.slab, wood.fence, wood.log, foot, wall, isLit);
    }

    /**
     * @param below  what fills hollows under it
     * @param stones what lies in a brook
     * @param foot   the lowest stone of the mark at a fork
     * @param wall   what stands on that
     * @param isLit  whether the mark is a post with a lantern. Otherwise it is a cairn
     */
    FootpathBlocks(Block[] middle, Block[] edge, Block below, Block[] stones, Supplier<Block> slab, Supplier<Block> fence, Supplier<Block> log, Block foot,
            Block wall, boolean isLit) {
        this.middle = middle;
        this.edge = edge;
        this.below = below;
        this.stones = stones;
        this.slab = slab;
        this.fence = fence;
        this.log = log;
        this.foot = foot;
        this.wall = wall;
        this.isLit = isLit;
    }

    /** Each about as often as it is in the list. */
    private static Block[] mix(Block... blocks) {
        return blocks;
    }

    static FootpathBlocks of(GielinorBiome biome) {
        return switch (biome) {
            case KANDARIN_WOODLANDS -> KANDARIN;
            case WILDERNESS, WILDERNESS_VOLCANIC -> WILD;
            case MORYTANIA_SWAMP -> BOG;
            case MORYTANIA_FOREST -> HAUNTED;
            case KHARIDIAN_DESERT, KHARIDIAN_OASIS -> DESERT;
            case FREMENNIK_ICELANDS, FREMENNIK_PEAKS, TROLL_COUNTRY -> NORTH;
            case TIRANNWN_FOREST -> ELVEN;
            case VARLAMORE_SAVANNAH -> SAVANNAH;
            default -> HEARTLAND;
        };
    }

    /** From 0 to 1, and always the same for a column. Several numbers of it have nothing to do with each other. */
    static double luck(int x, int z, int salt) {
        return (LandCells.hash(salt * 0x5851F42D4C957F2DL, x, z) >>> 11) * 0x1.0p-53;
    }

    private static Block pick(Block[] blocks, int x, int z) {
        // In clumps of a few blocks, or it would look like static.
        double luck = 0.55 * luck(Math.floorDiv(x + z / 3, 2), Math.floorDiv(z, 2), 21) + 0.45 * luck(x, z, 22);
        return blocks[Math.min(blocks.length - 1, (int) (luck * blocks.length))];
    }

    Block surface(int x, int z, boolean isEdge) {
        return pick(isEdge ? edge : middle, x, z);
    }

    Block stone(int x, int z) {
        return pick(stones, x, z);
    }

    Block below() {
        return below;
    }

    Block slab() {
        return slab.get();
    }

    Block fence() {
        return fence.get();
    }

    Block log() {
        return log.get();
    }

    Block foot() {
        return foot;
    }

    Block wall() {
        return wall;
    }

    /** What lies around the foot of a mark. */
    Block pebble() {
        return switch (this) {
            case DESERT -> Blocks.SANDSTONE_SLAB;
            case SAVANNAH -> Blocks.GRANITE_SLAB;
            case NORTH -> Blocks.ANDESITE_SLAB;
            case HAUNTED -> Blocks.COBBLED_DEEPSLATE_SLAB;
            case WILD -> Blocks.BLACKSTONE_SLAB;
            case KANDARIN -> Blocks.COBBLESTONE_SLAB;
            default -> Blocks.MOSSY_COBBLESTONE_SLAB;
        };
    }

    boolean isLit() {
        return isLit;
    }
}
