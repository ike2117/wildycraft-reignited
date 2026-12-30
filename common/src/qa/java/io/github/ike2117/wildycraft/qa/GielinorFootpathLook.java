package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.FootpathChart;
import io.github.ike2117.wildycraft.world.FootpathChart.Bridge;
import io.github.ike2117.wildycraft.world.FootpathChart.Point;
import io.github.ike2117.wildycraft.world.FootpathChart.Way;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;

/** What footpaths look like in the lands of Gielinor, over rivers and where they fork and end. The places are the closest ones to the castle in the test's world. */
final class GielinorFootpathLook {
    private static final int VIEW = 8;
    private static final int REACH = 2700;
    /** So many points of a line are left between a place in the middle of one and its ends and bridges. */
    private static final int INSIDE = 14;
    private static final double WET = 61.5;

    /** A look from one place to another, from so many blocks over the ground at the first to the ground at the second. */
    private record Scene(String name, double x, double z, int up, double toX, double toZ) {
    }

    private final QaContext q;
    private final Climate.Sampler sampler;
    private final List<Way> ways;

    private GielinorFootpathLook(QaContext q) {
        this.q = q;
        sampler = q.server(() -> GielinorMap.level(q).getChunkSource().randomState().sampler());
        ways = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            return FootpathChart.of(level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), level).around(REACH);
        });
    }

    static void ways(QaContext q) {
        GielinorFootpathLook look = new GielinorFootpathLook(q);
        Way castle = look.ways.stream().filter(Way::isCastle).findFirst().orElseThrow();
        look.shoot(along("castle", castle, 4, 12, 4), along("castle_eye", castle, 14, 10, 2), look.across("bridge", true, 20, 7), look.over("bridge_eye", true),
                look.fork("fork"), look.across("stones", false, 9, 6));
    }

    static void lands(QaContext q) {
        GielinorFootpathLook look = new GielinorFootpathLook(q);
        look.shoot(look.in("swamp", GielinorBiome.MORYTANIA_SWAMP), look.boards("swamp_boards"), look.in("desert", GielinorBiome.KHARIDIAN_DESERT),
                look.in("north", GielinorBiome.FREMENNIK_ICELANDS));
    }

    static void ends(QaContext q) {
        GielinorFootpathLook look = new GielinorFootpathLook(q);
        look.shoot(look.in("savannah", GielinorBiome.VARLAMORE_SAVANNAH), look.end("tirannwn_end", GielinorBiome.TIRANNWN_FOREST, 1, 17, 9), look.end("wilderness_end", GielinorBiome.WILDERNESS, 14, 14, 6));
    }

    // ---- Places ----

    private GielinorBiome biome(Point point) {
        return GielinorMap.biome((int) Math.floor(point.x()), (int) Math.floor(point.z()), sampler);
    }

    private static double far(Point point) {
        return Math.hypot(point.x(), point.z());
    }

    private static Point last(Way way) {
        return way.points().get(way.points().size() - 1);
    }

    private static Scene along(String name, Way way, int from, int points, int up) {
        Point own = way.points().get(from);
        Point next = way.points().get(Math.min(way.points().size() - 1, from + points));
        return new Scene(name, own.x(), own.z(), up, next.x(), next.z());
    }

    private Scene in(String name, GielinorBiome biome) {
        Way way = closest(name, one -> middle(one, biome) >= 0, one -> far(one.points().get(middle(one, biome))));
        return along(name, way, middle(way, biome) - INSIDE / 2, INSIDE, 5);
    }

    /** The first point of a way with only one land around it, or -1. */
    private int middle(Way way, GielinorBiome biome) {
        for (int i = INSIDE; i < way.points().size() - INSIDE; i++) {
            if (biome(way.points().get(i)) == biome && biome(way.points().get(i - INSIDE)) == biome && biome(way.points().get(i + INSIDE)) == biome) {
                return i;
            }
        }
        return -1;
    }

    /** Where a path goes through the pools of a bog. */
    private Scene boards(String name) {
        Way way = closest(name, one -> pool(one) >= 0, one -> far(one.points().get(pool(one))));
        return along(name, way, pool(way) - INSIDE / 3, INSIDE / 2, 4);
    }

    private int pool(Way way) {
        for (int i = INSIDE; i < way.points().size() - INSIDE; i++) {
            Point point = way.points().get(i);
            Point next = way.points().get(i + 1);
            if (biome(point) == GielinorBiome.MORYTANIA_SWAMP && isWet(point) && isWet(next)) {
                return i;
            }
        }
        return -1;
    }

    private boolean isWet(Point point) {
        return GielinorMap.height((int) Math.floor(point.x()), (int) Math.floor(point.z()), sampler) < WET;
    }

    private Way closest(String name, Predicate<Way> wanted, ToDoubleFunction<Way> far) {
        return ways.stream().filter(wanted).min(Comparator.comparingDouble(far)).orElseThrow(() -> new AssertionError("no footpath for " + name));
    }

    /** From the well trodden part to where nothing is left of it, for a path whose last points are all in a land. */
    private Scene end(String name, GielinorBiome biome, int inside, int back, int up) {
        Way way = closest(name, one -> biome(last(one)) == biome && biome(one.points().get(Math.max(0, one.points().size() - inside))) == biome, one -> far(last(one)));
        int count = way.points().size();
        return along(name, way, Math.max(0, count - back), back - 4, up);
    }

    private Scene fork(String name) {
        Way way = closest(name, one -> one.isBranch() && !one.isCastle() && biome(one.points().get(0)) != GielinorBiome.MORYTANIA_SWAMP, one -> far(one.points().get(0)));
        Point fork = way.points().get(0);
        Point away = way.points().get(4);
        return new Scene(name, away.x(), away.z(), 5, fork.x(), fork.z());
    }

    private Bridge bridge(boolean isBridge) {
        return ways.stream().flatMap(way -> way.bridges().stream()).filter(bridge -> bridge.isBridge() == isBridge)
                .min(Comparator.comparingDouble(bridge -> bridge.from().distSqr(BlockPos.ZERO))).orElseThrow();
    }

    /** From over the water beside it. */
    private Scene across(String name, boolean isBridge, int aside, int up) {
        Bridge bridge = bridge(isBridge);
        double x = bridge.to().getX() - bridge.from().getX();
        double z = bridge.to().getZ() - bridge.from().getZ();
        double way = Math.hypot(x, z);
        return new Scene(name, bridge.from().getX() + x / 3 + aside * z / way, bridge.from().getZ() + z / 3 - aside * x / way, up,
                bridge.from().getX() + x / 2, bridge.from().getZ() + z / 2);
    }

    /** As one comes to it. */
    private Scene over(String name, boolean isBridge) {
        Bridge bridge = bridge(isBridge);
        double x = bridge.to().getX() - bridge.from().getX();
        double z = bridge.to().getZ() - bridge.from().getZ();
        double way = Math.hypot(x, z);
        return new Scene(name, bridge.from().getX() + 0.5 - 9 * x / way, bridge.from().getZ() + 0.5 - 9 * z / way, 3, bridge.to().getX() + 0.5, bridge.to().getZ() + 0.5);
    }

    // ---- Pictures ----

    private void shoot(Scene... scenes) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 5000");
            for (Scene scene : scenes) {
                double y = ground(scene.x(), scene.z()) + scene.up();
                double fall = y + 1.6 - ground(scene.toX(), scene.toZ());
                double x = scene.toX() - scene.x();
                double z = scene.toZ() - scene.z();
                visit.go(scene.x(), y, scene.z(), (float) Math.toDegrees(Math.atan2(-x, z)), (float) Math.toDegrees(Math.atan2(fall, Math.hypot(x, z))));
                q.note(scene.name() + " at " + (int) scene.x() + ", " + (int) y + ", " + (int) scene.z());
                q.screenshot("look-footpaths_" + scene.name() + ".png");
            }
        } finally {
            q.cmd("time set 1000");
        }
    }

    private int ground(double x, double z) {
        return q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            return generator.getBaseHeight((int) Math.floor(x), (int) Math.floor(z), Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
        });
    }
}
