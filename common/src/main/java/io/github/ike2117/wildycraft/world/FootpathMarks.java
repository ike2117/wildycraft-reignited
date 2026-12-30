package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.Footpaths.Stretch;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/** What stands beside a footpath: a post with a lantern or a cairn where a way goes off, and poles along the boards through a bog, whose mist hides the way. */
final class FootpathMarks {
    /** From the middle of the path to a mark, on the side that the way does not go to. */
    private static final double ASIDE = 3.4;
    /** No part of a mark is closer to the middle of any path. */
    private static final double CLEAR = 2.3;
    /** One in so many forks in the Wilderness has a mark. */
    private static final double RARE = 1 / 3.0;
    private static final int POLES = 12;
    private static final double POLE_ASIDE = 2.4;
    private static final int[][] AROUND = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private FootpathMarks() {
    }

    static void place(FootpathChunk chunk, GielinorLands lands, NearbyStructures structures, List<Stretch> stretches) {
        for (Stretch stretch : stretches) {
            if (stretch.line().isFork() && stretch.first() == 0) {
                fork(chunk, lands, structures, stretches, stretch.line());
            }
            poles(chunk, lands, stretch);
        }
    }

    private static void fork(FootpathChunk chunk, GielinorLands lands, NearbyStructures structures, List<Stretch> stretches, FootpathLine line) {
        double[] heading = line.heading(1);
        int x = Mth.floor(line.xs()[0] - ASIDE * heading[0]);
        int z = Mth.floor(line.zs()[0] - ASIDE * heading[1]);
        GielinorBiome biome = lands.land(lands.at(x, z), true);
        FootpathBlocks blocks = FootpathBlocks.of(biome);
        if (blocks == FootpathBlocks.WILD && FootpathBlocks.luck(x, z, 51) > RARE) {
            return;
        }
        if (isFree(chunk, structures, stretches, x, z)) {
            int y = chunk.top(x, z);
            chunk.clear(x, y, z, 4);
            chunk.put(x, y + 1, z, blocks.foot());
            chunk.put(x, y + 2, z, blocks.wall());
            if (blocks.isLit()) {
                chunk.put(x, y + 3, z, blocks.fence());
                chunk.put(x, y + 4, z, Blocks.LANTERN);
            } else {
                chunk.put(x, y + 3, z, blocks.wall());
            }
        }
        // A cairn is broader than the foot of a post.
        int stones = blocks.isLit() ? 1 : 3;
        int turn = (int) (4 * FootpathBlocks.luck(x, z, 52));
        for (int i = 0; i < stones; i++) {
            int[] side = AROUND[(turn + i) % 4];
            if (isFree(chunk, structures, stretches, x + side[0], z + side[1])) {
                int y = chunk.top(x + side[0], z + side[1]);
                chunk.clear(x + side[0], y, z + side[1], 1);
                chunk.put(x + side[0], y + 1, z + side[1], i == 0 && !blocks.isLit() ? blocks.foot() : blocks.pebble());
            }
        }
    }

    /** Whether a column is in this chunk, and open and dry ground beside all paths. */
    private static boolean isFree(FootpathChunk chunk, NearbyStructures structures, List<Stretch> stretches, int x, int z) {
        if (!chunk.has(x, z) || FootpathFeature.isBuilt(structures, x, z)) {
            return false;
        }
        int top = chunk.top(x, z);
        if (top == FootpathChunk.NONE || !FootpathChunk.isLand(chunk.get(x, top, z), x, z) || GroundBlocks.isSolid(chunk.get(x, top + 1, z))) {
            return false;
        }
        for (Stretch stretch : stretches) {
            for (int i = stretch.first(); i < stretch.last(); i++) {
                if (Footpaths.away(stretch.line(), i, x + 0.5, z + 0.5) < CLEAR) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void poles(FootpathChunk chunk, GielinorLands lands, Stretch stretch) {
        FootpathLine line = stretch.line();
        for (int i = stretch.first(); i < stretch.last(); i++) {
            int pole = Mth.floor(line.along()[i] / POLES);
            if (Mth.floor(line.along()[i + 1] / POLES) == pole || line.strength(line.along()[i]) < 1) {
                continue;
            }
            double[] heading = line.heading(i);
            int side = Math.floorMod(pole, 2) == 0 ? 1 : -1;
            int x = Mth.floor(line.xs()[i] + side * POLE_ASIDE * heading[1]);
            int z = Mth.floor(line.zs()[i] - side * POLE_ASIDE * heading[0]);
            if (chunk.has(x, z) && lands.land(lands.at(x, z), true) == GielinorBiome.MORYTANIA_SWAMP) {
                pole(chunk, x, z);
            }
        }
    }

    private static void pole(FootpathChunk chunk, int x, int z) {
        int top = chunk.top(x, z);
        if (top == FootpathChunk.NONE || !FootpathChunk.isWater(chunk.get(x, top, z)) || GroundBlocks.isSolid(chunk.get(x, top + 1, z))) {
            return;
        }
        chunk.clear(x, top, z, 2);
        chunk.root(x, top + 1, z, GielinorWood.WILLOW.strippedLog.get().defaultBlockState());
        chunk.put(x, top + 2, z, GielinorWood.WILLOW.fence.get());
    }
}
