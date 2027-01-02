package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

/**
 * Whether the path of Morytania's villages stays as it was made. It is of concrete powder, which falls where nothing holds it and hardens beside water, but not before
 * something next to it changes. So in many villages that stand, something does. Server-safe.
 */
final class VillagePathTests {
    private static final Block PATH = Blocks.GRAY_CONCRETE_POWDER;
    private static final Block HARDENED = Blocks.GRAY_CONCRETE;
    private static final int VILLAGES = 16;
    private static final int QUICK_VILLAGES = 8;
    /** In each village. The square alone has more. */
    private static final int FEWEST = 60;
    /** So far below the highest block of a column its path is looked for: past roofs and trees, and to the bottom of a ravine. */
    private static final int DEEPEST = 80;
    /** Gravel that may itself fall is looked through so far down. */
    private static final int LOOSE = 16;
    /** Water that flows out of the ground beside a path gets there meanwhile. */
    private static final int WAIT = 200;
    /** No spring is so close to a piece. They keep 16 blocks away, but the chunks that are looked at do not reach that far everywhere. */
    private static final int DRY = 12;
    /** A spring has rock on so many sides of these. */
    private static final int ROCKS = 4;
    private static final List<Direction> SPRING_SIDES = List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN);

    /** What was found in one village: all blocks of its path, those that lie over nothing firm, those by water and those that have hardened. */
    private record Found(Set<BlockPos> path, List<String> loose, List<String> wet, List<String> hard) {
        void check(String when) {
            QaServerContext.check(path.size() >= FEWEST, when + " there are only " + path.size() + " blocks of path");
            QaServerContext.check(loose.isEmpty(), when + " " + loose.size() + " blocks of path are over nothing firm: " + loose);
            QaServerContext.check(wet.isEmpty(), when + " " + wet.size() + " blocks of path touch water: " + wet);
            QaServerContext.check(hard.isEmpty(), when + " " + hard.size() + " blocks of path are hard: " + hard);
        }
    }

    private VillagePathTests() {
    }

    static void morytania(QaServerContext q) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        int number = q.spec.exhaustive() ? VILLAGES : QUICK_VILLAGES;
        int all = 0;
        int springs = 0;
        Map<String, Integer> replaced = new TreeMap<>();
        for (GielinorVillage village : q.server(() -> GielinorVillage.closest(level, VillageKind.MORYTANIA, number, any -> true))) {
            try (GielinorChunks chunks = GielinorChunks.ticking(q, village.spot(), village.reach())) {
                q.server(() -> nothingFalls(level, village));
                springs += q.server(() -> springs(level, village));
                Found before = q.server(() -> look(level, village));
                before.check("in the village at " + village.spot());
                all += before.path().size();
                q.server(() -> replaced(level, village, before.path(), replaced));
                q.server(() -> disturb(level, before.path()));
                q.ticks(WAIT);
                Found after = q.server(() -> look(level, village));
                after.check("after a while, in the village at " + village.spot());
                Set<BlockPos> gone = new TreeSet<>(before.path());
                gone.removeAll(after.path());
                QaServerContext.check(gone.isEmpty(), gone.size() + " blocks of path are gone from the village at " + village.spot() + ": " + gone);
            }
        }
        QaServerContext.check(springs > 0, "there are no springs around the villages either, so nothing shows that they keep off");
        q.note(springs + " springs are around the villages and none in them. " + all + " blocks of path hold in " + number + " villages. Other columns of their lanes have " + replaced + " instead");
    }

    /** What fell as soon as its chunk was there is not among the blocks that are looked at. Gravel does in the caves of any land. */
    private static void nothingFalls(ServerLevel level, GielinorVillage village) {
        List<String> places = new ArrayList<>();
        for (Entity each : level.getAllEntities()) {
            if (each instanceof FallingBlockEntity falling && falling.getBlockState().is(PATH)) {
                places.add(falling.getStartPos().toShortString());
            }
        }
        QaServerContext.check(places.isEmpty(), "at the village at " + village.spot() + " path falls from " + places);
    }

    /** Springs of water are made after the villages and flow later. None may be at one, however deep or high. Returns how many there are farther away. */
    private static int springs(ServerLevel level, GielinorVillage village) {
        GielinorMap.Spot middle = village.spot();
        int reach = village.reach();
        List<String> close = new ArrayList<>();
        int far = 0;
        for (BlockPos column : BlockPos.betweenClosed(middle.x() - reach, 0, middle.z() - reach, middle.x() + reach, 0, middle.z() + reach)) {
            int x = column.getX();
            int z = column.getZ();
            for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > level.dimensionType().minY(); y--) {
                if (!isSpring(level, column.atY(y))) {
                    continue;
                }
                boolean isClose = village.pieces().stream().map(PoolElementStructurePiece::getBoundingBox).anyMatch(box -> box.intersects(x - DRY, z - DRY, x + DRY, z + DRY));
                far += isClose ? 0 : 1;
                if (isClose) {
                    close.add(x + ", " + y + ", " + z);
                }
            }
        }
        QaServerContext.check(close.isEmpty(), close.size() + " springs are at the village at " + village.spot() + ": " + close);
        return far;
    }

    /** As the game places one: below stone, and with stone around it but for the one side that it flows out of. Water of a river has more beside it. */
    private static boolean isSpring(ServerLevel level, BlockPos pos) {
        if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getFluidState(pos).isSource() || !level.getBlockState(pos.above()).is(Blocks.STONE)) {
            return false;
        }
        int rocks = 0;
        for (Direction way : SPRING_SIDES) {
            if (level.getFluidState(pos.relative(way)).isSource()) {
                return false;
            }
            rocks += level.getBlockState(pos.relative(way)).is(Blocks.STONE) ? 1 : 0;
        }
        return rocks == ROCKS;
    }

    private static Found look(ServerLevel level, GielinorVillage village) {
        Found found = new Found(new TreeSet<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (PoolElementStructurePiece piece : village.pieces()) {
            BoundingBox box = piece.getBoundingBox();
            for (BlockPos column : BlockPos.betweenClosed(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ())) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
                for (int y = top; y > top - DEEPEST; y--) {
                    look(level, column.atY(y), found);
                }
            }
        }
        return found;
    }

    private static void look(ServerLevel level, BlockPos pos, Found found) {
        BlockState state = level.getBlockState(pos);
        if (state.is(HARDENED)) {
            found.hard().add(pos.toShortString());
        }
        if (!state.is(PATH)) {
            return;
        }
        found.path().add(pos);
        if (!isHeld(level, pos)) {
            found.loose().add(pos.toShortString() + " over " + QaServerContext.id(level.getBlockState(pos.below())));
        }
        for (Direction way : Direction.values()) {
            if (way != Direction.DOWN && level.getFluidState(pos.relative(way)).is(FluidTags.WATER)) {
                found.wet().add(pos.toShortString() + " " + way);
            }
        }
    }

    /** Whether what is below a block of path does not let it fall, nor falls itself. */
    private static boolean isHeld(ServerLevel level, BlockPos pos) {
        for (int i = 1; i <= LOOSE; i++) {
            BlockState below = level.getBlockState(pos.below(i));
            if (!(below.getBlock() instanceof FallingBlock)) {
                return below.isFaceSturdy(level, pos.below(i), Direction.UP);
            }
        }
        return false;
    }

    /** What is there instead where the templates have path but the village has none, by how often. It has to be one of the things that it is exchanged for, and not a hole that it fell into. */
    private static void replaced(ServerLevel level, GielinorVillage village, Set<BlockPos> path, Map<String, Integer> kinds) {
        Set<BlockPos> columns = new TreeSet<>();
        path.forEach(pos -> columns.add(pos.atY(0)));
        Set<BlockPos> drawn = new TreeSet<>();
        village.lanes().forEach(piece -> drawn.addAll(VillageLanes.drawn(level, village, piece, List.of(PATH))));
        drawn.removeAll(columns);
        VillageKind.Lanes lanes = village.kind().lanes;
        List<Block> known = List.of(Blocks.MUD, lanes.stone(), lanes.stairs(), lanes.boards().get());
        List<String> others = new ArrayList<>();
        for (BlockPos column : drawn) {
            BlockPos pos = below(level, column, village.kind().lamp);
            BlockState state = level.getBlockState(pos);
            boolean isOverWater = state.is(Blocks.MUD) && level.getFluidState(pos.below()).is(FluidTags.WATER);
            if (known.contains(state.getBlock()) && !isOverWater) {
                kinds.merge(QaServerContext.id(state), 1, Integer::sum);
            } else {
                others.add(pos.toShortString() + " " + QaServerContext.id(state));
            }
        }
        QaServerContext.check(others.isEmpty(), others.size() + " columns of the lanes at " + village.spot() + " have no path but " + others);
    }

    /** The highest block of a column but for the arms of lamps, and plants. */
    private static BlockPos below(ServerLevel level, BlockPos column, VillageKind.Lamp lamp) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1;
        for (int y = top; y > top - DEEPEST; y--) {
            BlockState state = level.getBlockState(column.atY(y));
            if (!state.getCollisionShape(level, column.atY(y)).isEmpty() && !state.is(lamp.post()) && !state.is(Blocks.LANTERN)) {
                return column.atY(y);
            }
        }
        return column.atY(top);
    }

    /** What the game does to a block when one beside it changes, on all sides of it at once. */
    private static void disturb(ServerLevel level, Set<BlockPos> path) {
        for (BlockPos pos : path) {
            BlockState state = level.getBlockState(pos);
            BlockState changed = Block.updateFromNeighbourShapes(state, level, pos);
            QaServerContext.check(changed == state, "the path at " + pos.toShortString() + " turns into " + QaServerContext.id(changed));
            level.updateNeighborsAt(pos, state.getBlock());
            level.scheduleTick(pos, state.getBlock(), 1);
            BlockState below = level.getBlockState(pos.below());
            if (below.getBlock() instanceof FallingBlock) {
                level.scheduleTick(pos.below(), below.getBlock(), 1);
            }
        }
    }
}
