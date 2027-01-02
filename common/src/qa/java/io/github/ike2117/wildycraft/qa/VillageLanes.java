package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Whether one can walk along the lanes of a village that stands, up as well as down, and whether their steps are joined. Where the lanes are is known from their templates, and not from what
 * was built. {@link VillageStepTests} tries the steps on land of every shape. Server-safe.
 */
final class VillageLanes {
    /** One jumps up on a block. */
    private static final double JUMP = 1;
    private static final int DEEPEST = 16;
    /** So many villages of the usual test world are looked at. The desert and the north have cliffs, but not beside each of their villages. */
    private static final int VILLAGES = 3;
    private static final int VILLAGES_BY_CLIFFS = 4;
    /** Or a part of the columns of a small village. */
    private static final int FEWEST_RISES = 80;
    private static final int COLUMNS_FOR_RISE = 15;

    /** One column of a lane: the height of what one stands on there, that of the land below, and the stair on it, or null. */
    private record Column(int top, int land, BlockState stair) {
        /** How high it is a quarter of a block from its middle, both ways. */
        double at(double x, double z) {
            return stair == null || isHigh(x, z) ? top : top - 0.5;
        }

        private boolean isHigh(double x, double z) {
            Direction way = stair.getValue(StairBlock.FACING);
            Direction right = way.getClockWise();
            boolean isFront = x * way.getStepX() + z * way.getStepZ() > 0;
            boolean isRight = x * right.getStepX() + z * right.getStepZ() > 0;
            return switch (stair.getValue(StairBlock.SHAPE)) {
                case STRAIGHT -> isFront;
                case INNER_LEFT -> isFront || !isRight;
                case INNER_RIGHT -> isFront || isRight;
                case OUTER_LEFT -> isFront && !isRight;
                case OUTER_RIGHT -> isFront && isRight;
            };
        }

        /** The height of the lane itself, on which the stair lies. */
        int level() {
            return stair == null ? top : top - 1;
        }

        /** Its height at one end of its edge to the next column. */
        double edge(Direction way, double aside) {
            return at(0.25 * way.getStepX() + aside * way.getStepZ(), 0.25 * way.getStepZ() + aside * way.getStepX());
        }

        /** Whether the edge to the next column has a notch: steps side by side have to go on in each other, and one that leads up has to be as high there as what it leads to. */
        boolean isJoined(Column to, Direction way) {
            if (to.level() > level()) {
                return isHighTo(way, 0.25) && isHighTo(way, -0.25);
            }
            Direction back = way.getOpposite();
            return to.level() < level() || isHighTo(way, 0.25) == to.isHighTo(back, -0.25) && isHighTo(way, -0.25) == to.isHighTo(back, 0.25);
        }

        private boolean isHighTo(Direction way, double aside) {
            return stair != null && edge(way, aside) == top;
        }

        /** How far up one has to get into the column beside it, at the better half of the edge between them. */
        double rise(Column to, Direction way) {
            double least = Double.MAX_VALUE;
            for (double aside = -0.25; aside <= 0.25; aside += 0.5) {
                least = Math.min(least, to.edge(way.getOpposite(), -aside) - edge(way, aside));
            }
            return least;
        }
    }

    /**
     * What was found in one village: columns of its lanes, how often one rises from one to the next, by how much the land itself does at most, where
     * that is too much to walk, and the houses that one does not get out of at their front. Then where steps are not joined, those that the game would give another
     * shape as soon as something beside them changes, and holes in them.
     */
    private record Found(int columns, int rises, int steepest, List<String> unwalkable, List<String> shut, List<String> notches, List<String> loose, List<String> holes) {
    }

    private VillageLanes() {
    }

    static void misthalin(QaServerContext q) {
        walkable(q, VillageKind.MISTHALIN);
    }

    static void kharidian(QaServerContext q) {
        walkable(q, VillageKind.KHARIDIAN);
    }

    static void fremennik(QaServerContext q) {
        walkable(q, VillageKind.FREMENNIK);
    }

    static void morytania(QaServerContext q) {
        walkable(q, VillageKind.MORYTANIA);
    }

    private static void walkable(QaServerContext q, VillageKind kind) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        int number = kind == VillageKind.MISTHALIN ? VILLAGES : VILLAGES_BY_CLIFFS;
        for (GielinorVillage village : q.server(() -> GielinorVillage.closest(level, kind, number, any -> true))) {
            try (GielinorChunks chunks = GielinorChunks.finished(q, village.spot(), village.reach())) {
                Found found = q.server(() -> look(level, village));
                q.note(found.rises() + " rises, the steepest of " + found.steepest() + " blocks, in " + found.columns() + " columns of the lanes at " + village.spot());
                QaServerContext.check(found.rises() > Math.min(FEWEST_RISES, found.columns() / COLUMNS_FOR_RISE), "the lanes hardly rise at all");
                QaServerContext.check(found.unwalkable().isEmpty(), found.unwalkable().size() + " steps of the lanes at " + village.spot() + " are too high: " + found.unwalkable());
                QaServerContext.check(found.shut().isEmpty(), "the lane is too high before " + found.shut());
                QaServerContext.check(found.notches().isEmpty(), found.notches().size() + " steps are not joined: " + found.notches());
                QaServerContext.check(found.loose().isEmpty(), found.loose().size() + " stairs do not suit those beside them: " + found.loose());
                QaServerContext.check(found.holes().isEmpty(), found.holes().size() + " holes in the steps: " + found.holes());
            }
        }
    }

    private static Found look(ServerLevel level, GielinorVillage village) {
        Map<BlockPos, Column> lanes = new TreeMap<>();
        for (BlockPos at : columns(level, village)) {
            lanes.put(at, column(level, village.kind().lanes, at.getX(), at.getZ()));
        }
        QaServerContext.check(!lanes.isEmpty(), "the lanes of the village have no track");
        List<String> unwalkable = new ArrayList<>();
        int rises = 0;
        int steepest = 0;
        for (Map.Entry<BlockPos, Column> each : lanes.entrySet()) {
            Column from = each.getValue();
            for (Direction way : Direction.Plane.HORIZONTAL) {
                Column to = lanes.get(each.getKey().relative(way));
                if (to == null || to.top() <= from.top()) {
                    continue;
                }
                rises++;
                steepest = Math.max(steepest, to.land() - from.land());
                if (from.rise(to, way) > JUMP) {
                    unwalkable.add(each.getKey().atY(from.top()).toShortString() + " " + way + " to " + to.top() + " (land " + from.land() + " to " + to.land() + ")");
                }
            }
        }
        return new Found(lanes.size(), rises, steepest, unwalkable, shut(village, lanes), notches(lanes), loose(level, lanes), holes(level, lanes));
    }

    /** Where the lanes are: their track, and the columns that it leaves out but touches on two sides, or that then still lie between two, unless something stands there. They are to be steps as well where the lane rises. */
    private static Set<BlockPos> columns(ServerLevel level, GielinorVillage village) {
        VillageKind.Lanes kind = village.kind().lanes;
        Set<BlockPos> track = new TreeSet<>();
        Set<BlockPos> taken = new TreeSet<>();
        for (PoolElementStructurePiece piece : village.lanes()) {
            track.addAll(drawn(level, village, piece, kind.track()));
            taken.addAll(drawn(level, village, piece, kind.goods()));
            taken.addAll(drawn(level, village, piece, List.of(village.kind().lamp.foot())));
        }
        List<BoundingBox> rigid = village.pieces().stream().filter(piece -> piece.getElement().getProjection() == StructureTemplatePool.Projection.RIGID)
                .map(StructurePiece::getBoundingBox).toList();
        Set<BlockPos> free = new TreeSet<>();
        for (PoolElementStructurePiece piece : village.lanes()) {
            BoundingBox box = piece.getBoundingBox();
            BlockPos.betweenClosed(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ()).forEach(each -> free.add(each.immutable()));
        }
        free.removeIf(each -> taken.contains(each) || rigid.stream().anyMatch(box -> box.intersects(each.getX(), each.getZ(), each.getX(), each.getZ())));
        Set<BlockPos> touched = new TreeSet<>(track);
        free.stream().filter(each -> Direction.Plane.HORIZONTAL.stream().filter(way -> track.contains(each.relative(way))).count() > 1).forEach(touched::add);
        Set<BlockPos> columns = new TreeSet<>(touched);
        free.stream().filter(each -> isBetween(touched, each, Direction.EAST) || isBetween(touched, each, Direction.SOUTH)).forEach(columns::add);
        return columns;
    }

    private static boolean isBetween(Set<BlockPos> columns, BlockPos at, Direction way) {
        return columns.contains(at.relative(way)) && columns.contains(at.relative(way.getOpposite()));
    }

    /** The columns where a piece's template has one of some blocks. */
    static List<BlockPos> drawn(ServerLevel level, GielinorVillage village, PoolElementStructurePiece piece, List<Block> blocks) {
        StructureTemplate template = level.getStructureManager().getOrCreate(WildycraftMod.id(village.kind().id + "/" + GielinorVillage.name(piece)));
        StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(piece.getRotation());
        return blocks.stream().flatMap(block -> template.filterBlocks(piece.getPosition(), turned, block).stream()).map(found -> found.pos().atY(0)).toList();
    }

    private static List<String> notches(Map<BlockPos, Column> lanes) {
        List<String> notches = new ArrayList<>();
        lanes.forEach((at, from) -> {
            for (Direction way : Direction.Plane.HORIZONTAL) {
                Column to = lanes.get(at.relative(way));
                if (to != null && !from.isJoined(to, way)) {
                    notches.add(at.atY(from.top()).toShortString() + " " + way);
                }
            }
        });
        return notches;
    }

    /** A corner at the edge of a lane may have no stair beside it that the game would keep it for, whichever way it is made. Those are left out. */
    private static List<String> loose(ServerLevel level, Map<BlockPos, Column> lanes) {
        List<String> loose = new ArrayList<>();
        lanes.forEach((at, column) -> {
            BlockPos pos = at.atY(column.top() - 1);
            if (column.stair() != null && !isKept(level, pos, column.stair()) && isKept(level, pos, turned(column.stair()))) {
                loose.add(pos.toShortString() + " " + column.stair());
            }
        });
        return loose;
    }

    private static boolean isKept(ServerLevel level, BlockPos pos, BlockState stair) {
        return Block.updateFromNeighbourShapes(stair, level, pos) == stair;
    }

    /** The other stair that looks the same: each corner can be made in two ways. */
    static BlockState turned(BlockState stair) {
        Direction way = stair.getValue(StairBlock.FACING);
        return switch (stair.getValue(StairBlock.SHAPE)) {
            case STRAIGHT -> stair;
            case INNER_LEFT -> stair.setValue(StairBlock.FACING, way.getCounterClockWise()).setValue(StairBlock.SHAPE, StairsShape.INNER_RIGHT);
            case INNER_RIGHT -> stair.setValue(StairBlock.FACING, way.getClockWise()).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
            case OUTER_LEFT -> stair.setValue(StairBlock.FACING, way.getCounterClockWise()).setValue(StairBlock.SHAPE, StairsShape.OUTER_RIGHT);
            case OUTER_RIGHT -> stair.setValue(StairBlock.FACING, way.getClockWise()).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        };
    }

    /** Single columns that the track leaves out between two that are raised, with the land far below. */
    private static List<String> holes(ServerLevel level, Map<BlockPos, Column> lanes) {
        List<String> holes = new ArrayList<>();
        lanes.forEach((at, one) -> {
            for (Direction way : List.of(Direction.EAST, Direction.SOUTH)) {
                BlockPos gap = at.relative(way);
                Column other = lanes.get(at.relative(way, 2));
                if (lanes.containsKey(gap) || other == null || one.top() <= one.land() || other.top() <= other.land()) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gap.getX(), gap.getZ());
                if (top < Math.min(one.top(), other.top()) - 1) {
                    holes.add(gap.atY(top).toShortString());
                }
            }
        });
        return holes;
    }

    /** Houses with a lane right before them that is nowhere low enough to step up on from their ground. */
    private static List<String> shut(GielinorVillage village, Map<BlockPos, Column> lanes) {
        List<String> shut = new ArrayList<>();
        for (GielinorVillage.House house : village.houses()) {
            BoundingBox box = house.box();
            int floor = box.minY() + 1;
            List<Column> before = new ArrayList<>();
            lanes.forEach((at, column) -> {
                int away = Math.max(box.minX() - at.getX(), at.getX() - box.maxX());
                int aside = Math.max(box.minZ() - at.getZ(), at.getZ() - box.maxZ());
                if (Math.max(away, aside) == 1 && Math.min(away, aside) <= 0) {
                    before.add(column);
                }
            });
            if (!before.isEmpty() && before.stream().allMatch(column -> column.top() - floor > JUMP && column.land() - floor <= JUMP)) {
                shut.add(house.name() + " at " + box.getCenter().toShortString() + ", whose ground is at " + floor);
            }
        }
        return shut;
    }

    /** From above, past the lamps and whatever grows. */
    private static Column column(ServerLevel level, VillageKind.Lanes kind, int x, int z) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        for (int y = top - 1; y > top - DEEPEST - 1; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (state.is(kind.stairs())) {
                return new Column(y + 1, land(level, kind, pos), state);
            }
            if (state.is(kind.stone())) {
                return new Column(y + 1, land(level, kind, pos.above()), null);
            }
            if (kind.isGround(state) || !state.getFluidState().isEmpty()) {
                return new Column(y + 1, y + 1, null);
            }
        }
        throw new AssertionError("no ground at " + x + ", " + z);
    }

    /** The first free block over the land below the stones that a lane is raised with. */
    private static int land(ServerLevel level, VillageKind.Lanes kind, BlockPos top) {
        int stones = 0;
        while (stones < DEEPEST && level.getBlockState(top.below(stones + 1)).is(kind.stone())) {
            stones++;
        }
        return top.getY() - stones;
    }
}
