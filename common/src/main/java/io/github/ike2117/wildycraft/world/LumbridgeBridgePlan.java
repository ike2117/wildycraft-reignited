package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * All that the bridge or the dock beside Lumbridge Castle depends on. Every piece saves it, and each builds the same blocks from it.
 *
 * <p>Places are given as in {@code tools/gielinor/lumbridge_castle.py}: x goes over the river, z along it, and y 0 is the highest block of the castle's
 * ground.
 *
 * @param anchor the castle's place 0, 0, 0
 * @param river  the way that x goes
 * @param isDock whether the river is too wide for a bridge
 * @param shore  the first x with water before the castle's bank, in the rows of the bridge
 * @param near   the first x of the bridge's boards, or of the dock's
 * @param count  how many spans the bridge has. There is a pier between each two
 * @param span   how wide each is
 * @param goal   how high the far bank is where the path over it ends
 * @param isDeep whether there is water for the boat with goods that lies at the dock
 */
public record LumbridgeBridgePlan(BlockPos anchor, Direction river, boolean isDock, int shore, int near, int count, int span, int goal, boolean isDeep) {
    static final int PIER = 3;
    /** How far the dock reaches out. */
    static final int DOCK = 28;
    /** The castle's template, on three of its sides: nothing here is built within that. */
    static final int CASTLE_WEST = -22;
    static final int CASTLE_EAST = 25;
    static final int CASTLE_SOUTH = 19;
    /** Deep enough for all foundations but those that go on to the riverbed, and higher than any roof. */
    static final int LOWEST = -9;
    static final int HIGHEST = 16;
    private static final int MID = LumbridgeBridgeLayout.MID;
    private static final int LEAST_PATH = 24;

    /** The last x of the boards. */
    public int far() {
        return near + length() - 1;
    }

    int length() {
        return isDock ? DOCK : count * span + (count - 1) * PIER;
    }

    /** How long the path on the far bank is. It climbs half a block every two. */
    int path() {
        return pathFor(goal);
    }

    static int pathFor(int goal) {
        return Math.max(LEAST_PATH, 4 * Math.abs(goal) + 2);
    }

    // ---- Places ----

    public BlockPos at(int x, int y, int z) {
        return anchor.offset(worldX(river, x, z), y, worldZ(river, x, z));
    }

    /** The same for a point, where whole numbers are the edges between blocks. */
    Vec3 point(double x, double y, double z) {
        Direction along = river.getClockWise();
        double out = x - 0.5;
        double aside = z - 0.5;
        return new Vec3(anchor.getX() + 0.5 + river.getStepX() * out + along.getStepX() * aside, anchor.getY() + y,
                anchor.getZ() + 0.5 + river.getStepZ() * out + along.getStepZ() * aside);
    }

    int localX(int blockX, int blockZ) {
        return (blockX - anchor.getX()) * river.getStepX() + (blockZ - anchor.getZ()) * river.getStepZ();
    }

    int localZ(int blockX, int blockZ) {
        Direction along = river.getClockWise();
        return (blockX - anchor.getX()) * along.getStepX() + (blockZ - anchor.getZ()) * along.getStepZ();
    }

    static int worldX(Direction river, int x, int z) {
        return river.getStepX() * x + river.getClockWise().getStepX() * z;
    }

    static int worldZ(Direction river, int x, int z) {
        return river.getStepZ() * x + river.getClockWise().getStepZ() * z;
    }

    Rotation rotation() {
        return LumbridgeCastleStructure.rotation(river);
    }

    // ---- Pieces ----

    /** The parts that it is generated in. No two overlap, and none reaches into the castle. Trees stay away from each on its own. */
    List<BoundingBox> boxes() {
        List<BoundingBox> boxes = new ArrayList<>();
        int bank = Math.min(shore, near) - 14;
        // The lawn before the gate and beside the castle.
        boxes.add(box(-42, -23, -9, MID + 10));
        boxes.add(box(-22, bank - 1, CASTLE_SOUTH + 1, MID + 10));
        int end = isDock ? far() + 6 : far() + 14;
        boxes.add(box(bank, end, CASTLE_SOUTH + 1, isDock ? MID + 30 : MID + 26));
        boxes.add(box(CASTLE_EAST + 1, end, MID - 14, CASTLE_SOUTH));
        if (!isDock) {
            boxes.add(box(end + 1, far() + path() + 17, MID - 12, MID + 18));
        }
        return boxes;
    }

    private BoundingBox box(int fromX, int toX, int fromZ, int toZ) {
        return BoundingBox.fromCorners(at(fromX, LOWEST, fromZ), at(toX, HIGHEST, toZ));
    }

    // ---- Saving ----

    void write(CompoundTag tag) {
        tag.putInt("AnchorX", anchor.getX());
        tag.putInt("AnchorY", anchor.getY());
        tag.putInt("AnchorZ", anchor.getZ());
        tag.putInt("River", river.get2DDataValue());
        tag.putInt("Dock", isDock ? 1 : 0);
        tag.putInt("Shore", shore);
        tag.putInt("Near", near);
        tag.putInt("Count", count);
        tag.putInt("Span", span);
        tag.putInt("Goal", goal);
        tag.putInt("Deep", isDeep ? 1 : 0);
    }

    static LumbridgeBridgePlan read(CompoundTag tag) {
        return new LumbridgeBridgePlan(new BlockPos(number(tag, "AnchorX"), number(tag, "AnchorY"), number(tag, "AnchorZ")),
                Direction.from2DDataValue(number(tag, "River")), number(tag, "Dock") == 1, number(tag, "Shore"), number(tag, "Near"),
                number(tag, "Count"), number(tag, "Span"), number(tag, "Goal"), number(tag, "Deep") == 1);
    }

    private static int number(CompoundTag tag, String name) {
        //? if >=26.1 {
        return tag.getIntOr(name, 0);
        //?} else {
        /*return tag.getInt(name);
        *///?}
    }
}
