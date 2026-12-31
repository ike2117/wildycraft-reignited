package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.state.BlockState;

/** Tirannwn is a secluded forest: evergreens hide it behind the band in which its borders mix, and inside there is a high roof with room to walk below. */
final class GielinorScreenTests {
    /** The width in chunks of a square across the border to Kandarin. */
    private static final int CHUNKS = 14;
    /** The same in the middle of the forest, as there may be little of it at that border. */
    private static final int CHUNKS_INSIDE = 5;
    /** Where the screen surely is, by how much of the land is the forest's, and so many blocks from other land there surely is none. */
    private static final double SCREEN_FROM = 0.78;
    private static final double SCREEN_TO = 0.97;
    private static final int DEEP = 28;
    private static final int HEAD = 3;
    private static final int ROOF = 30;
    private static final int ENOUGH = 2000;

    /** Columns, those with leaves at a player's height, and those with leaves anywhere above. */
    private record Count(int[] all, int[] low, int[] roofed) {
        int percent(int[] part, int zone) {
            return 100 * part[zone] / Math.max(1, all[zone]);
        }
    }

    private GielinorScreenTests() {
    }

    static void screen(QaServerContext q) {
        GielinorMap map = GielinorMap.known(q);
        Count count = new Count(new int[2], new int[2], new int[2]);
        look(q, map.border(GielinorBiome.TIRANNWN_FOREST, GielinorBiome.KANDARIN_WOODLANDS), CHUNKS, count);
        look(q, map.inside(GielinorBiome.TIRANNWN_FOREST), CHUNKS_INSIDE, count);
        int border = count.percent(count.low(), 0);
        int inside = count.percent(count.low(), 1);
        int roof = count.percent(count.roofed(), 1);
        q.note("leaves at eye level: " + border + "% at the border and " + inside + "% inside, where " + roof + "% has a roof of leaves");
        QaServerContext.check(Math.min(count.all()[0], count.all()[1]) >= ENOUGH, "too little of the forest: " + count.all()[0] + ", " + count.all()[1]);
        QaServerContext.check(border >= 40 && border > 2 * inside, "the border is open: leaves at " + border + "% of it, and at " + inside + "% inside");
        QaServerContext.check(inside <= 20, "no room to walk: leaves at " + inside + "% of the ground");
        QaServerContext.check(roof >= 60, "only " + roof + "% of the forest has a roof");
    }

    private static void look(QaServerContext q, GielinorMap.Spot middle, int across, Count count) {
        for (int i = 0; i < across * across; i++) {
            int chunkX = (middle.x() >> 4) + i % across - across / 2;
            int chunkZ = (middle.z() >> 4) + i / across - across / 2;
            q.server(() -> look(GielinorMap.level(q), chunkX, chunkZ, count));
        }
    }

    private static void look(ServerLevel level, int chunkX, int chunkZ, Count count) {
        for (int i = 0; i < 9; i++) {
            level.getChunk(chunkX + i % 3 - 1, chunkZ + i / 3 - 1);
        }
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        for (int column = 0; column < 256; column++) {
            int x = (chunkX << 4) + (column & 15);
            int z = (chunkZ << 4) + (column >> 4);
            if (GielinorMap.biome(x, z, sampler) != GielinorBiome.TIRANNWN_FOREST) {
                continue;
            }
            double share = GielinorBiomeSource.share(level, GielinorBiome.TIRANNWN_FOREST.key(), x, z);
            boolean isScreen = share > SCREEN_FROM && share < SCREEN_TO;
            int zone = isScreen ? 0 : share >= 1 && isAlone(x, z, DEEP, sampler) ? 1 : -1;
            if (zone >= 0) {
                count(level, new BlockPos.MutableBlockPos(x, 0, z), zone, count);
            }
        }
    }

    /** Whether there is no other land at a distance. Rivers are part of the forest. */
    private static boolean isAlone(int x, int z, int distance, Climate.Sampler sampler) {
        for (int i = 0; i < 8; i++) {
            GielinorBiome biome = GielinorMap.biome(x + (int) Math.round(distance * Math.cos(i * Math.PI / 4)),
                    z + (int) Math.round(distance * Math.sin(i * Math.PI / 4)), sampler);
            if (biome != GielinorBiome.TIRANNWN_FOREST && biome != GielinorBiome.GIELINOR_RIVER) {
                return false;
            }
        }
        return true;
    }

    private static void count(ServerLevel level, BlockPos.MutableBlockPos pos, int zone, Count count) {
        int ground = 160;
        while (ground > 50 && !GroundBlocks.isEarth(level.getBlockState(pos.setY(ground)))) {
            ground--;
        }
        boolean low = false;
        boolean roofed = false;
        for (int up = 2; up <= ROOF; up++) {
            BlockState state = level.getBlockState(pos.setY(ground + up));
            low |= up <= HEAD && state.is(BlockTags.LEAVES);
            roofed |= state.is(BlockTags.LEAVES);
        }
        count.all()[zone]++;
        count.low()[zone] += low ? 1 : 0;
        count.roofed()[zone] += roofed ? 1 : 0;
    }
}
