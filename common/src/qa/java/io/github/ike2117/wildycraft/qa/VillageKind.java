package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

/** What the villages of one land should be like. Written down here once more, so that a mistake in the mod's own list shows. Server-safe. */
enum VillageKind {
    MISTHALIN("misthalin_village", GielinorBiome.MISTHALIN_PLAINS, BuiltinStructures.VILLAGE_PLAINS, "minecraft:plains",
            new Shrine("church", new BlockPos(0, 2, -10), 7),
            Map.of("houses/church", new BlockPos(-11, 0, -13), "houses/granary", new BlockPos(-6, 0, -8), "houses/forge", new BlockPos(-7, 0, -6),
                    "houses/merchant", new BlockPos(-7, 0, -6), "houses/low_cottage", new BlockPos(-5, 0, -5), "town_centers/market_square", new BlockPos(-9, 0, -9)),
            new Lanes(List.of(Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT), List.of(Blocks.DIRT, Blocks.GRASS_BLOCK), Blocks.COBBLESTONE,
                    Blocks.COBBLESTONE_STAIRS, () -> Blocks.OAK_PLANKS)),
    KHARIDIAN("kharidian_village", GielinorBiome.KHARIDIAN_DESERT, BuiltinStructures.VILLAGE_DESERT, "minecraft:desert",
            new Shrine("sanctuary", new BlockPos(0, 2, -9), 5),
            Map.of("houses/sanctuary", new BlockPos(-10, 0, -11), "houses/smithy", new BlockPos(-7, 0, -6), "houses/spice_store", new BlockPos(-6, 0, -7),
                    "houses/mason", new BlockPos(-7, 0, -7), "houses/low_house", new BlockPos(-5, 0, -5), "town_centers/market_square", new BlockPos(-9, 0, -9)),
            new Lanes(List.of(Blocks.DIRT_PATH, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE), List.of(Blocks.SAND), Blocks.SANDSTONE,
                    Blocks.SMOOTH_SANDSTONE_STAIRS, () -> GielinorWood.PALM.planks.get()));

    /** How many kinds of houses there are in each. */
    static final int HOUSES = 8;
    private static final BlockPos CORNER = new BlockPos(-6, 0, -6);

    /**
     * The house with the altar.
     *
     * @param altar its place in the house's plan
     * @param door the Z of the plan where one comes in
     */
    record Shrine(String name, BlockPos altar, int door) {
        String piece() {
            return "houses/" + name;
        }
    }

    /** What lanes are drawn with, what else lies there, what they are raised with, the stairs on that, and the boards over water. */
    record Lanes(List<Block> track, List<Block> land, Block stone, Block stairs, Supplier<Block> boards) {
        boolean isGround(Block block) {
            return track.contains(block) || land.contains(block) || block == boards.get();
        }
    }

    /** The name of its structure, the folder of its templates, and how its loot tables begin. */
    final String id;
    final GielinorBiome land;
    /** Vanilla's, to compare it with, and what its villagers wear. */
    final ResourceKey<Structure> vanilla;
    final String villagers;
    final Shrine shrine;
    final Lanes lanes;
    private final Map<String, BlockPos> corners;

    VillageKind(String id, GielinorBiome land, ResourceKey<Structure> vanilla, String villagers, Shrine shrine, Map<String, BlockPos> corners, Lanes lanes) {
        this.id = id;
        this.land = land;
        this.vanilla = vanilla;
        this.villagers = villagers;
        this.shrine = shrine;
        this.corners = corners;
        this.lanes = lanes;
    }

    /** The lowest corner of a house's plan: that of HOUSES_BY_NAME in tools/gielinor/misthalin_village.py or desert_village.py. */
    BlockPos corner(String house) {
        return corners.getOrDefault(house, CORNER);
    }
}
