package io.github.ike2117.wildycraft.qa;

import java.util.Objects;
import java.util.Comparator;
import io.github.ike2117.wildycraft.world.WildernessLava;
import io.github.ike2117.wildycraft.world.GielinorChart;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Server-safe test checking that the Wilderness's lava stays where it is. */
final class GielinorLavaTests {
    /** Chunks to each side of the place where lava is looked at. */
    private static final int LAVA_CHUNKS = 4;
    /** Blocks between two columns that are asked for a river of lava, and as long as the longest of those is. */
    private static final int GRID = 8;
    private static final double LONGEST = 420;
    private static final int FLOWS = 100;
    private static final int LAVA_DEPTH = 6;

    private GielinorLavaTests() {
    }

    /** Rivers and cracks hold lava, and none of it runs out even when every block of it is told to look for a way. */
    static void wildernessLava(QaServerContext q) {
        List<GielinorMap.Spot> spots = new ArrayList<>(river(q));
        GielinorMap map = GielinorMap.known(q);
        GielinorMap.Spot cracks = q.server(() -> cracks(GielinorMap.level(q), map));
        spots.add(cracks);
        q.note("a river falls from its volcano, bends and ends in a pool, and the ground is cracked, at " + spots);
        for (GielinorMap.Spot spot : spots) {
            try (GielinorChunks land = GielinorChunks.ticking(q, spot, LAVA_CHUNKS * 16)) {
                liesStill(q, spot, spot.equals(cracks) ? 150 : 1500);
            }
        }
    }

    /** Three places on the river of lava that is the closest to the origin: at its volcano, halfway down and at its end. */
    static List<GielinorMap.Spot> river(QaServerContext q) {
        GielinorChart chart = q.server(() -> GielinorChart.of(GielinorMap.level(q).getChunkSource().randomState().sampler()));
        List<GielinorMap.Spot> lava = new ArrayList<>();
        int reach = (int) GielinorMap.NEAR;
        for (int x = -reach; x <= reach; x += GRID) {
            for (int z = -reach; z <= reach; z += GRID) {
                if (chart.lavaRiver(x, z) < 0) {
                    lava.add(new GielinorMap.Spot(x, z));
                }
            }
        }
        QaServerContext.check(!lava.isEmpty(), "no river of lava near the origin");
        GielinorMap.Spot top = lava.stream().filter(spot -> chart.volcano(spot.x(), spot.z()) != null)
                .min(Comparator.comparingDouble(GielinorMap.Spot::distance)).orElseThrow();
        List<GielinorMap.Spot> river = lava.stream().filter(spot -> spot.distance(top) < LONGEST).toList();
        GielinorMap.Spot end = river.stream().max(Comparator.comparingDouble(top::distance)).orElseThrow();
        GielinorMap.Spot middle = river.stream().min(Comparator.comparingDouble(spot -> Math.abs(spot.distance(top) - end.distance(top) / 2))).orElseThrow();
        return List.of(top, middle, end);
    }

    /** The most broken ground of the volcanic land, away from its rivers and craters. */
    static GielinorMap.Spot cracks(ServerLevel level, GielinorMap map) {
        WildernessLava lava = WildernessLava.of(level);
        GielinorChart chart = GielinorChart.of(level.getChunkSource().randomState().sampler());
        GielinorMap.Spot best = null;
        int most = 0;
        for (GielinorMap.Spot spot : map.all(GielinorBiome.WILDERNESS_VOLCANIC)) {
            if (chart.lavaRiver(spot.x(), spot.z()) < Double.POSITIVE_INFINITY || chart.volcano(spot.x(), spot.z()) != null) {
                continue;
            }
            int broken = 0;
            for (int i = 0; i < 16 * 16; i++) {
                broken += lava.isNear(spot.x() + i % 16 * GRID - 8 * GRID, spot.z() + i / 16 * GRID - 8 * GRID, 0) ? 1 : 0;
            }
            if (broken > most) {
                most = broken;
                best = spot;
            }
        }
        return Objects.requireNonNull(best, "no cracks in the Wilderness");
    }

    private static void liesStill(QaServerContext q, GielinorMap.Spot spot, int least) {
        Set<BlockPos> lava = q.server(() -> lava(GielinorMap.level(q), spot));
        QaServerContext.check(lava.size() > least, "only " + lava.size() + " blocks of lava around " + spot);
        List<String> open = q.server(() -> lava.stream().flatMap(pos -> open(GielinorMap.level(q), pos).stream()).toList());
        QaServerContext.check(open.isEmpty(), open.size() + " ways out for the lava around " + spot + ": " + open.stream().limit(8).toList());
        q.server(() -> lava.forEach(pos -> GielinorMap.level(q).scheduleTick(pos, Fluids.LAVA, 1)));
        q.ticks(FLOWS);
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            QaServerContext.check(lava.stream().noneMatch(pos -> level.getFluidTicks().hasScheduledTick(pos, Fluids.LAVA)),
                    "the lava around " + spot + " was not told to flow");
            Set<BlockPos> after = lava(level, spot);
            QaServerContext.check(after.equals(lava), "after " + FLOWS + " ticks, " + after.size() + " blocks around " + spot
                    + " hold lava and not the same " + lava.size());
        });
        q.note(lava.size() + " blocks of lava lie still around " + spot.x() + ", " + spot.z());
    }

    /** All lava at the surface of the land and a little below. */
    private static Set<BlockPos> lava(ServerLevel level, GielinorMap.Spot spot) {
        Set<BlockPos> found = new LinkedHashSet<>();
        int reach = LAVA_CHUNKS * 16;
        for (int x = spot.x() - reach; x < spot.x() + reach; x++) {
            for (int z = spot.z() - reach; z < spot.z() + reach; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                for (int y = top; y > top - LAVA_DEPTH; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getBlockState(pos).is(Blocks.LAVA)) {
                        found.add(pos);
                    }
                }
            }
        }
        return found;
    }

    /** Where a block of lava could run to: anything beside it or under it that is not solid and not still lava. */
    private static List<String> open(ServerLevel level, BlockPos pos) {
        List<String> found = new ArrayList<>();
        for (Direction side : Direction.values()) {
            BlockState beside = level.getBlockState(pos.relative(side));
            FluidState fluid = beside.getFluidState();
            boolean closed = fluid.isEmpty() ? !beside.isAir() && !beside.canBeReplaced() : beside.is(Blocks.LAVA) && fluid.isSource();
            if (side != Direction.UP && !closed) {
                found.add(QaServerContext.id(beside) + " " + side.getName() + " of " + pos.toShortString());
            }
        }
        return found;
    }
}
