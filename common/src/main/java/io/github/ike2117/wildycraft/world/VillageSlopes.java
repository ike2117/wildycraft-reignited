package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;

/**
 * Keeps a village of a land with cliffs on its own level, before anything is built. The game joins the pieces without a look at the land between them. It lets
 * lanes climb any cliff, and sets lanes and houses above each other there, which all come to lie on the same ground. See {@link VillageStyle#hasCliffs}.
 */
final class VillageSlopes {
    /** So far from where the land rises are lanes raised. What is as steep as a stair for longer than that cannot be climbed. */
    private static final int LONGEST = VillageLanes.LONGEST;
    /** A lane that would have to be raised by more than this to be climbed is none. */
    private static final int MOST_RAISED = 6;
    /** How much the ground may differ from what is known here: it is not looked at everywhere, and the game still smooths it for the village. */
    private static final int UNSURE = 2;
    /** The ground below lanes is looked at every so many blocks. */
    private static final int APART = 2;

    /** A place on a lane. */
    private record Place(int x, int z, int height) {
        /** Whether a lane from here to another place cannot be built, or only as a high wall. */
        boolean isTooSteep(Place to) {
            int away = Math.abs(x - to.x) + Math.abs(z - to.z);
            return Math.abs(height - to.height) - away > (away >= LONGEST ? -UNSURE : MOST_RAISED);
        }
    }

    private VillageSlopes() {
    }

    /** All pieces but the lanes that would have to climb a cliff, and whatever is only reached by those. The first piece is the square. */
    static List<StructurePiece> reached(GroundCells land, List<StructurePiece> pieces) {
        List<StructurePiece> reached = new ArrayList<>();
        List<Place> lanes = new ArrayList<>();
        for (int i = 0; i < pieces.size(); i++) {
            StructurePiece piece = pieces.get(i);
            if (i > 0 && !hasParent(reached, piece)) {
                continue;
            }
            if (!GielinorVillageStructure.isRigid(piece)) {
                List<Place> places = places(land, piece.getBoundingBox());
                if (isTooSteep(places, places) || isTooSteep(places, lanes)) {
                    continue;
                }
                lanes.addAll(places);
            }
            reached.add(piece);
        }
        return reached;
    }

    /**
     * Whether the piece that another was joined to is among some. The first junction of a piece is the one with that. It lies in the older piece, which has its
     * counterpart in the newer: as far down as that one is up.
     */
    private static boolean hasParent(List<StructurePiece> pieces, StructurePiece child) {
        if (!(child instanceof PoolElementStructurePiece part) || part.getJunctions().isEmpty()) {
            return true;
        }
        JigsawJunction to = part.getJunctions().get(0);
        for (StructurePiece piece : pieces) {
            if (isIn(piece.getBoundingBox(), to) && piece instanceof PoolElementStructurePiece older && older.getJunctions().stream()
                    .anyMatch(from -> from.getDeltaY() == -to.getDeltaY() && isIn(child.getBoundingBox(), from))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isIn(BoundingBox box, JigsawJunction junction) {
        return box.intersects(junction.getSourceX(), junction.getSourceZ(), junction.getSourceX(), junction.getSourceZ());
    }

    private static List<Place> places(GroundCells land, BoundingBox box) {
        List<Place> places = new ArrayList<>();
        for (int x = box.minX(); x <= box.maxX(); x += APART) {
            for (int z = box.minZ(); z <= box.maxZ(); z += APART) {
                places.add(new Place(x, z, land.height(x, z)));
            }
        }
        return places;
    }

    private static boolean isTooSteep(List<Place> places, List<Place> others) {
        for (Place place : places) {
            for (Place other : others) {
                if (place.isTooSteep(other)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether a house would stand on a lane, or a lane lead through it. */
    static boolean isOnLane(List<BoundingBox> lanes, BoundingBox house) {
        return lanes.stream().anyMatch(lane -> lane.intersects(house.minX(), house.minZ(), house.maxX(), house.maxZ()));
    }

    /**
     * Whether the lane at the front of a house may be raised above its ground by more than a block, as it goes on up a slope. Nobody could leave at the front.
     * Where the land itself is that high, the game digs the house free.
     */
    static boolean isBelowLane(GroundCells land, List<BoundingBox> lanes, StructurePiece house) {
        BoundingBox box = house.getBoundingBox();
        Direction front = house.getRotation().rotate(Direction.SOUTH);
        int x = (box.minX() + box.maxX()) / 2 + front.getStepX() * (box.getXSpan() / 2 + 1);
        int z = (box.minZ() + box.maxZ()) / 2 + front.getStepZ() * (box.getZSpan() / 2 + 1);
        int highest = box.minY() + 2;
        if (land.height(x, z) > highest) {
            return false;
        }
        return lanes.stream().anyMatch(lane -> isRaised(land, lane, x, z, highest));
    }

    /** Whether the land below a lane is so high that the lane is raised above a height at a place. */
    private static boolean isRaised(GroundCells land, BoundingBox lane, int x, int z, int highest) {
        for (int nearX = Math.max(lane.minX(), x - LONGEST); nearX <= Math.min(lane.maxX(), x + LONGEST); nearX += APART) {
            for (int nearZ = Math.max(lane.minZ(), z - LONGEST); nearZ <= Math.min(lane.maxZ(), z + LONGEST); nearZ += APART) {
                if (land.height(nearX, nearZ) - Math.abs(nearX - x) - Math.abs(nearZ - z) > highest) {
                    return true;
                }
            }
        }
        return false;
    }
}
