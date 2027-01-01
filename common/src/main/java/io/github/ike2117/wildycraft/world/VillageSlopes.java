package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Which ground suits a village, before anything is built. The game joins the pieces without a look at the land between them, and would let lanes climb any
 * cliff. {@link VillagePlan} asks here.
 */
final class VillageSlopes {
    /** So far from where the land rises are lanes raised. What is as steep as a stair for longer than that cannot be climbed. */
    private static final int LONGEST = VillageLanes.LONGEST;
    /** A lane that would have to be raised by more than this to be climbed is none. */
    private static final int MOST_RAISED = 3;
    /** How much the ground may differ from what is known here: it is not looked at everywhere, and the game still smooths it for the village. */
    private static final int UNSURE = 2;
    /** The ground below lanes is looked at every so many blocks. */
    private static final int APART = 2;

    /** One place of a lane in so many may be over water. */
    private static final int DRY_FOR_WET = 4;
    /** How far below or above a house's floor the ground may be at 5 x 5 places of it. */
    private static final int BELOW = 3;
    private static final int ABOVE = 5;
    private static final int SAMPLES = 5;

    /** A place on a lane. */
    record Place(int x, int z, int height) {
        /** Whether a lane from here to another place cannot be built, or only as a high wall. */
        boolean isTooSteep(Place to) {
            int away = away(x - to.x, z - to.z);
            return away <= LONGEST + APART && Math.abs(height - to.height) - away > (away >= LONGEST ? -UNSURE : MOST_RAISED);
        }
    }

    private VillageSlopes() {
    }

    /** Steps rise by one from a column to all 8 around it: see {@link VillageLanes}. */
    private static int away(int alongX, int alongZ) {
        return Math.max(Math.abs(alongX), Math.abs(alongZ));
    }

    /** What is looked at of the ground below a lane. */
    static List<Place> places(GroundCells land, BoundingBox box) {
        List<Place> places = new ArrayList<>();
        for (int x = box.minX(); x <= box.maxX(); x += APART) {
            for (int z = box.minZ(); z <= box.maxZ(); z += APART) {
                places.add(new Place(x, z, land.height(x, z)));
            }
        }
        return places;
    }

    /** Whether more than a part of a lane would lie over water. Boards carry it over what is narrower. */
    static boolean isWet(List<Place> places, int sea) {
        return places.stream().filter(place -> place.height() <= sea).count() * DRY_FOR_WET > places.size();
    }

    /** Whether two lanes are so close that there can be a cliff between them. */
    static boolean isNear(BoundingBox one, BoundingBox other) {
        int far = LONGEST + APART;
        return one.intersects(other.minX() - far, other.minZ() - far, other.maxX() + far, other.maxZ() + far);
    }

    /** Whether a lane would have to climb a cliff from some of its places to others, or to those of another lane. */
    static boolean isTooSteep(List<Place> places, List<Place> others) {
        for (Place place : places) {
            for (Place other : others) {
                if (place.isTooSteep(other)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether the ground below a house is dry, and nowhere too far below or above its floor. */
    static boolean fits(GroundCells land, int sea, BoundingBox box) {
        for (int i = 0; i < SAMPLES * SAMPLES; i++) {
            int x = box.minX() + (box.getXSpan() - 1) * (i % SAMPLES) / (SAMPLES - 1);
            int z = box.minZ() + (box.getZSpan() - 1) * (i / SAMPLES) / (SAMPLES - 1);
            int height = land.height(x, z);
            if (height <= sea || height - 1 < box.minY() - BELOW || height - 1 > box.minY() + ABOVE) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the lane at the front of a house may be raised above its ground by more than a block, as it goes on up a slope. Nobody could leave at the front.
     * Where the land itself is that high, the game digs the house free.
     *
     * @param front the place on the lane before the way to the door
     */
    static boolean isBelowLane(GroundCells land, List<BoundingBox> lanes, BoundingBox box, BlockPos front) {
        int x = front.getX();
        int z = front.getZ();
        // One block less than one can get up on, as the ground is not known exactly.
        int highest = box.minY() + 1;
        if (land.height(x, z) > highest) {
            return false;
        }
        return lanes.stream().anyMatch(lane -> isRaised(land, lane, x, z, highest));
    }

    /** Whether the land below a lane is so high that the lane is raised above a height at a place. */
    private static boolean isRaised(GroundCells land, BoundingBox lane, int x, int z, int highest) {
        for (int nearX = Math.max(lane.minX(), x - LONGEST); nearX <= Math.min(lane.maxX(), x + LONGEST); nearX += APART) {
            for (int nearZ = Math.max(lane.minZ(), z - LONGEST); nearZ <= Math.min(lane.maxZ(), z + LONGEST); nearZ += APART) {
                if (land.height(nearX, nearZ) - away(nearX - x, nearZ - z) > highest) {
                    return true;
                }
            }
        }
        return false;
    }
}
