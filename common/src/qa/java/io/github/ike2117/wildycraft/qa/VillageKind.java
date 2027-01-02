package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

/** What the villages of one land should be like. Written down here once more, so that a mistake in the mod's own list shows. Server-safe. */
enum VillageKind {
    MISTHALIN("misthalin_village", GielinorBiome.MISTHALIN_PLAINS, BuiltinStructures.VILLAGE_PLAINS, "minecraft:plains",
            new Shrine("church", new BlockPos(0, 2, -10), 7, 0),
            Map.of("houses/church", new BlockPos(-11, 0, -13), "houses/granary", new BlockPos(-6, 0, -8), "houses/forge", new BlockPos(-7, 0, -6),
                    "houses/merchant", new BlockPos(-7, 0, -6), "houses/low_cottage", new BlockPos(-5, 0, -5), "town_centers/market_square", new BlockPos(-9, 0, -9)),
            new Lanes(List.of(Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT), List.of(Blocks.DIRT, Blocks.GRASS_BLOCK), Blocks.COBBLESTONE,
                    Blocks.COBBLESTONE_STAIRS, () -> Blocks.OAK_PLANKS, List.of(Blocks.HAY_BLOCK, Blocks.BARREL)),
            new Lamp(Blocks.STONE_BRICK_WALL, Blocks.OAK_FENCE), List.of()),
    KHARIDIAN("kharidian_village", GielinorBiome.KHARIDIAN_DESERT, BuiltinStructures.VILLAGE_DESERT, "minecraft:desert",
            new Shrine("sanctuary", new BlockPos(0, 2, -9), 5, 0),
            Map.of("houses/sanctuary", new BlockPos(-10, 0, -11), "houses/smithy", new BlockPos(-7, 0, -6), "houses/spice_store", new BlockPos(-6, 0, -7),
                    "houses/mason", new BlockPos(-7, 0, -7), "houses/low_house", new BlockPos(-5, 0, -5), "town_centers/market_square", new BlockPos(-9, 0, -9)),
            new Lanes(List.of(Blocks.DIRT_PATH, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE), List.of(Blocks.SAND), Blocks.MUD_BRICKS,
                    Blocks.MUD_BRICK_STAIRS, () -> GielinorWood.PALM.planks.get(),
                    List.of(Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.DECORATED_POT, Blocks.WATER_CAULDRON)),
            new Lamp(Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE_WALL), List.of(GielinorBiome.KHARIDIAN_DESERT, GielinorBiome.KHARIDIAN_OASIS)),
    FREMENNIK("fremennik_village", GielinorBiome.FREMENNIK_ICELANDS, BuiltinStructures.VILLAGE_SNOWY, "minecraft:snow",
            new Shrine("stave_shrine", new BlockPos(0, 2, -9), 7, 0),
            Map.of("houses/stave_shrine", new BlockPos(-9, 0, -11), "houses/smithy", new BlockPos(-7, 0, -6), "houses/smokehouse", new BlockPos(-7, 0, -7),
                    "houses/furrier", new BlockPos(-7, 0, -6), "houses/turf_hut", new BlockPos(-5, 0, -5), "town_centers/market_square", new BlockPos(-9, 0, -9)),
            new Lanes(List.of(Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT),
                    List.of(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.ICE),
                    Blocks.SPRUCE_LOG, Blocks.SPRUCE_STAIRS, () -> Blocks.SPRUCE_PLANKS,
                    List.of(Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.WATER_CAULDRON)),
            new Lamp(Blocks.SPRUCE_LOG, Blocks.SPRUCE_FENCE), List.of(GielinorBiome.FREMENNIK_ICELANDS, GielinorBiome.FREMENNIK_PEAKS)),
    MORYTANIA("morytania_village", GielinorBiome.MORYTANIA_FOREST, BuiltinStructures.VILLAGE_TAIGA, "minecraft:swamp",
            new Shrine("chapel", new BlockPos(0, 5, -8), 5, 3),
            Map.of("houses/chapel", new BlockPos(-9, 0, -11), "houses/tavern", new BlockPos(-11, 0, -7), "houses/butcher", new BlockPos(-7, 0, -9),
                    "houses/counting_house", new BlockPos(-7, 0, -7), "houses/haberdasher", new BlockPos(-7, 0, -6), "houses/smithy", new BlockPos(-7, 0, -7),
                    "houses/general_store", new BlockPos(-8, 0, -6), "houses/stilt_cottage", new BlockPos(-5, 0, -5), "town_centers/market_square", new BlockPos(-9, 0, -9)),
            new Lanes(List.of(Blocks.GRAY_CONCRETE_POWDER), List.of(Blocks.MUD, Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.COARSE_DIRT), Blocks.COBBLED_DEEPSLATE,
                    Blocks.COBBLED_DEEPSLATE_STAIRS, () -> GielinorWood.WILLOW.planks.get(),
                    List.of(Blocks.BARREL, Blocks.WATER_CAULDRON, Blocks.SANDSTONE_WALL, Blocks.GREEN_TERRACOTTA)),
            new Lamp(Blocks.NETHER_BRICK_FENCE, Blocks.NETHER_BRICK_FENCE), List.of());

    /** How many kinds of houses there are in each. */
    static final int HOUSES = 8;
    private static final BlockPos CORNER = new BlockPos(-6, 0, -6);

    /**
     * The house with the altar.
     *
     * @param altar its place in the house's plan
     * @param door the Z of the plan where one comes in
     * @param steps how many steps lead down from there, each one farther out
     */
    record Shrine(String name, BlockPos altar, int door, int steps) {
        String piece() {
            return "houses/" + name;
        }
    }

    /** What lanes are drawn with, what else lies there, what they are raised with, the stairs on that, the boards over water, and what stands beside them but their lamps. */
    record Lanes(List<Block> track, List<Block> land, Block stone, Block stairs, Supplier<Block> boards, List<Block> goods) {
        /** Whether that is what a lane lies on. Bare rock is in every land, where a gap in the track is filled. */
        boolean isGround(BlockState state) {
            Block block = state.getBlock();
            return track.contains(block) || land.contains(block) || block == boards.get() || state.is(BlockTags.BASE_STONE_OVERWORLD);
        }
    }

    /** What a lamp beside a lane stands on, and its post, which stays in an abandoned village. */
    record Lamp(Block foot, Block post) {
    }

    /** The name of its structure, the folder of its templates, and how its loot tables begin. */
    final String id;
    final GielinorBiome land;
    /** Vanilla's, to compare it with, and what its villagers wear. */
    final ResourceKey<Structure> vanilla;
    final String villagers;
    final Shrine shrine;
    final Lanes lanes;
    final Lamp lamp;
    /** Where the zombies of its abandoned villages wear the clothes of its land. Empty if none of its villages are abandoned. */
    private final List<GielinorBiome> abandoned;
    private final Map<String, BlockPos> corners;

    VillageKind(String id, GielinorBiome land, ResourceKey<Structure> vanilla, String villagers, Shrine shrine, Map<String, BlockPos> corners, Lanes lanes,
            Lamp lamp, List<GielinorBiome> abandoned) {
        this.id = id;
        this.land = land;
        this.vanilla = vanilla;
        this.villagers = villagers;
        this.shrine = shrine;
        this.corners = corners;
        this.lanes = lanes;
        this.lamp = lamp;
        this.abandoned = abandoned;
    }

    /** The lowest corner of a house's plan: that of HOUSES_BY_NAME in tools/gielinor/misthalin_village.py and in the modules of the other lands beside it. */
    BlockPos corner(String house) {
        return corners.getOrDefault(house, CORNER);
    }

    /** Whether some of its villages are abandoned, as a few of vanilla's are. */
    boolean canBeAbandoned() {
        return !abandoned.isEmpty();
    }

    boolean isInLand(Holder<Biome> biome) {
        return abandoned.stream().anyMatch(each -> biome.is(each.key()));
    }
}
