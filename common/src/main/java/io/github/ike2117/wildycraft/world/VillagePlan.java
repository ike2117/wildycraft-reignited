package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.VillagePiece.Joint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.IntStream;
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

    /** A piece as it might lie, but for where. */
    private record Turned(VillagePiece piece, Rotation rotation) {
    }

    /** A piece somewhere. */
    private record Laid(Turned piece, BlockPos pos) {
    }

    /**
     * A piece that stands.
     *
     * @param joint the jigsaw block of the older piece that it is joined to, or null for the square
     * @param deep how many pieces it is away from the square
     * @param front which way it looks at the older piece
     * @param lines of a lane, and none for a house
     * @param ground that below a lane, and none for a house
     */
    private record Placed(Laid laid, BoundingBox box, @Nullable BlockPos joint, int deep, boolean isAltar, Direction front, List<Line> lines, List<VillageSlopes.Place> ground) {
        boolean isLane() {
            return laid.piece().piece().isLane();
        }
    }

    private final GroundCells land;
    private final int sea;
    private final String onlyOnce;
    private final int size;
    private final BoundingBox reach;
    private final List<Placed> placed = new ArrayList<>();
    private final Map<Turned, List<Joint>> joints = new HashMap<>();
    /** Where pieces have been turned down since the game joins others to the present one. Pools have most pieces many times. */
    private final Set<Laid> refused = new HashSet<>();
    /** The piece that the game is joining others to. Null if that is not known. */
    private @Nullable Placed source;
    /** How many of the pieces the game has come to, with that one. */
    private int reached;
    /** What was added last for that one. Only once the game goes on is it known whether it took it. */
    private @Nullable Placed last;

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

    /**
     * The game goes on to join others to a piece that stands. The first of them is the square. It comes to all pieces in the order in which it took them, but for
     * the ends of the outermost lanes. So whatever it passes over does not stand: something else was in its way, and the plot was left empty. That shows once it
     * comes to a piece that was joined later. Until then such a plot is taken to be built on.
     */
    void joinsTo(VillagePiece piece, BoundingBox box, BlockPos pos, Rotation rotation) {
        refused.clear();
        last = null;
        if (placed.isEmpty()) {
            placed.add(new Placed(new Laid(new Turned(piece, rotation), pos), box, null, 0, false, Direction.SOUTH, List.of(), List.of()));
        }
        int to = IntStream.range(reached, placed.size()).filter(i -> isSameColumn(placed.get(i).laid().pos(), pos)).findFirst().orElse(-1);
        if (to < 0) {
            WildycraftMod.LOGGER.error("The game comes to {} at {} in an unknown order, so nothing is joined to it", piece, pos);
            source = null;
            return;
        }
        source = placed.get(to);
        placed.subList(reached, to).clear();
        reached++;
    }

    private static boolean isSameColumn(BlockPos one, BlockPos other) {
        return one.getX() == other.getX() && one.getZ() == other.getZ();
    }

    /** Whether a piece may stand somewhere, in which case it does from now on. Its box is right but for its height. */
    boolean takes(VillagePiece piece, StructureTemplateManager templates, BoundingBox box, BlockPos pos, Rotation rotation) {
        Laid here = new Laid(new Turned(piece, rotation), pos);
        Placed before = last;
        if (before != null && isInsteadOf(before, here, templates, box)) {
            placed.remove(before);
            refused.add(before.laid());
            last = null;
        }
        if (refused.contains(here)) {
            return false;
        }
        Placed next = place(here, templates, box);
        if (next == null) {
            refused.add(here);
            return false;
        }
        placed.add(next);
        last = next;
        return true;
    }

    /**
     * Whether a piece is tried at the joint that another was just added at. The game tries one after the other at a joint until it takes one. So it did not take that
     * one: something that is not known here was in its way, such as a building of another mod.
     */
    private boolean isInsteadOf(Placed before, Laid next, StructureTemplateManager templates, BoundingBox box) {
        BlockPos joint = Objects.requireNonNull(before.joint());
        return isIn(box, joint.relative(before.front().getOpposite())) && joints(next, templates).stream().anyMatch(each -> each.next().equals(joint));
    }

    /** All joints of a piece where it lies. */
    private List<Joint> joints(Laid laid, StructureTemplateManager templates) {
        return joints.computeIfAbsent(laid.piece(), each -> each.piece().joints(templates, each.rotation())).stream().map(joint -> joint.moved(laid.pos())).toList();
    }

    private @Nullable Placed place(Laid laid, StructureTemplateManager templates, BoundingBox box) {
        Placed from = source;
        VillagePiece piece = laid.piece().piece();
        if (from == null || !isFree(box, piece.isLane() ? 0 : 1)) {
            return null;
        }
        List<Joint> all = joints(laid, templates);
        Joint entry = all.stream().filter(joint -> isIn(from.box(), joint.next())).findFirst().orElse(null);
        if (entry == null) {
            return null;
        }
        int deep = from.deep() + 1;
        return piece.isLane() ? lane(laid, all, entry, box, deep) : house(laid, entry, box, deep);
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
    private @Nullable Placed house(Laid laid, Joint entry, BoundingBox box, int deep) {
        boolean isAltar = laid.piece().piece().toString().contains(onlyOnce);
        if (isAltar && placed.stream().anyMatch(Placed::isAltar)) {
            return null;
        }
        BoundingBox level = level(box, entry);
        boolean isGood = VillageSlopes.fits(land, sea, level) && !VillageSlopes.isBelowLane(land, lanes(), level, entry.next());
        return isGood ? new Placed(laid, level, entry.next(), deep, isAltar, entry.way(), List.of(), List.of()) : null;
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

    private @Nullable Placed lane(Laid laid, List<Joint> all, Joint entry, BoundingBox box, int deep) {
        List<Joint> ways = all.stream().filter(Joint::isStreet).toList();
        List<Joint> plots = all.stream().filter(joint -> !joint.isStreet()).toList();
        boolean isEnd = all.size() == 1;
        // The game joins no houses to what is this deep.
        if (!isEnd && deep >= size) {
            return null;
        }
        List<VillageSlopes.Place> ground = VillageSlopes.places(land, box);
        if (!isWalkable(ground, box) || placed.stream()
                .anyMatch(house -> !house.isLane() && house.joint() != null && VillageSlopes.isBelowLane(land, List.of(box), house.box(), house.joint()))) {
            return null;
        }
        List<Line> lines = lines(ways, box);
        if (!isEnd && (isBeside(lines) || !plots.isEmpty() && plots.stream().noneMatch(plot -> isPlot(plot, box)))) {
            return null;
        }
        if (ways.size() >= BRANCHES && (deep + 1 >= size || !ways.stream().allMatch(way -> way == entry || isOpen(way)))) {
            return null;
        }
        return new Placed(laid, box, entry.next(), deep, false, entry.way(), lines, ground);
    }

    /** Whether the ground of a lane is dry, and nowhere a cliff, nor between it and the other lanes. */
    private boolean isWalkable(List<VillageSlopes.Place> ground, BoundingBox box) {
        return !VillageSlopes.isWet(ground, sea) && !VillageSlopes.isTooSteep(ground, ground)
                && placed.stream().noneMatch(other -> other.isLane() && VillageSlopes.isNear(box, other.box()) &&VillageSlopes.isTooSteep(ground, other.ground()));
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
        return isFree(box, 0) && isWalkable(VillageSlopes.places(land, box), box) && !isBeside(List.of(Line.of(new Joint(next, way.way(), true), end)));
    }

    private static BoundingBox ahead(Joint joint, int half, int along) {
        BlockPos near = joint.next();
        BlockPos far = near.relative(joint.way(), along - 1);
        Direction aside = joint.way().getClockWise();
        return BoundingBox.fromCorners(near.relative(aside, half), far.relative(aside, -half));
    }
}
