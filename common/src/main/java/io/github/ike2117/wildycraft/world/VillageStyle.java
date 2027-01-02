package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;

/**
 * What the villages of one land are finished with by {@link VillageGround}, and what {@link VillageLanes} and {@link GielinorVillageStructure} know their
 * pieces by. It has to match the land's module in tools/gielinor, such as desert_village.py.
 */
enum VillageStyle implements StringRepresentable {
    MISTHALIN("misthalin", "misthalin_village/houses/church",
            new Ground(() -> Blocks.COBBLESTONE, Blocks.DIRT),
            new Lane(List.of(Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT), List.of(Blocks.HAY_BLOCK, Blocks.BARREL), () -> Blocks.OAK_PLANKS),
            new Steps(Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.DIRT),
            new Lamp(Blocks.STONE_BRICK_WALL, () -> Blocks.OAK_FENCE, () -> Blocks.OAK_FENCE, Lamp.USUAL)),
    /** Sand would fall into any cave below it, so what lies below a building is always stone. */
    KHARIDIAN("kharidian", "/houses/sanctuary",
            new Ground(() -> Blocks.SANDSTONE, Blocks.SANDSTONE),
            new Lane(List.of(Blocks.DIRT_PATH, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE),
                    List.of(Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.DECORATED_POT, Blocks.WATER_CAULDRON), () -> GielinorWood.PALM.planks.get()),
            // As brown as the track. Steps of sandstone look like the sand beside them, so on dunes a lane seemed to be in pieces.
            new Steps(Blocks.MUD_BRICKS, Blocks.MUD_BRICK_STAIRS, Blocks.SANDSTONE),
            new Lamp(Blocks.CHISELED_SANDSTONE, () -> Blocks.SANDSTONE_WALL, () -> GielinorWood.PALM.fence.get(), Lamp.USUAL)),
    /** All of logs, as its houses are: a house on a slope stands on piles, and lanes go up in steps of timber, with no earth between them. */
    FREMENNIK("fremennik", "/houses/stave_shrine",
            new Ground(() -> Blocks.SPRUCE_LOG, Blocks.DIRT),
            new Lane(List.of(Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT), List.of(Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.WATER_CAULDRON),
                    () -> Blocks.SPRUCE_PLANKS),
            new Steps(Blocks.SPRUCE_LOG, Blocks.SPRUCE_STAIRS, Blocks.TUFF),
            new Lamp(Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_FENCE, () -> Blocks.SPRUCE_FENCE, Lamp.USUAL)),
    /** Posts go down a slope as its stilts do, and mud goes on as dirt. Its lamps are tall, as in Canifis. */
    MORYTANIA("morytania", "/houses/chapel",
            new Ground(() -> GielinorWood.WILLOW.log.get(), Blocks.DIRT),
            new Lane(List.of(Blocks.GRAY_CONCRETE_POWDER), List.of(Blocks.BARREL, Blocks.WATER_CAULDRON, Blocks.SANDSTONE_WALL, Blocks.GREEN_TERRACOTTA),
                    () -> GielinorWood.WILLOW.planks.get()),
            new Steps(Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.MUD),
            new Lamp(Blocks.NETHER_BRICK_FENCE, () -> Blocks.NETHER_BRICK_FENCE, () -> Blocks.NETHER_BRICK_FENCE, Lamp.USUAL + 1));

    /** What fills a hollow below a building's stone, and below its bare earth. */
    record Ground(Supplier<Block> stone, Block earth) {
    }

    /** What lanes are drawn with, what stands beside them but their lamps, and the boards that carry them over water. */
    record Lane(List<Block> track, List<Block> goods, Supplier<Block> boards) {
    }

    /** What a lane is raised with, the stairs on that, and what the track below both turns into. */
    record Steps(Block stone, Block stairs, Block under) {
    }

    /** A lamp's foot, which the pieces have, what stands on that, the rest of the post with its arm, and how far above the foot that arm is. */
    record Lamp(Block foot, Supplier<Block> shaft, Supplier<Block> fence, int arm) {
        private static final int USUAL = 3;
    }

    static final Codec<VillageStyle> CODEC = StringRepresentable.fromEnum(VillageStyle::values);

    private final String name;
    private final String onlyOnce;
    private final Ground ground;
    private final Lane lane;
    private final Steps steps;
    private final Lamp lamp;

    VillageStyle(String name, String onlyOnce, Ground ground, Lane lane, Steps steps, Lamp lamp) {
        this.name = name;
        this.onlyOnce = onlyOnce;
        this.ground = ground;
        this.lane = lane;
        this.steps = steps;
        this.lamp = lamp;
    }

    /** The house with the altar, of which a village has one at most, by a part of the name that its piece prints. That is all that every version of the game tells. It also has to fit an abandoned one. */
    String onlyOnce() {
        return onlyOnce;
    }

    Ground ground() {
        return ground;
    }

    Lane lane() {
        return lane;
    }

    /** Whether the track falls where nothing is below it and hardens beside water, so that {@link VillageGround#settle} has to see to it. */
    boolean hasPowderTrack() {
        return lane.track().stream().anyMatch(ConcretePowderBlock.class::isInstance);
    }

    Steps steps() {
        return steps;
    }

    Lamp lamp() {
        return lamp;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
