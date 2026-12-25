package io.github.ike2117.wildycraft.world;

import java.util.List;
import java.util.OptionalInt;
import net.minecraft.world.level.biome.Climate;

/** What the map of a world has in store, for those who want to check that the terrain agrees. Positions are in blocks. */
public final class GielinorChart {
    /** The part of an island's radii that is its middle. */
    private static final double MIDDLE = 0.4;

    private final GielinorAtlas atlas;
    private final List<GielinorLayout.Land> islands;

    private GielinorChart(GielinorAtlas atlas) {
        this.atlas = atlas;
        this.islands = atlas.islands();
    }

    /** The map behind Gielinor's terrain. Fails for any other dimension's. */
    public static GielinorChart of(Climate.Sampler sampler) {
        return new GielinorChart(GielinorAtlas.of(sampler));
    }

    /** The number that the whole map follows from. */
    public long seed() {
        return atlas.seed();
    }

    /** The Y of the highest lava in the volcano's crater a position is in, or nothing outside craters. */
    public OptionalInt craterLava(int x, int z) {
        int lava = atlas.craterLava(atlas.warpX(x, z), atlas.warpZ(x, z));
        return lava == GielinorAtlas.NO_LAVA ? OptionalInt.empty() : OptionalInt.of(lava);
    }

    /** How many islands the map has, of any size. */
    public int islands() {
        return islands.size();
    }

    /** Which of the islands a position is in the middle of, or -1. */
    public int island(int x, int z) {
        double wx = atlas.warpX(x, z);
        double wz = atlas.warpZ(x, z);
        for (int i = 0; i < islands.size(); i++) {
            if (islands.get(i).oval().distanceTo(wx, wz) < MIDDLE) {
                return i;
            }
        }
        return -1;
    }
}
