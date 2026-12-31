package io.github.ike2117.wildycraft.world;

import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Climate;
import org.jetbrains.annotations.Nullable;

/** What the lands of a world have in store, for those who want to check that the terrain agrees. Positions are in blocks. */
public final class GielinorChart {
    private final GielinorLands lands;

    private GielinorChart(GielinorLands lands) {
        this.lands = lands;
    }

    /** The lands behind Gielinor's terrain. Fails for any other dimension's. */
    public static GielinorChart of(Climate.Sampler sampler) {
        return new GielinorChart(GielinorLands.of(sampler));
    }

    /** The number that all the lands' own chances follow from. */
    public long seed() {
        return lands.seed();
    }

    /** Whether the Lum is too wide for a bridge at Lumbridge, so that there is a dock. */
    public boolean isLumWide() {
        return lands.lum().isWide();
    }

    /** The Y of the highest lava in the volcano's crater a position is in, or nothing outside craters. */
    public OptionalInt craterLava(int x, int z) {
        int lava = lands.craterLava(x, z);
        return lava == GielinorLands.NO_LAVA ? OptionalInt.empty() : OptionalInt.of(lava);
    }

    /** The middle of the volcano on whose slopes a position is, or null. */
    public @Nullable BlockPos volcano(int x, int z) {
        GielinorVolcanoes.Cone cone = lands.cone(lands.at(x, z));
        return cone == null || cone.distanceTo(x, z) > cone.radius() ? null : BlockPos.containing(cone.x(), cone.lavaLevel(), cone.z());
    }

    /** The blocks from a position to the lava of the nearest river of it, negative in the lava, and endless if none is near. */
    public double lavaRiver(int x, int z) {
        LavaRivers.Place river = lands.lavaBeside(x, z);
        return river == null ? Double.POSITIVE_INFINITY : river.edge();
    }

    /** By how many blocks a position is inside a Fossil Island, or outside of its shore if negative. */
    public double insideFossilIsland(int x, int z) {
        return lands.at(x, z).get(LandPlace.Measure.ISLAND);
    }

    /** The middle of the closest Fossil Island, or null if there is none within some 1,200 blocks. */
    public @Nullable BlockPos fossilIsland(int x, int z) {
        FossilIslands.Island island = lands.fossilIsland(x, z);
        return island == null ? null : BlockPos.containing(island.x(), 0, island.z());
    }

    /** By how many blocks the steps of Troll Country would raise or lower ground at a height. 0 in all other lands. */
    public double terrace(int x, int z, double height) {
        return 128 * lands.ground().terraces(lands.at(x, z), GielinorClimate.offsetOf(height));
    }

    /** From 0 to 1, how much of a position is the land that {@link GielinorBiomeSource#region} says. Less than 1 only close to other lands. */
    public double share(int x, int z) {
        LandPlace place = lands.at(x, z);
        double most = 0;
        for (GielinorRegion region : GielinorRegion.values()) {
            most = Math.max(most, place.share(region));
        }
        return most;
    }

    /** The biome of the land there with the patches in which lands mix, whether or not it is under water. */
    public GielinorBiome blended(int x, int z) {
        return lands.land(lands.at(x, z), true);
    }
}
