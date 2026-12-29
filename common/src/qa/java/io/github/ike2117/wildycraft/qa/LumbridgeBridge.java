package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.LumbridgeBridgePiece;
import io.github.ike2117.wildycraft.world.LumbridgeBridgePlacement;
import io.github.ike2117.wildycraft.world.LumbridgeBridgePlan;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/** The bridge or the dock beside Lumbridge Castle in some world. */
record LumbridgeBridge(LumbridgeBridgePlan plan, List<BoundingBox> boxes) {
    /** The middle row of the road, and how far the castle's template reaches. As in the Java code of both. */
    static final int MID = 26;
    static final int WATER = -6;
    static final int BOARDS = WATER + 1;

    static LumbridgeBridge of(List<StructurePiece> pieces) {
        QaServerContext.check(!pieces.isEmpty() && pieces.get(0) instanceof LumbridgeBridgePiece, "no bridge or dock in " + pieces);
        return new LumbridgeBridge(((LumbridgeBridgePiece) pieces.get(0)).plan(), pieces.stream().map(StructurePiece::getBoundingBox).toList());
    }

    /** That of the open world. Call on the server. */
    static LumbridgeBridge find(ServerLevel level) {
        LumbridgeSite site = Objects.requireNonNull(LumbridgeSite.find(level), "no ground for the castle");
        ChunkPos at = LumbridgeBridgePlacement.chunk(site);
        StructureStart start = level.getChunk(at.getMinBlockX() >> 4, at.getMinBlockZ() >> 4, ChunkStatus.STRUCTURE_STARTS)
                .getStartForStructure(holder(level).value());
        QaServerContext.check(start != null && start.isValid(), "no bridge or dock at " + site);
        return of(start.getPieces());
    }

    static Holder<Structure> holder(ServerLevel level) {
        return LumbridgeCastle.structure(level, "lumbridge_bridge");
    }

    /** A point in the frame of the castle, where whole numbers are the edges between blocks. */
    Vec3 point(Vec3 pos) {
        Direction river = plan.river();
        Direction along = river.getClockWise();
        double out = pos.x - 0.5;
        double aside = pos.z - 0.5;
        return new Vec3(plan.anchor().getX() + 0.5 + river.getStepX() * out + along.getStepX() * aside, plan.anchor().getY() + pos.y,
                plan.anchor().getZ() + 0.5 + river.getStepZ() * out + along.getStepZ() * aside);
    }

    boolean covers(int blockX, int blockZ) {
        return boxes.stream().anyMatch(box -> box.intersects(blockX, blockZ, blockX, blockZ));
    }
}
