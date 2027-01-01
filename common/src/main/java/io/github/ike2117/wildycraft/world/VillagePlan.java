package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.VillagePiece.Joint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jetbrains.annotations.Nullable;

/**
 * What stands so far in a village that the game is joining, and what may be added to it. The game itself only sees to it that no two boxes are in each other. It lets
 * lanes climb cliffs and run side by side a few blocks apart, and joins houses that no ground is there for. {@link VillagePiece} asks here
 * first, so that the game draws something else instead, and nothing has to be taken out of a finished village. For one thread.
 */
final class VillagePlan {
    /** The village that this thread is planning. The game offers no way to hand it to the pieces. Only set while {@link #during} runs, so nothing leaks. */
    @SuppressWarnings("checkstyle:r6static")
    private static final ThreadLocal<VillagePlan> CURRENT = new ThreadLocal<>();
    private static final int FAR = 1 << 20;
    /** From the middle of one lane to that of another beside it, so that houses have room between them. */
    private static final int LANES_APART = 26;
    /** A lane may be beside another for so many blocks, as where one turns aside. */
    private static final int MOST_BESIDE = 2;
    /** The ground of the smallest house is so many blocks wide and long. */
    private static final int SMALLEST = 11;
    /** Where a lane branches, there has to be room for so much of each new one, and it is so wide. */
    private static final int BRANCH = 15;
    private static final int LANE_HALF = 3;
    private static final int BRANCHES = 3;

    /** The middle of a lane, along X or Z: where it is across that, and from where to where it goes. */
    private record Line(Direction.Axis axis, int across, int from, int to) {
        static Line of(Joint joint, int end) {
            boolean isAlongX = joint.way().getAxis() == Direction.Axis.X;
            int start = isAlongX ? joint.pos().getX() : joint.pos().getZ();
            return new Line(joint.way().getAxis(), isAlongX ? joint.pos().getZ() : joint.pos().getX(), Math.min(start, end), Math.max(start, end));
        }

        boolean isBeside(Line other) {
            int apart = Math.abs(across - other.across);
            return axis == other.axis && apart > 0 && apart < LANES_APART && Math.min(to, other.to) - Math.max(from, other.from) + 1 > MOST_BESIDE;
        }
    }

    /** A piece that stands. joint: that of the older piece, which it is joined to, and how many pieces it is away from the square. */
    private record Placed(BoundingBox box, BlockPos pos, @Nullable BlockPos joint, int deep, boolean isLane, boolean isAltar, Direction front, List<Line> lines) {
    }

    /** A piece as it might lie, but for where. */
    private record Turned(VillagePiece piece, Rotation rotation) {
    }

    /** Somewhere that a piece has been turned down. Pools have most pieces many times. */
    private record Refused(Turned piece, BlockPos pos) {
    }

    private final GroundCells land;
    private final int sea;
    private final String onlyOnce;
    private final int size;
    private final BoundingBox reach;
    private final List<Placed> placed = new ArrayList<>();
    private final List<VillageSlopes.Place> ground = new ArrayList<>();
    private final Map<Turned, List<Joint>> joints = new HashMap<>();
    private final Set<Refused> refused = new HashSet<>();
    /** The piece that the game is joining others to. Null if that is not one of ours. */
    private @Nullable Placed source;

    /**
     * @param onlyOnce in the name of the house of which there is one at most
     * @param size how many pieces lie at most between the square and the last one
     * @param reach from the middle to where a piece may end, along X and Z
     */
    VillagePlan(GroundCells land, int sea, String onlyOnce, int size, BlockPos middle, int reach) {
        this.land = land;
        this.sea = sea;
        this.onlyOnce = onlyOnce;
        this.size = size;
        this.reach = new BoundingBox(middle.getX() - reach, 0, middle.getZ() - reach, middle.getX() + reach, 0, middle.getZ() + reach);
    }

    static @Nullable VillagePlan current() {
        return CURRENT.get();
    }

    /** Lets the game join pieces by this plan. */
    <T> T during(Supplier<T> work) {
        CURRENT.set(this);
        try {
            return work.get();
        } finally {
            CURRENT.remove();
        }
    }

    /** Somewhere that no piece of a village can be. */
    static BoundingBox beyond(BoundingBox box) {
        return box.moved(FAR, 0, FAR);
    }

    /** The game goes on to join others to a piece that stands. The first of them is the square. */
    void joinsTo(VillagePiece piece, StructureTemplateManager templates, BoundingBox box, BlockPos pos, Rotation rotation) {
        refused.clear();
        if (placed.isEmpty()) {
            placed.add(new Placed(box, pos, null, 0, false, false, Direction.SOUTH, List.of()));
        }
        source = placed.stream().filter(each -> isSameColumn(each.pos(), pos)).findFirst().orElse(null);
    }

    private static boolean isSameColumn(BlockPos one, BlockPos other) {
        return one.getX() == other.getX() && one.getZ() == other.getZ();
    }

    /** Whether a piece may stand somewhere, in which case it does from now on. Its box is right but for its height. */
    boolean takes(VillagePiece piece, StructureTemplateManager templates, BoundingBox box, BlockPos pos, Rotation rotation) {
        Turned turned = new Turned(piece, rotation);
        Refused here = new Refused(turned, pos);
        if (refused.contains(here)) {
            return false;
        }
        Placed next = place(turned, templates, box, pos);
        if (next == null) {
            refused.add(here);
            return false;
        }
        // The game tries one piece after the other at a joint. So if there is one already, something else was in its way, such as a building of another mod.
        placed.removeIf(other -> next.joint().equals(other.joint()));
        placed.add(next);
        if (next.isLane()) {
            ground.addAll(VillageSlopes.places(land, next.box()));
        }
        return true;
    }

    private @Nullable Placed place(Turned turned, StructureTemplateManager templates, BoundingBox box, BlockPos pos) {
        Placed from = source;
        if (from == null || !isFree(box, turned.piece().isLane() ? 0 : 1)) {
            return null;
        }
        List<Joint> all = joints.computeIfAbsent(turned, each -> each.piece().joints(templates, each.rotation())).stream().map(joint -> joint.moved(pos)).toList();
        Joint entry = all.stream().filter(joint -> isIn(from.box(), joint.next())).findFirst().orElse(null);
        if (entry == null) {
            return null;
        }
        int deep = from.deep() + 1;
        return turned.piece().isLane() ? lane(all, entry, box, pos, deep) : house(turned.piece(), entry, box, pos, deep);
    }

    private static boolean isIn(BoundingBox box, BlockPos pos) {
        return box.intersects(pos.getX(), pos.getZ(), pos.getX(), pos.getZ());
    }

    /** Whether a box is within reach, and so far from all houses, and not in a lane, however high they all stand. */
    private boolean isFree(BoundingBox box, int apart) {
        if (box.minX() < reach.minX() || box.maxX() > reach.maxX() || box.minZ() < reach.minZ() || box.maxZ() > reach.maxZ()) {
            return false;
        }
        for (Placed other : placed) {
            int room = other.isLane() ? 0 : apart;
            if (box.intersects(other.box().minX() - room, other.box().minZ() - room, other.box().maxX() + room, other.box().maxZ() + room)) {
                return false;
            }
        }
        return true;
    }

    // ---- Houses ----

    /**
     * There has to be a free block between two houses, be it only at their corners: each is only open at its own edge, so wall to wall they can shut a player in.
     */
    private @Nullable Placed house(VillagePiece piece, Joint entry, BoundingBox box, BlockPos pos, int deep) {
        boolean isAltar = piece.toString().contains(onlyOnce);
        if (isAltar && placed.stream().anyMatch(Placed::isAltar)) {
            return null;
        }
        BoundingBox level = level(box, entry);
        boolean isGood = VillageSlopes.fits(land, sea, level) && !VillageSlopes.isBelowLane(land, lanes(), level, entry.way());
        return isGood ? new Placed(level, pos, entry.next(), deep, false, isAltar, entry.way(), List.of()) : null;
    }

    /** At the height that the game gives a house: its way out is as high as the ground of the lane there. */
    private BoundingBox level(BoundingBox box, Joint entry) {
        BlockPos next = entry.next();
        return box.moved(0, land.height(next.getX(), next.getZ()) - entry.pos().getY(), 0);
    }

    private List<BoundingBox> lanes() {
        return placed.stream().filter(Placed::isLane).map(Placed::box).toList();
    }

    // ---- Lanes ----

    private @Nullable Placed lane(List<Joint> all, Joint entry, BoundingBox box, BlockPos pos, int deep) {
        List<Joint> ways = all.stream().filter(Joint::isStreet).toList();
        List<Joint> plots = all.stream().filter(joint -> !joint.isStreet()).toList();
        boolean isEnd = all.size() == 1;
        // The game joins no houses to what is this deep.
        if (!isEnd && deep >= size || VillageSlopes.isWet(land, sea, box) || VillageSlopes.isTooSteep(land, box, ground) || placed.stream()
                .anyMatch(house -> !house.isLane() && house.joint() != null && VillageSlopes.isBelowLane(land, List.of(box), house.box(), house.front()))) {
            return null;
        }
        List<Line> lines = lines(ways, box);
        if (!isEnd && (isBeside(lines) || !plots.isEmpty() && plots.stream().noneMatch(plot -> isPlot(plot, box)))) {
            return null;
        }
        if (ways.size() >= BRANCHES && (deep + 1 >= size || !ways.stream().allMatch(way -> way == entry || isOpen(way)))) {
            return null;
        }
        return new Placed(box, pos, entry.next(), deep, true, false, entry.way(), lines);
    }

    /** From each end of a lane to where it meets the others, or to the far side if there are no others. */
    private static List<Line> lines(List<Joint> ways, BoundingBox box) {
        List<Line> lines = new ArrayList<>();
        for (Joint way : ways) {
            boolean isAlongX = way.way().getAxis() == Direction.Axis.X;
            int end = ways.stream().filter(other -> other.way().getAxis() != way.way().getAxis())
                    .mapToInt(other -> isAlongX ? other.pos().getX() : other.pos().getZ()).findFirst()
                    .orElse(isAlongX ? box.minX() + box.maxX() - way.pos().getX() : box.minZ() + box.maxZ() - way.pos().getZ());
            lines.add(Line.of(way, end));
        }
        return lines;
    }

    private boolean isBeside(List<Line> lines) {
        return placed.stream().flatMap(other -> other.lines().stream()).anyMatch(other -> lines.stream().anyMatch(other::isBeside));
    }

    /** Whether the smallest house could stand at a plot of a lane. */
    private boolean isPlot(Joint plot, BoundingBox lane) {
        BoundingBox box = ahead(plot, SMALLEST / 2, SMALLEST);
        int floor = land.height(plot.pos().getX(), plot.pos().getZ()) - 1;
        return isFree(box, 1) && !box.intersects(lane) && VillageSlopes.fits(land, sea, box.moved(0, floor - box.minY(), 0));
    }

    /** Whether a lane could go on here. */
    private boolean isOpen(Joint way) {
        BoundingBox box = ahead(way, LANE_HALF, BRANCH);
        BlockPos next = way.next();
        int end = way.way().getAxis() == Direction.Axis.X ? next.getX() + (BRANCH - 1) * way.way().getStepX() : next.getZ() + (BRANCH - 1) * way.way().getStepZ();
        return isFree(box, 0) && !VillageSlopes.isWet(land, sea, box) && !VillageSlopes.isTooSteep(land, box, ground) && !isBeside(List.of(Line.of(new Joint(next, way.way(), true), end)));
    }

    private static BoundingBox ahead(Joint joint, int half, int along) {
        BlockPos near = joint.next();
        BlockPos far = near.relative(joint.way(), along - 1);
        Direction aside = joint.way().getClockWise();
        return BoundingBox.fromCorners(near.relative(aside, half), far.relative(aside, -half));
    }
}
