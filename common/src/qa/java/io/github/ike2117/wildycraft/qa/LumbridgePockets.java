package io.github.ike2117.wildycraft.qa;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * Looks for pockets: places in a building that one can walk, jump or fall into, but not leave again without building or breaking.
 *
 * <p>The player is a box of their true size on a grid of half blocks, and stands on the true collision shapes. They come from the start and from
 * outside, and go wherever a jump or a fall takes them, however deep. From everywhere there, they must get back to the start, to the land outside
 * or into the open river with plain steps, jumps of one block and falls. Other structures use it, too. Server-safe: must never import client classes.
 */
final class LumbridgePockets {
    private static final double HALF_WIDTH = 0.3;
    private static final double TALL = 1.8;
    private static final double STEP = 0.6;
    private static final double JUMP = 1.2;
    /** Half blocks that a leap crosses. */
    private static final int LEAP = 6;
    /** How far a swimmer's feet are below the surface's block edge. */
    private static final double FLOAT = 0.6;
    private static final double TINY = 1.0e-4;
    private static final int MOST = 400_000;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** A place of the feet: x and z in half blocks, the height in sixteenths. */
    private record Place(int x, int z, int height) {
        double y() {
            return height / 16.0;
        }

        BlockPos block() {
            return new BlockPos(Math.floorDiv(x, 2), Math.floorDiv(height, 16), Math.floorDiv(z, 2));
        }
    }

    private final ServerLevel level;
    private final List<BoundingBox> boxes;
    private final int low;
    private final int high;
    /** The river's highest block. */
    private final int water;
    private final Map<BlockPos, List<AABB>> shapes = new HashMap<>();
    private final Map<Long, int[]> floors = new HashMap<>();

    private LumbridgePockets(ServerLevel level, List<BoundingBox> boxes, int water) {
        this.level = level;
        this.boxes = boxes;
        this.water = water;
        low = water - 1;
        high = boxes.stream().mapToInt(BoundingBox::maxY).max().orElseThrow() + 2;
    }

    /** Fails if there is one. `local` tells where a block is in the building, for the message. */
    static void check(QaServerContext q, ServerLevel level, List<BoundingBox> boxes, BlockPos start, int water, UnaryOperator<BlockPos> local) {
        LumbridgePockets search = new LumbridgePockets(level, boxes, water);
        Place from = new Place(start.getX() * 2 + 1, start.getZ() * 2 + 1, start.getY() * 16);
        QaServerContext.check(search.covers(from.x, from.z) && search.isFree(from.x, from.z, from.y(), from.y() + TALL), "no place to start at " + start);
        Map<Place, List<Place>> plainlyFrom = new HashMap<>();
        Map<Place, List<Place>> jumpingFrom = new HashMap<>();
        Set<Place> all = search.explore(from, plainlyFrom, jumpingFrom);
        Set<Place> safe = new HashSet<>(Set.of(from));
        all.stream().filter(search::isOutside).forEach(safe::add);
        QaServerContext.check(all.size() > 1_500 && safe.size() > 20, "only " + all.size() + " places, and " + safe.size() + " outside");
        Set<BlockPos> steep = left(all, back(safe, plainlyFrom), local);
        Set<BlockPos> pockets = left(all, back(safe, jumpingFrom), local);
        q.note(all.size() + " places to stand, " + steep.size() + " blocks that one has to jump out of: " + steep.stream().limit(30).map(BlockPos::toShortString).toList());
        QaServerContext.check(pockets.isEmpty(), "no way out of " + pockets.size() + " blocks: " + pockets.stream().limit(40).map(BlockPos::toShortString).toList());
    }

    /** The blocks to which one gets from a place, and back from there, with steps and jumps of one block up and down: no leap and no fall. */
    static Set<BlockPos> walked(ServerLevel level, BoundingBox box, BlockPos start, UnaryOperator<BlockPos> local) {
        LumbridgePockets search = new LumbridgePockets(level, List.of(box), box.minY());
        Place from = new Place(start.getX() * 2 + 1, start.getZ() * 2 + 1, start.getY() * 16);
        Set<Place> seen = new HashSet<>(Set.of(from));
        Queue<Place> next = new ArrayDeque<>(seen);
        for (int i = 0; i < MOST && !next.isEmpty(); i++) {
            Place here = next.remove();
            for (int[] side : SIDES) {
                for (Place to : search.steps(here, side)) {
                    if (Math.abs(to.y() - here.y()) <= JUMP && seen.add(to)) {
                        next.add(to);
                    }
                }
            }
        }
        Set<BlockPos> blocks = new HashSet<>();
        seen.forEach(place -> blocks.add(local.apply(place.block())));
        return blocks;
    }

    private static Set<BlockPos> left(Set<Place> all, Set<Place> good, UnaryOperator<BlockPos> local) {
        Set<BlockPos> left = new TreeSet<>();
        all.stream().filter(place -> !good.contains(place)).forEach(place -> left.add(local.apply(place.block())));
        return left;
    }

    /** All places that one gets to, and for each those from which one gets there directly, with steps alone and with jumps as well. */
    private Set<Place> explore(Place start, Map<Place, List<Place>> plainlyFrom, Map<Place, List<Place>> jumpingFrom) {
        Set<Place> seen = new HashSet<>(Set.of(start));
        Queue<Place> next = new ArrayDeque<>(seen);
        for (BoundingBox box : boxes) {
            for (BlockPos column : BlockPos.betweenClosed(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ())) {
                int x = column.getX() * 2 + 1;
                int z = column.getZ() * 2 + 1;
                if (column.getX() == box.minX() || column.getX() == box.maxX() || column.getZ() == box.minZ() || column.getZ() == box.maxZ()) {
                    enter(new Place(x, z, 0), seen, next);
                }
            }
        }
        for (int i = 0; i < MOST && !next.isEmpty(); i++) {
            Place from = next.remove();
            for (int[] side : SIDES) {
                for (Place to : steps(from, side)) {
                    double rise = to.y() - from.y();
                    (rise <= STEP ? List.of(plainlyFrom, jumpingFrom) : List.of(jumpingFrom)).forEach(map -> map.computeIfAbsent(to, key -> new ArrayList<>()).add(from));
                    if (seen.add(to)) {
                        next.add(to);
                    }
                }
                for (Place to : leaps(from, side)) {
                    if (seen.add(to)) {
                        next.add(to);
                    }
                }
            }
        }
        QaServerContext.check(next.isEmpty(), "more than " + MOST + " places");
        return seen;
    }

    /** Comes from the land or the river outside. */
    private void enter(Place column, Set<Place> seen, Queue<Place> next) {
        for (int height : floors(column.x, column.z)) {
            Place place = new Place(column.x, column.z, height);
            if (isOutside(place) && height <= (water + 9) * 16 && seen.add(place)) {
                next.add(place);
            }
        }
    }

    private static Set<Place> back(Set<Place> safe, Map<Place, List<Place>> before) {
        Set<Place> seen = new HashSet<>(safe);
        Queue<Place> next = new ArrayDeque<>(safe);
        for (int i = 0; i < MOST && !next.isEmpty(); i++) {
            for (Place from : before.getOrDefault(next.remove(), List.of())) {
                if (seen.add(from)) {
                    next.add(from);
                }
            }
        }
        return seen;
    }

    /** At the edge of the building, where the land or the river goes on. */
    private boolean isOutside(Place place) {
        for (int[] side : SIDES) {
            if (!covers(place.x + side[0] * 2, place.z + side[1] * 2) && isFree(place.x, place.z, place.y(), place.y() + 12)) {
                return true;
            }
        }
        return false;
    }

    private boolean covers(int x, int z) {
        int blockX = Math.floorDiv(x, 2);
        int blockZ = Math.floorDiv(z, 2);
        return boxes.stream().anyMatch(box -> box.intersects(blockX, blockZ, blockX, blockZ));
    }

    /** Half a block on: up a step or a jump, or down to the first floor. */
    private List<Place> steps(Place from, int[] side) {
        List<Place> places = new ArrayList<>();
        int x = from.x + side[0];
        int z = from.z + side[1];
        if (!covers(x, z)) {
            return places;
        }
        for (int height : floors(x, z)) {
            double y = height / 16.0;
            boolean isUp = y > from.y();
            if (y - from.y() <= JUMP && (isUp ? isFree(from.x, from.z, from.y(), y + TALL) : isFree(x, z, y, from.y() + TALL))) {
                places.add(new Place(x, z, height));
            }
        }
        return places;
    }

    /** Over a gap, to whatever lies below the leap. */
    private List<Place> leaps(Place from, int[] side) {
        List<Place> places = new ArrayList<>();
        double y = from.y() + JUMP;
        for (int i = 1; i <= LEAP && isFree(from.x, from.z, from.y(), y + TALL); i++) {
            int x = from.x + side[0] * i;
            int z = from.z + side[1] * i;
            if (!covers(x, z) || !isFree(x, z, y, y + TALL)) {
                break;
            }
            for (int height : floors(x, z)) {
                if (i > 1 && height / 16.0 <= y && isFree(x, z, height / 16.0, y)) {
                    places.add(new Place(x, z, height));
                }
            }
        }
        return places;
    }

    /** The heights at which one can stand or swim there. */
    private int[] floors(int x, int z) {
        return floors.computeIfAbsent((long) x << 32 | z & 0xffffffffL, key -> {
            TreeSet<Integer> found = new TreeSet<>();
            BlockPos surface = new BlockPos(Math.floorDiv(x, 2), water, Math.floorDiv(z, 2));
            double swim = water + 1 - FLOAT;
            boolean isWet = level.getFluidState(surface).is(FluidTags.WATER) && isFree(x, z, swim, swim + TALL);
            if (isWet) {
                found.add((int) Math.floor(swim * 16));
            }
            for (int y = low; y <= high; y++) {
                for (AABB box : around(x, z, y)) {
                    boolean isDry = !isWet || box.maxY > water + 1;
                    if (isDry && box.maxY <= high && isFree(x, z, box.maxY, box.maxY + TALL)) {
                        found.add((int) Math.round(box.maxY * 16));
                    }
                }
            }
            return found.stream().mapToInt(Integer::intValue).toArray();
        });
    }

    private boolean isFree(int x, int z, double from, double to) {
        for (int y = (int) Math.floor(from) - 1; y <= (int) Math.floor(to); y++) {
            for (AABB box : around(x, z, y)) {
                if (box.maxY > from + TINY && box.minY < to - TINY) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The boxes of one layer that reach under or into someone there. */
    private List<AABB> around(int x, int z, int y) {
        List<AABB> found = new ArrayList<>();
        double midX = x / 2.0;
        double midZ = z / 2.0;
        for (int blockX = (int) Math.floor(midX - HALF_WIDTH); blockX <= (int) Math.floor(midX + HALF_WIDTH); blockX++) {
            for (int blockZ = (int) Math.floor(midZ - HALF_WIDTH); blockZ <= (int) Math.floor(midZ + HALF_WIDTH); blockZ++) {
                for (AABB box : shape(new BlockPos(blockX, y, blockZ))) {
                    if (box.maxX > midX - HALF_WIDTH && box.minX < midX + HALF_WIDTH && box.maxZ > midZ - HALF_WIDTH && box.minZ < midZ + HALF_WIDTH) {
                        found.add(box);
                    }
                }
            }
        }
        return found;
    }

    private List<AABB> shape(BlockPos pos) {
        return shapes.computeIfAbsent(pos, at -> level.getBlockState(at).getCollisionShape(level, at).toAabbs().stream().map(box -> box.move(at)).toList());
    }
}
