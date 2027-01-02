package io.github.ike2117.wildycraft.qa;

import java.util.Optional;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a village looks like: from above, on its square and along a lane, and in a second test its church, sanctuary, shrine or chapel and each kind of
 * house that it has. One test for all of it runs out of time on 1.20.1.
 */
final class GielinorVillageLook {
    /** A village of Misthalin close to the middle of this world has every kind of house, one of the desert in the second, one of the north in the third, and one of Morytania in the fourth. The tests of all plans note such worlds. */
    static final long WORLD = 15;
    static final long DESERT_WORLD = 16;
    static final long NORTHERN_WORLD = 66;
    static final long HAUNTED_WORLD = 27;
    private static final int VIEW = 9;
    private static final double EYE = 1.62;
    /** From where a house is looked at: how far to the side and in front of its door, and how high. The first with a free view is taken. */
    private static final double[][] VIEWS = {{-8, 9, 5}, {8, 9, 5}, {-4, 12, 5}, {4, 12, 5}, {-11, 5, 6}, {11, 5, 6}, {0, 13, 6}, {0, 7, 4}};

    private final QaContext q;
    private final GielinorVisit visit;
    private final ServerLevel level;
    private final GielinorVillage village;
    private final String prefix;

    private GielinorVillageLook(QaContext q, GielinorVisit visit, ServerLevel level, GielinorVillage village, String prefix) {
        this.q = q;
        this.visit = visit;
        this.level = level;
        this.village = village;
        this.prefix = prefix;
    }

    static void misthalin(QaContext q) {
        visit(q, VillageKind.MISTHALIN, GielinorVillageLook::views);
    }

    static void misthalinBuildings(QaContext q) {
        visit(q, VillageKind.MISTHALIN, GielinorVillageLook::houses);
    }

    static void kharidian(QaContext q) {
        visit(q, VillageKind.KHARIDIAN, GielinorVillageLook::views);
    }

    static void kharidianBuildings(QaContext q) {
        visit(q, VillageKind.KHARIDIAN, GielinorVillageLook::houses);
    }

    static void fremennik(QaContext q) {
        visit(q, VillageKind.FREMENNIK, GielinorVillageLook::views);
    }

    static void fremennikBuildings(QaContext q) {
        visit(q, VillageKind.FREMENNIK, GielinorVillageLook::houses);
    }

    static void morytania(QaContext q) {
        visit(q, VillageKind.MORYTANIA, GielinorVillageLook::views);
    }

    static void morytaniaBuildings(QaContext q) {
        visit(q, VillageKind.MORYTANIA, GielinorVillageLook::houses);
    }

    static void kharidianAbandoned(QaContext q) {
        abandoned(q, VillageKind.KHARIDIAN);
    }

    static void fremennikAbandoned(QaContext q) {
        abandoned(q, VillageKind.FREMENNIK);
    }

    /** Zombies would burn by day, so one sees few of them. */
    private static void abandoned(QaContext q, VillageKind kind) {
        visit(q, kind, kind.id + "-abandoned_", GielinorVillageServer::isLost, GielinorVillageLook::lost);
    }

    private static void visit(QaContext q, VillageKind kind, Consumer<GielinorVillageLook> shots) {
        visit(q, kind, kind == VillageKind.MISTHALIN ? "village-" : kind.id + "-", GielinorVillage::hasAllHouses, shots);
    }

    private static void visit(QaContext q, VillageKind kind, String prefix, Predicate<GielinorVillage> asked, Consumer<GielinorVillageLook> shots) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        GielinorVillage village = q.server(() -> GielinorVillage.closest(level, kind, asked));
        q.note("the village is at " + village.spot());
        double gamma = q.client(() -> q.mc.options.gamma().get());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 5000");
            // Morytania is dim even at noon. That is the player's own setting, at "Bright".
            q.client(() -> q.mc.options.gamma().set(kind == VillageKind.MORYTANIA ? 1 : gamma));
            shots.accept(new GielinorVillageLook(q, visit, level, village, prefix));
        } finally {
            q.client(() -> q.mc.options.gamma().set(gamma));
            q.cmd("time set 1000");
        }
    }

    private void views() {
        GielinorVillage.House square = village.square();
        BlockPos middle = square.at(0, 0, 0);
        Vec3 heart = Vec3.atCenterOf(middle);
        overview(heart);
        shot("above", heart.add(0, above(), 1), heart);
        shot("behind", isMisty() ? heart.add(-28, 20, -28) : isHazy() ? heart.add(-36, 26, -36) : heart.add(-46, 34, -46), heart);
        square(square);
        shot("square_back", isHazy() ? square.point(14, 7, -15) : square.point(11, 5, -10), square.point(-3, 2.5, 3));
        street();
    }

    private void overview(Vec3 heart) {
        shot("overview", isMisty() ? heart.add(28, 22, 28) : isHazy() ? heart.add(38, 30, 38) : heart.add(52, 46, 52), heart.add(4, 0, 4));
    }

    private void square(GielinorVillage.House square) {
        shot("square", square.point(-2.4, 5.6, 12.4), isHazy() ? square.point(1, 2.5, -4) : square.point(2.6, 4.4, -8));
    }

    /** In the snow of the north one does not see as far. */
    private boolean isHazy() {
        return village.kind() == VillageKind.FREMENNIK || isMisty();
    }

    /** And least of all in Morytania's forest, whose mist ends after 82 blocks. */
    private boolean isMisty() {
        return village.kind() == VillageKind.MORYTANIA;
    }

    /** How high above the square the whole village is seen from. */
    private int above() {
        return isMisty() ? 44 : isHazy() ? 72 : 105;
    }

    private void lost() {
        GielinorVillage.House square = village.square();
        Vec3 heart = Vec3.atCenterOf(square.at(0, 0, 0));
        overview(heart);
        square(square);
        street();
        VillageKind.Shrine shrine = village.kind().shrine;
        GielinorVillage.House house = village.shrine().orElseThrow();
        shot(shrine.name(), house.point(0.5, 4.3, shrine.door() - 4.4), house.point(0.5, 4.2, shrine.altar().getZ()));
    }

    private void houses() {
        // From high above the square first, so that the chunks are there to look for a free view in.
        BlockPos middle = village.square().at(0, 0, 0);
        visit.go(middle.getX() + 0.5, middle.getY() + above(), middle.getZ() + 0.5, 0, 90);
        TreeSet<String> seen = new TreeSet<>();
        for (GielinorVillage.House house : village.houses()) {
            String name = house.name().substring("houses/".length());
            if (seen.add(name)) {
                house(house, name);
            }
        }
        VillageKind.Shrine shrine = village.kind().shrine;
        Optional<GielinorVillage.House> house = village.shrine();
        // Some stand on stilts. All altars are one block above the floor's level.
        int lift = shrine.altar().getY() - 2;
        house.ifPresent(found -> shot(shrine.name() + "_int", found.point(0.5, 4.3 + lift, shrine.door() - 4.4), found.point(0.5, 4.2 + lift, shrine.altar().getZ())));
    }

    private void house(GielinorVillage.House house, String name) {
        double front = house.front();
        boolean isShrine = name.equals(village.kind().shrine.name());
        double more = isShrine ? 5 : 0;
        // The houses of the north are low.
        int lower = village.kind() != VillageKind.FREMENNIK ? 0 : isShrine ? 3 : 1;
        Vec3 target = house.point(0.5, (isShrine ? 8 : 4) - lower, front - 6);
        Vec3 eye = IntStream.range(0, VIEWS.length).mapToObj(i -> house.point(0.5 + VIEWS[i][0] * (1 + more / 12), VIEWS[i][2] + more / 2, front + VIEWS[i][1] + more))
                .filter(from -> isFree(from, house.point(0.5, 4, front + 1))).findFirst().orElse(house.point(0.5, 7 + more, front + 6 + more));
        shot(isShrine ? name + "_ext" : name, eye, target);
    }

    /** Whether nothing is between two places, nor right before one's eyes, as a banner would be. Their chunks are there, as pictures from above come first. */
    private boolean isFree(Vec3 from, Vec3 to) {
        return q.server(() -> BlockPos.betweenClosedStream(AABB.ofSize(from, 4, 4, 4)).allMatch(pos -> level.getBlockState(pos).isAir())
                && level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, q.player())).getType() == HitResult.Type.MISS);
    }

    /** Along the lane that leaves the square and has most houses. */
    private void street() {
        GielinorVillage.House square = village.square();
        double[][] ways = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        int best = 0;
        long most = -1;
        for (int i = 0; i < ways.length; i++) {
            Vec3 there = square.point(0.5 + ways[i][0] * 28, 1, 0.5 + ways[i][1] * 28);
            long near = village.houses().stream().filter(house -> Vec3.atCenterOf(house.box().getCenter()).distanceTo(there) < 24).count();
            if (near > most) {
                most = near;
                best = i;
            }
        }
        double[] way = ways[best];
        Vec3 from = square.point(0.5 + way[0] * 11, 1, 0.5 + way[1] * 11);
        shot("street", ground(from, EYE + 1.2), ground(square.point(0.5 + way[0] * 32, 1, 0.5 + way[1] * 32), 2));
    }

    private Vec3 ground(Vec3 at, double above) {
        int y = q.server(() -> level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z)));
        return new Vec3(at.x, y + above, at.z);
    }

    private void shot(String name, Vec3 eye, Vec3 target) {
        Vec3 way = target.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(eye.x, eye.y - EYE, eye.z, yaw, pitch);
        q.screenshot(prefix + name + ".png");
    }
}
