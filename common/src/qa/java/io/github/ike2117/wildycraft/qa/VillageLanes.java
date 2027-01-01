package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Whether one can walk along the lanes of a village that stands, up as well as down. Where the lanes are is known from their templates, and not from what
 * was built. Server-safe.
 */
final class VillageLanes {
    /** One jumps up on a block. */
    private static final double JUMP = 1;
    private static final int DEEPEST = 16;
    /** So many villages of the usual test world are looked at. The desert and the north have cliffs, but not beside each of their villages. */
    private static final int VILLAGES = 3;
    private static final int VILLAGES_BY_CLIFFS = 4;
    /** Or a tenth of the columns of a small village. */
    private static final int FEWEST_RISES = 100;

    /** One column of a lane: the height of what one stands on there, that of the land below, and which way a stair on it leads up, or null. */
    private record Column(int top, int land, Direction stair) {
        /** How high it is a quarter of a block from its middle, both ways. */
        double at(double x, double z) {
            return stair == null || x * stair.getStepX() + z * stair.getStepZ() > 0 ? top : top - 0.5;
        }

        /** How far up one has to get into the column beside it, at the better half of the edge between them. */
        double rise(Column to, Direction way) {
            double least = Double.MAX_VALUE;
            for (double aside = -0.25; aside <= 0.25; aside += 0.5) {
                double x = 0.25 * way.getStepX() + aside * way.getStepZ();
                double z = 0.25 * way.getStepZ() + aside * way.getStepX();
                least = Math.min(least, to.at(aside * way.getStepZ() - 0.25 * way.getStepX(), aside * way.getStepX() - 0.25 * way.getStepZ()) - at(x, z));
            }
            return least;
        }
    }

    /**
     * What was found in one village: columns of its lanes, how often one rises from one to the next, by how much the land itself does at most, where
     * that is too much to walk, and the houses that one does not get out of at their front.
     */
    private record Found(int columns, int rises, int steepest, List<String> unwalkable, List<String> shut) {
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

    private static void walkable(QaServerContext q, VillageKind kind) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        int number = kind == VillageKind.MISTHALIN ? VILLAGES : VILLAGES_BY_CLIFFS;
        for (GielinorVillage village : q.server(() -> GielinorVillage.closest(level, kind, number, any -> true))) {
            try (GielinorChunks chunks = GielinorChunks.finished(q, village.spot(), village.reach())) {
                Found found = q.server(() -> look(level, village));
                q.note(found.rises() + " rises, the steepest of " + found.steepest() + " blocks, in " + found.columns() + " columns of the lanes at " + village.spot());
                QaServerContext.check(found.rises() > Math.min(FEWEST_RISES, found.columns() / 10), "the lanes hardly rise at all");
                QaServerContext.check(found.unwalkable().isEmpty(), found.unwalkable().size() + " steps of the lanes at " + village.spot() + " are too high: " + found.unwalkable());
                QaServerContext.check(found.shut().isEmpty(), "the lane is too high before " + found.shut());
            }
        }
    }

    private static Found look(ServerLevel level, GielinorVillage village) {
        Map<BlockPos, Column> lanes = new TreeMap<>();
        for (PoolElementStructurePiece piece : village.lanes()) {
            StructureTemplate template = level.getStructureManager().getOrCreate(WildycraftMod.id(village.kind().id + "/" + GielinorVillage.name(piece)));
            StructurePlaceSettings turned = new StructurePlaceSettings().setRotation(piece.getRotation());
            village.kind().lanes.track().stream().flatMap(track -> template.filterBlocks(piece.getPosition(), turned, track).stream())
                    .forEach(block -> lanes.put(new BlockPos(block.pos().getX(), 0, block.pos().getZ()), column(level, village.kind().lanes, block.pos().getX(), block.pos().getZ())));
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
        return new Found(lanes.size(), rises, steepest, unwalkable, shut(village, lanes));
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
                return new Column(y + 1, land(level, kind, pos), state.getValue(StairBlock.FACING));
            }
            if (state.is(kind.stone())) {
                return new Column(y + 1, land(level, kind, pos.above()), null);
            }
            if (kind.isGround(state.getBlock()) || !state.getFluidState().isEmpty()) {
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
