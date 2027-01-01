package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What the villages of one land are finished with by {@link VillageGround}, and what {@link VillageLanes} and {@link GielinorVillageStructure} know their
 * pieces by. It has to match the land's module in tools/gielinor, such as desert_village.py.
 */
enum VillageStyle implements StringRepresentable {
    MISTHALIN("misthalin", "misthalin_village/houses/church", false,
            new Ground(Blocks.COBBLESTONE, Blocks.DIRT),
            new Lane(List.of(Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.COARSE_DIRT), List.of(Blocks.HAY_BLOCK, Blocks.BARREL), () -> Blocks.OAK_PLANKS),
            new Steps(Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.DIRT),
            new Lamp(Blocks.STONE_BRICK_WALL, () -> Blocks.OAK_FENCE, () -> Blocks.OAK_FENCE)),
    /** Sand would fall into any cave below it, so what lies below a building is always stone. */
    KHARIDIAN("kharidian", "/houses/sanctuary", true,
            new Ground(Blocks.SANDSTONE, Blocks.SANDSTONE),
            new Lane(List.of(Blocks.DIRT_PATH, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE),
                    List.of(Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.DECORATED_POT, Blocks.WATER_CAULDRON), () -> GielinorWood.PALM.planks.get()),
            new Steps(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SANDSTONE),
            new Lamp(Blocks.CHISELED_SANDSTONE, () -> Blocks.SANDSTONE_WALL, () -> GielinorWood.PALM.fence.get()));

    /** What fills a hollow below a building's stone, and below its bare earth. */
    record Ground(Block stone, Block earth) {
    }

    /** What lanes are drawn with, what stands beside them but their lamps, and the boards that carry them over water. */
    record Lane(List<Block> track, List<Block> goods, Supplier<Block> boards) {
    }

    /** What a lane is raised with, the stairs on that, and what the track below both turns into. */
    record Steps(Block stone, Block stairs, Block under) {
    }

    /** A lamp's foot, which the pieces have, what stands on that, and the rest of the post with its arm. */
    record Lamp(Block foot, Supplier<Block> shaft, Supplier<Block> fence) {
    }

    static final Codec<VillageStyle> CODEC = StringRepresentable.fromEnum(VillageStyle::values);

    private final String name;
    private final String onlyOnce;
    private final boolean hasCliffs;
    private final Ground ground;
    private final Lane lane;
    private final Steps steps;
    private final Lamp lamp;

    VillageStyle(String name, String onlyOnce, boolean hasCliffs, Ground ground, Lane lane, Steps steps, Lamp lamp) {
        this.name = name;
        this.onlyOnce = onlyOnce;
        this.hasCliffs = hasCliffs;
        this.ground = ground;
        this.lane = lane;
        this.steps = steps;
        this.lamp = lamp;
    }

    /** The house with the altar, of which a village has one at most, by a part of the name that its piece prints. That is all that every version of the game tells. It also has to fit an abandoned one. */
    String onlyOnce() {
        return onlyOnce;
    }

    /**
     * Whether its land has cliffs. Then {@link VillageSlopes} leaves out what does not suit them, and nothing of one lane is left standing on another that the
     * game has set above it. Misthalin's villages are rarely that steep, and stay as they were before this was known.
     */
    boolean hasCliffs() {
        return hasCliffs;
    }

    Ground ground() {
        return ground;
    }

    Lane lane() {
        return lane;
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
