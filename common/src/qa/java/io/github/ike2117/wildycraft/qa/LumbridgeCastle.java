package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.LumbridgePlacement;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/**
 * Lumbridge Castle in some world. Positions in it are those of tools/gielinor/lumbridge_castle.py: x towards the river, y up from the ground's
 * highest block and z to the right of someone who looks at the river. They are turned the way the castle is.
 */
record LumbridgeCastle(LumbridgeSite site, PoolElementStructurePiece piece) {
    /** The lowest corner of the template. */
    static final int WEST = -22;
    static final int LOW = -9;
    static final int NORTH = -19;
    /** The highest corner. */
    static final int EAST = 25;
    static final int TOP = 29;
    static final int SOUTH = 19;

    /** That of the open world. Call on the server. */
    static LumbridgeCastle find(ServerLevel level) {
        LumbridgeSite site = Objects.requireNonNull(LumbridgeSite.find(level), "no ground for the castle");
        ChunkPos at = LumbridgePlacement.chunk(site);
        StructureStart start = level.getChunk(at.getMinBlockX() >> 4, at.getMinBlockZ() >> 4, ChunkStatus.STRUCTURE_STARTS)
                .getStartForStructure(holder(level).value());
        QaServerContext.check(start != null && start.isValid(), "no castle at " + site);
        return new LumbridgeCastle(site, (PoolElementStructurePiece) start.getPieces().get(0));
    }

    static Holder<Structure> holder(ServerLevel level) {
        return structure(level, "lumbridge_castle");
    }

    static Holder<Structure> structure(ServerLevel level, String name) {
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, WildycraftMod.id(name));
        //? if >=26.1 {
        return level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
        //?} else {
        /*return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key);
        *///?}
    }

    BoundingBox box() {
        return piece.getBoundingBox();
    }

    Rotation rotation() {
        return piece.getRotation();
    }

    BlockPos at(int x, int y, int z) {
        return StructureTemplate.transform(new BlockPos(x - WEST, y - LOW, z - NORTH), Mirror.NONE, rotation(), BlockPos.ZERO).offset(piece.getPosition());
    }

    BlockPos at(BlockPos pos) {
        return at(pos.getX(), pos.getY(), pos.getZ());
    }

    /** The other way round: where a block of the world is in the castle. */
    BlockPos local(BlockPos pos) {
        Rotation back = switch (rotation()) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> rotation();
        };
        return StructureTemplate.transform(pos.subtract(piece.getPosition()), Mirror.NONE, back, BlockPos.ZERO).offset(WEST, LOW, NORTH);
    }

    /** The same for a point, where whole numbers are the edges between blocks. */
    Vec3 point(Vec3 pos) {
        Vec3 turned = StructureTemplate.transform(pos.subtract(WEST, LOW, NORTH), Mirror.NONE, rotation(), BlockPos.ZERO);
        return turned.add(piece.getPosition().getX(), piece.getPosition().getY(), piece.getPosition().getZ());
    }

    GielinorMap.Spot spot() {
        BlockPos middle = at(0, 0, 0);
        return new GielinorMap.Spot(middle.getX(), middle.getZ());
    }
}
