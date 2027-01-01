package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.VillagePiece.Joint;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
//? if >=1.21 {
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
//?}
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jetbrains.annotations.Nullable;

/**
 * Lets the lanes of a village end where its houses do. Only once the game has joined all pieces is it known that no house came to stand at a lane. What is last
 * and leads to nothing is taken away then, and the piece with which it got lost in the land is put in its place.
 */
final class VillageEnds {
    /** In the names of the pieces that only end a lane. */
    private static final String END = "/terminators/";

    private final StructureTemplateManager templates;
    private final List<StructurePiece> pieces;

    private VillageEnds(StructureTemplateManager templates, List<StructurePiece> pieces) {
        this.templates = templates;
        this.pieces = new ArrayList<>(pieces);
    }

    /** All pieces without the lanes that lead to nothing. */
    static List<StructurePiece> trimmed(StructureTemplateManager templates, List<StructurePiece> pieces) {
        VillageEnds ends = new VillageEnds(templates, pieces);
        // Each round takes at least one piece away.
        for (int round = 0; round < pieces.size() && ends.trim(); round++) {
            continue;
        }
        return ends.pieces;
    }

    private static boolean isLane(StructurePiece piece) {
        return piece instanceof PoolElementStructurePiece part && part.getElement() instanceof VillagePiece element && element.isLane();
    }

    private static boolean isEnd(StructurePiece piece) {
        return isLane(piece) && ((PoolElementStructurePiece) piece).getElement().toString().contains(END);
    }

    private boolean trim() {
        for (int i = 1; i < pieces.size(); i++) {
            StructurePiece piece = pieces.get(i);
            if (!isLane(piece) || isEnd(piece)) {
                continue;
            }
            // The square is joined to nothing. Its first junction is the one with the first lane.
            List<StructurePiece> after = pieces.stream().skip(1).filter(other -> other != piece && isJoinedTo(other, piece)).toList();
            if (after.stream().allMatch(VillageEnds::isEnd)) {
                PoolElementStructurePiece end = after.isEmpty() ? null : moved((PoolElementStructurePiece) after.get(0), (PoolElementStructurePiece) piece);
                pieces.removeAll(after);
                pieces.remove(piece);
                if (end != null) {
                    pieces.add(i, end);
                }
                return true;
            }
        }
        return false;
    }

    /** The first junction of a piece is the one with what it was joined to, and lies in that. */
    private static boolean isJoinedTo(StructurePiece piece, StructurePiece older) {
        if (!(piece instanceof PoolElementStructurePiece part) || part.getJunctions().isEmpty()) {
            return false;
        }
        JigsawJunction to = part.getJunctions().get(0);
        return older.getBoundingBox().intersects(to.getSourceX(), to.getSourceZ(), to.getSourceX(), to.getSourceZ());
    }

    /** The end of a lane, joined to what a piece of it was joined to. */
    private @Nullable PoolElementStructurePiece moved(PoolElementStructurePiece end, PoolElementStructurePiece lane) {
        if (lane.getJunctions().isEmpty()) {
            return null;
        }
        JigsawJunction to = lane.getJunctions().get(0);
        Joint entry = ((VillagePiece) lane.getElement()).joints(templates, lane.getRotation()).stream().map(joint -> joint.moved(lane.getPosition()))
                .filter(joint -> joint.next().getX() == to.getSourceX() && joint.next().getZ() == to.getSourceZ()).findFirst().orElse(null);
        if (entry == null) {
            return null;
        }
        VillagePiece element = (VillagePiece) end.getElement();
        for (Rotation rotation : Rotation.values()) {
            Joint joint = element.joints(templates, rotation).stream().filter(each -> each.way() == entry.way()).findFirst().orElse(null);
            if (joint != null) {
                PoolElementStructurePiece moved = piece(element, entry.pos().subtract(joint.pos()), rotation);
                moved.addJunction(to);
                return moved;
            }
        }
        return null;
    }

    private PoolElementStructurePiece piece(VillagePiece element, BlockPos pos, Rotation rotation) {
        BoundingBox box = element.getBoundingBox(templates, pos, rotation);
        //? if >=1.21 {
        return new PoolElementStructurePiece(templates, element, pos, element.getGroundLevelDelta(), rotation, box, LiquidSettings.IGNORE_WATERLOGGING);
        //?} else {
        /*return new PoolElementStructurePiece(templates, element, pos, element.getGroundLevelDelta(), rotation, box);
        *///?}
    }
}
