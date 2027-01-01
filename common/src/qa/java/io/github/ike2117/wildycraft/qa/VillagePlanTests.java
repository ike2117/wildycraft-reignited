package io.github.ike2117.wildycraft.qa;

import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

/**
 * What the mod's plan of a village does if the game does not take a piece that the plan has allowed. The game does so where a building of another mod stands, such
 * as a waystone, of which the plan does not hear. Server-safe.
 */
final class VillagePlanTests {
    private static final String PLAN = "io.github.ike2117.wildycraft.world.VillagePlan";
    private static final String GROUND = "io.github.ike2117.wildycraft.world.GroundCells";
    private static final int SIZE = 7;
    private static final int REACH = 112;
    private static final int VILLAGES = 2;

    /** A piece as the game offers it. */
    private record Offer(StructurePoolElement element, BlockPos pos, Rotation rotation) {
        static Offer of(PoolElementStructurePiece piece) {
            return new Offer(piece.getElement(), piece.getPosition(), piece.getRotation());
        }

        BoundingBox box(ServerLevel level) {
            return element.getBoundingBox(level.getStructureManager(), pos, rotation);
        }
    }

    /** The plan of a village that is joined by hand. */
    private record Plan(ServerLevel level, Object plan) {
        static Plan of(ServerLevel level, GielinorVillage village) throws ReflectiveOperationException {
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            Object ground = QaReflect.make(GROUND, generator, level.getChunkSource().randomState(), level);
            BlockPos middle = village.square().box().getCenter();
            return new Plan(level, QaReflect.make(PLAN, ground, generator.getSeaLevel(), village.kind().shrine.piece(), SIZE, middle, REACH));
        }

        Plan joinsTo(Offer piece) throws ReflectiveOperationException {
            QaReflect.call(plan, "joinsTo", piece.element(), piece.box(level), piece.pos(), piece.rotation());
            return this;
        }

        boolean takes(Offer piece) throws ReflectiveOperationException {
            return (boolean) QaReflect.call(plan, "takes", piece.element(), level.getStructureManager(), piece.box(level), piece.pos(), piece.rotation());
        }

        int pieces() throws ReflectiveOperationException {
            return ((List<?>) QaReflect.get(plan, "placed")).size();
        }
    }

    private VillagePlanTests() {
    }

    static void retries(QaServerContext q) {
        int[] tried = new int[3];
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            for (VillageKind kind : VillageKind.values()) {
                for (GielinorVillage village : GielinorVillage.closest(level, kind, VILLAGES, GielinorVillage::hasMostHouses)) {
                    look(level, village, tried);
                }
            }
        });
        q.note(tried[0] + " houses were offered where another was not taken, and " + tried[1] + " of them fit. " + tried[2] + " times a plot was left empty");
        QaServerContext.check(tried[1] > 0 && tried[2] > 0, "too few houses to tell");
    }

    private static void look(ServerLevel level, GielinorVillage village, int[] tried) throws ReflectiveOperationException {
        List<PoolElementStructurePiece> lanes = village.lanes().stream().filter(lane -> isJoinedTo(lane, village.square().piece())).toList();
        QaServerContext.check(lanes.size() > 1, "only " + lanes.size() + " lanes at the square of " + village.spot());
        for (GielinorVillage.House house : village.houses()) {
            PoolElementStructurePiece lane = lanes.stream().filter(each -> isJoinedTo(house.piece(), each)).findFirst().orElse(null);
            if (lane == null) {
                continue;
            }
            for (GielinorVillage.House other : village.houses()) {
                if (house.name().equals(other.name())) {
                    continue;
                }
                Offer instead = instead(level, Offer.of(house.piece()), other.piece().getElement());
                boolean fits = start(level, village, lane).takes(instead);
                Plan plan = start(level, village, lane);
                QaServerContext.check(plan.takes(Offer.of(house.piece())), "the plan does not allow " + house.name() + ", which the village has");
                QaServerContext.equal(plan.takes(instead), fits, "whether " + other.name() + " fits where " + house.name() + " was not taken");
                QaServerContext.check(!plan.takes(Offer.of(house.piece())), house.name() + " is allowed again where it was not taken");
                tried[0]++;
                tried[1] += fits ? 1 : 0;
            }
            for (PoolElementStructurePiece next : lanes) {
                PoolElementStructurePiece later = next == lane ? null : village.houses().stream().map(GielinorVillage.House::piece).filter(piece -> isJoinedTo(piece, next)).findFirst().orElse(null);
                if (later != null) {
                    forgets(level, village, List.of(lane, next), List.of(house.piece(), later));
                    tried[2]++;
                }
            }
        }
    }

    /** If the plot at the first lane stays empty instead, the plan hears of that once the game has gone on to the house at the second. */
    private static void forgets(ServerLevel level, GielinorVillage village, List<PoolElementStructurePiece> lanes, List<PoolElementStructurePiece> houses)
            throws ReflectiveOperationException {
        Plan plan = Plan.of(level, village).joinsTo(Offer.of(village.square().piece()));
        QaServerContext.check(plan.takes(Offer.of(lanes.get(0))) && plan.takes(Offer.of(lanes.get(1))), "the plan does not allow the lanes at the square");
        for (int i = 0; i < lanes.size(); i++) {
            plan.joinsTo(Offer.of(lanes.get(i)));
            QaServerContext.check(plan.takes(Offer.of(houses.get(i))), "the plan does not allow a house that the village has");
        }
        QaServerContext.equal(plan.pieces(), 5, "pieces with both houses");
        plan.joinsTo(Offer.of(houses.get(1)));
        QaServerContext.equal(plan.pieces(), 4, "pieces without the first house");
    }

    /** With the square and one lane, to which others are joined next. */
    private static Plan start(ServerLevel level, GielinorVillage village, PoolElementStructurePiece lane) throws ReflectiveOperationException {
        Plan plan = Plan.of(level, village).joinsTo(Offer.of(village.square().piece()));
        QaServerContext.check(plan.takes(Offer.of(lane)), "the plan does not allow a lane that the village has");
        return plan.joinsTo(Offer.of(lane));
    }

    /** Another house with its door where that of one is. */
    private static Offer instead(ServerLevel level, Offer house, StructurePoolElement other) throws ReflectiveOperationException {
        Object door = door(level, house.element(), house.rotation());
        for (Rotation rotation : Rotation.values()) {
            Object joint = door(level, other, rotation);
            if (way(joint) == way(door)) {
                return new Offer(other, house.pos().offset(pos(door)).subtract(pos(joint)), rotation);
            }
        }
        throw new AssertionError("no door looks " + way(door));
    }

    /** The one joint of a house that is level, if it lay at the origin. */
    private static Object door(ServerLevel level, StructurePoolElement house, Rotation rotation) throws ReflectiveOperationException {
        return Objects.requireNonNull(((List<?>) QaReflect.call(house, "joints", level.getStructureManager(), rotation)).get(0));
    }

    private static BlockPos pos(Object joint) throws ReflectiveOperationException {
        return (BlockPos) QaReflect.call(joint, "pos");
    }

    private static Direction way(Object joint) throws ReflectiveOperationException {
        return (Direction) QaReflect.call(joint, "way");
    }

    private static boolean isJoinedTo(PoolElementStructurePiece piece, PoolElementStructurePiece older) {
        JigsawJunction to = piece.getJunctions().get(0);
        return older.getBoundingBox().intersects(to.getSourceX(), to.getSourceZ(), to.getSourceX(), to.getSourceZ());
    }
}
