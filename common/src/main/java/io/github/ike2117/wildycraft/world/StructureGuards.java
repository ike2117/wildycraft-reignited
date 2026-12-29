package io.github.ike2117.wildycraft.world;

import dev.architectury.event.events.common.TickEvent;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
//? if >=26.1 {
import net.minecraft.world.entity.EntitySpawnReason;
//?} else {
/*import net.minecraft.world.entity.MobSpawnType;
*///?}
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
//? if >=26.1 {
import net.minecraft.world.level.gamerules.GameRules;
//?} else {
/*import net.minecraft.world.level.GameRules;
*///?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

/**
 * Keeps the {@link GielinorStructure.Guards guards} of structures coming while a player is near, without a spawner that one could break.
 * Monsters that appear by themselves need the dark, and structures have lights.
 *
 * <p>It remembers nothing: from time to time it counts who is there and lets more appear if there are too few. So it goes on by itself after
 * a world has been opened again. While nobody is inside, the guards are soon complete. Against someone who fights
 * them there, they come back one by one.
 */
public final class StructureGuards {
    /** So many are alive in a structure at a time, unless a player brings others along. */
    public static final int ALIVE = 12;
    /** Ticks from one look at the structures to the next. */
    public static final int PULSE = 50;
    /** How many appear at once while no player is inside, and how many looks it takes for the next one if there is one. */
    public static final int REFILL = 4;
    public static final int PULSES_PER_RESPAWN = 2;
    /** How close to a structure a player wakes its guards, in blocks. */
    public static final int NEAR = 40;
    /** A player this close to a structure counts as inside. */
    private static final int INSIDE = 6;
    /** Guards this far outside still count, as they may have followed someone. */
    private static final int AROUND = 24;
    /** How far beyond its walls guards go. */
    private static final int LEASH = 6;
    /** None appears closer than this to a player. */
    private static final double SURPRISE = 5;
    private static final int TRIES = 12;
    private static final int MOST_PLAYERS = 256;
    private static final int MOST_COUNTED = 64;
    /** Chunks around a player that may have a structure within {@link #NEAR}: it is known to the chunks up to 12 blocks around it. */
    private static final int CHUNKS = 3;
    private static final int ACROSS = 2 * CHUNKS + 1;

    private StructureGuards() {
    }

    static void register() {
        TickEvent.SERVER_LEVEL_POST.register(StructureGuards::levelTick);
    }

    private static void levelTick(ServerLevel level) {
        if (level.getGameTime() % PULSE == 0 && !level.players().isEmpty() && maySpawn(level)) {
            pulse(level);
        }
    }

    private static boolean maySpawn(ServerLevel level) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        //? if >=26.1 {
        GameRules rules = level.getGameRules();
        return rules.get(GameRules.SPAWN_MOBS) && rules.get(GameRules.SPAWN_MONSTERS);
        //?} else {
        /*return level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        *///?}
    }

    /** Looks after every guarded structure that a player is near, each of them once. */
    private static void pulse(ServerLevel level) {
        List<StructureStart> starts = new ArrayList<>();
        List<ServerPlayer> players = level.players();
        for (int i = 0; i < players.size() && i < MOST_PLAYERS; i++) {
            if (counts(players.get(i))) {
                collect(level, players.get(i).blockPosition(), starts);
            }
        }
        for (StructureStart start : starts) {
            tend(level, start);
        }
    }

    private static boolean counts(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator();
    }

    private static void collect(ServerLevel level, BlockPos player, List<StructureStart> starts) {
        int chunkX = SectionPos.blockToSectionCoord(player.getX());
        int chunkZ = SectionPos.blockToSectionCoord(player.getZ());
        for (int i = 0; i < ACROSS * ACROSS; i++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX + i % ACROSS - CHUNKS, chunkZ + i / ACROSS - CHUNKS);
            if (chunk == null || !chunk.hasAnyStructureReferences()) {
                continue;
            }
            for (Map.Entry<Structure, LongSet> each : chunk.getAllReferences().entrySet()) {
                if (each.getKey() instanceof GielinorStructure structure && structure.guards().isPresent()) {
                    level.structureManager().fillStartsForStructure(structure, each.getValue(), start -> add(starts, start, player));
                }
            }
        }
    }

    private static void add(List<StructureStart> starts, StructureStart start, BlockPos player) {
        List<StructurePiece> pieces = start.getPieces();
        if (pieces.isEmpty() || starts.contains(start)) {
            return;
        }
        BoundingBox box = pieces.get(0).getBoundingBox();
        if (box.inflatedBy(NEAR).isInside(player)) {
            starts.add(start);
        }
    }

    private static void tend(ServerLevel level, StructureStart start) {
        if (!(start.getStructure() instanceof GielinorStructure structure) || structure.guards().isEmpty()
                || !(start.getPieces().get(0) instanceof PoolElementStructurePiece piece)) {
            return;
        }
        GielinorStructure.Guards guards = structure.guards().get();
        BoundingBox box = piece.getBoundingBox();
        List<? extends Entity> found = level.getEntities(guards.entity(), AABB.of(box.inflatedBy(AROUND)), Entity::isAlive);
        for (int i = 0; i < found.size() && i < MOST_COUNTED; i++) {
            keepHome(found.get(i), box);
        }
        int missing = ALIVE - found.size();
        boolean inside = isAnyoneInside(level, box);
        if (missing <= 0 || inside && level.getGameTime() / PULSE % PULSES_PER_RESPAWN != 0) {
            return;
        }
        BoundingBox area = area(piece, guards);
        for (int i = 0; i < Math.min(missing, inside ? 1 : REFILL); i++) {
            spawn(level, guards.entity(), area, box);
        }
    }

    private static boolean isAnyoneInside(ServerLevel level, BoundingBox box) {
        BoundingBox around = box.inflatedBy(INSIDE);
        List<ServerPlayer> players = level.players();
        for (int i = 0; i < players.size() && i < MOST_PLAYERS; i++) {
            if (counts(players.get(i)) && around.isInside(players.get(i).blockPosition())) {
                return true;
            }
        }
        return false;
    }

    /** Where guards appear, turned the way the structure is. */
    private static BoundingBox area(PoolElementStructurePiece piece, GielinorStructure.Guards guards) {
        BlockPos from = StructureTemplate.transform(guards.from(), Mirror.NONE, piece.getRotation(), BlockPos.ZERO);
        BlockPos to = StructureTemplate.transform(guards.to(), Mirror.NONE, piece.getRotation(), BlockPos.ZERO);
        return BoundingBox.fromCorners(from.offset(piece.getPosition()), to.offset(piece.getPosition()));
    }

    /** Guards do not chase anyone across the land. The game forgets this before 26.1 when it saves them. */
    private static void keepHome(Entity entity, BoundingBox box) {
        int radius = Math.max(box.getXSpan(), box.getZSpan()) / 2 + LEASH;
        //? if >=26.1 {
        if (entity instanceof Mob mob && !mob.hasHome()) {
            mob.setHomeTo(box.getCenter(), radius);
        }
        //?} else {
        /*if (entity instanceof Mob mob && !mob.hasRestriction()) {
            mob.restrictTo(box.getCenter(), radius);
        }
        *///?}
    }

    /** Lets one appear on the floor somewhere in an area, if a few tries find room. */
    private static void spawn(ServerLevel level, EntityType<?> type, BoundingBox area, BoundingBox home) {
        RandomSource random = level.getRandom();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < TRIES; i++) {
            pos.set(area.minX() + random.nextInt(area.getXSpan()), area.minY(), area.minZ() + random.nextInt(area.getZSpan()));
            if (!findFloor(level, type, pos, area.maxY())) {
                continue;
            }
            //? if >=26.1 {
            Entity entity = type.spawn(level, pos.immutable(), EntitySpawnReason.STRUCTURE);
            //?} else {
            /*Entity entity = type.spawn(level, pos.immutable(), MobSpawnType.STRUCTURE);
            *///?}
            if (entity instanceof Mob mob) {
                keepHome(mob, home);
                mob.spawnAnim();
            }
            return;
        }
    }

    /** Moves a position up to the lowest place where one can stand. */
    private static boolean findFloor(ServerLevel level, EntityType<?> type, BlockPos.MutableBlockPos pos, int highest) {
        for (int y = pos.getY(); y <= highest; y++) {
            pos.setY(y - 1);
            BlockState floor = level.getBlockState(pos);
            boolean firm = floor.isFaceSturdy(level, pos, Direction.UP);
            pos.setY(y);
            if (firm && isFree(level, type, pos)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFree(ServerLevel level, EntityType<?> type, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        //? if >=1.21 {
        AABB body = type.getSpawnAABB(x, pos.getY(), z);
        //?} else {
        /*AABB body = type.getAABB(x, pos.getY(), z);
        *///?}
        return level.isPositionEntityTicking(pos) && level.getFluidState(pos).isEmpty() && level.noCollision(body)
                && !level.hasNearbyAlivePlayer(x, pos.getY(), z, SURPRISE);
    }
}
