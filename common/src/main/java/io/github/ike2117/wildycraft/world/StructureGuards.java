package io.github.ike2117.wildycraft.world;

import dev.architectury.event.events.common.TickEvent;
import io.github.ike2117.wildycraft.WildycraftMod;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.ChunkPos;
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
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

/**
 * Keeps the {@link GielinorStructure.Guards guards} of structures coming while a player is near, without a spawner that one could break.
 * Monsters that appear by themselves need the dark, and structures have lights.
 *
 * <p>It remembers nothing: from time to time it counts who is there and lets more appear if there are too few. So it goes on by itself after
 * a world has been opened again, once all that were saved there are loaded. While nobody is inside, the guards are soon complete. Against
 * someone who fights them there, they come back one by one.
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
    /** More players than this are looked at in turn. */
    private static final int PLAYERS_PER_PULSE = 64;
    /** Enough to see that none are missing, and to keep some that others have brought from wandering off. */
    private static final int MOST_COUNTED = 64;
    /** Chunks around a player that may have a structure within {@link #NEAR}: it is known to the chunks up to 12 blocks around it. */
    private static final int CHUNKS = 3;
    private static final int ACROSS = 2 * CHUNKS + 1;

    // Far more than there ever should be. Whatever has more cannot be looked at as a whole, and then no guards appear there.
    /** Players in Gielinor. */
    private static final int MOST_PLAYERS = 1024;
    /** Kinds of structures that one chunk knows of, or that start in it. */
    private static final int MOST_KINDS = 64;
    /** Chunks where structures start, in one pulse. */
    private static final int MOST_ORIGINS = 256;
    /** Blocks from one end of a structure's first piece to the other, in every direction. */
    private static final int WIDEST = 128;

    // Only used within one pulse, and empty between two, so that nothing of a world stays here.
    /** The chunks that have been looked at. */
    private final LongSet seen = new LongOpenHashSet();
    /** The chunks where structures start that reach into those. */
    private final LongSet origins = new LongOpenHashSet();
    private final List<Entity> found = new ArrayList<>(MOST_COUNTED);
    /** What the log has already been told that there is too much of. This stays, and is never more than the few limits above. */
    private final Set<String> reported = new HashSet<>();

    private StructureGuards() {
    }

    static void register() {
        TickEvent.SERVER_LEVEL_POST.register(new StructureGuards()::levelTick);
    }

    private void levelTick(ServerLevel level) {
        if (level.dimension() == GielinorWorld.GIELINOR && level.getGameTime() % PULSE == 0 && !level.players().isEmpty() && maySpawn(level)) {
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

    /**
     * Looks after every guarded structure that a player is near, each of them once. Among very many players, one group is looked at after
     * the other, and once all have been, the next round begins.
     */
    private void pulse(ServerLevel level) {
        forget();
        List<ServerPlayer> players = level.players();
        if (isTooMuch(players.size(), MOST_PLAYERS, "players in Gielinor")) {
            return;
        }
        int groups = Mth.positiveCeilDiv(players.size(), PLAYERS_PER_PULSE);
        long pulse = level.getGameTime() / PULSE;
        int first = (int) (pulse % groups) * PLAYERS_PER_PULSE;
        for (int i = first; i < Math.min(players.size(), first + PLAYERS_PER_PULSE); i++) {
            if (counts(players.get(i))) {
                collect(level, players.get(i).blockPosition());
            }
        }
        boolean respawns = pulse / groups % PULSES_PER_RESPAWN == 0;
        for (LongIterator each = origins.iterator(); each.hasNext();) {
            long origin = each.nextLong();
            // One that is not there comes later, when a player is closer: nothing here waits for a chunk.
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(origin), ChunkPos.getZ(origin));
            if (chunk != null) {
                tendAll(level, chunk, respawns);
            }
        }
        forget();
    }

    private void forget() {
        seen.clear();
        origins.clear();
        found.clear();
    }

    /** Whether something is beyond its limit, which the log is told once for each limit. */
    private boolean isTooMuch(int count, int most, String what) {
        if (count <= most) {
            return false;
        }
        if (reported.add(what)) {
            WildycraftMod.LOGGER.warn("No guards appear where there are more than {} {}: {}", most, what, count);
        }
        return true;
    }

    /** A chunk as the game writes it in references to structures. */
    private static long key(int chunkX, int chunkZ) {
        //? if >=26.1 {
        return ChunkPos.pack(chunkX, chunkZ);
        //?} else {
        /*return ChunkPos.asLong(chunkX, chunkZ);
        *///?}
    }

    private static boolean counts(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator();
    }

    /** Finds out where the guarded structures around a player start, from all chunks that nobody has looked at yet. */
    private void collect(ServerLevel level, BlockPos player) {
        int chunkX = SectionPos.blockToSectionCoord(player.getX());
        int chunkZ = SectionPos.blockToSectionCoord(player.getZ());
        for (int i = 0; i < ACROSS * ACROSS; i++) {
            int x = chunkX + i % ACROSS - CHUNKS;
            int z = chunkZ + i / ACROSS - CHUNKS;
            LevelChunk chunk = seen.add(key(x, z)) ? level.getChunkSource().getChunkNow(x, z) : null;
            if (chunk == null || !chunk.hasAnyStructureReferences()) {
                continue;
            }
            collect(chunk.getAllReferences());
        }
    }

    private void collect(Map<Structure, LongSet> references) {
        if (isTooMuch(references.size(), MOST_KINDS, "kinds of structures known to a chunk")) {
            return;
        }
        for (Map.Entry<Structure, LongSet> each : references.entrySet()) {
            if (each.getKey() instanceof GielinorStructure structure && structure.guards().isPresent()
                    && !isTooMuch(origins.size() + each.getValue().size(), MOST_ORIGINS, "guarded structures near players")) {
                origins.addAll(each.getValue());
            }
        }
    }

    private void tendAll(ServerLevel level, LevelChunk origin, boolean respawns) {
        Map<Structure, StructureStart> starts = origin.getAllStarts();
        if (isTooMuch(starts.size(), MOST_KINDS, "kinds of structures that start in a chunk")) {
            return;
        }
        for (StructureStart start : starts.values()) {
            if (start.isValid() && start.getStructure() instanceof GielinorStructure structure && structure.guards().isPresent()
                    && start.getPieces().get(0) instanceof PoolElementStructurePiece piece && isAnyoneWithin(level, piece.getBoundingBox(), NEAR)) {
                tend(level, piece, structure.guards().get(), respawns);
            }
        }
    }

    private void tend(ServerLevel level, PoolElementStructurePiece piece, GielinorStructure.Guards guards, boolean respawns) {
        BoundingBox box = piece.getBoundingBox();
        int widest = Math.max(box.getYSpan(), Math.max(box.getXSpan(), box.getZSpan()));
        if (isTooMuch(widest, WIDEST, "blocks across the first piece of a structure")) {
            return;
        }
        BoundingBox around = box.inflatedBy(AROUND);
        if (!isAllThere(level, around)) {
            return;
        }
        level.getEntities(guards.entity(), AABB.of(around), Entity::isAlive, found, MOST_COUNTED);
        for (int i = 0; i < found.size(); i++) {
            keepHome(found.get(i), box);
        }
        int missing = ALIVE - found.size();
        found.clear();
        boolean inside = isAnyoneWithin(level, box, INSIDE);
        if (missing <= 0 || inside && !respawns) {
            return;
        }
        BoundingBox area = area(piece, guards);
        if (!box.isInside(area.minX(), area.minY(), area.minZ()) || !box.isInside(area.maxX(), area.maxY(), area.maxZ())) {
            WildycraftMod.LOGGER.error("The guards of a structure at {} should appear outside of its first piece, in {}", box, area);
            return;
        }
        for (int i = 0; i < Math.min(missing, inside ? 1 : REFILL); i++) {
            spawn(level, guards.entity(), area, box);
        }
    }

    /**
     * Whether all chunks that a box touches are loaded, with the entities saved in them. Those come later than the blocks. Without them, guards
     * would seem to be missing that are only not back yet, and there would be too many in the end. The box is no larger than {@link #WIDEST} and twice {@link #AROUND}.
     */
    private static boolean isAllThere(ServerLevel level, BoundingBox box) {
        for (int x = SectionPos.blockToSectionCoord(box.minX()); x <= SectionPos.blockToSectionCoord(box.maxX()); x++) {
            for (int z = SectionPos.blockToSectionCoord(box.minZ()); z <= SectionPos.blockToSectionCoord(box.maxZ()); z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null || !level.areEntitiesLoaded(key(x, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Asks all players, who are no more than {@link #MOST_PLAYERS} in a pulse. */
    private static boolean isAnyoneWithin(ServerLevel level, BoundingBox box, int distance) {
        List<ServerPlayer> players = level.players();
        for (int i = 0; i < players.size(); i++) {
            if (counts(players.get(i)) && isWithin(players.get(i).blockPosition(), box, distance)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWithin(BlockPos pos, BoundingBox box, int distance) {
        return pos.getX() >= box.minX() - distance && pos.getX() <= box.maxX() + distance
                && pos.getY() >= box.minY() - distance && pos.getY() <= box.maxY() + distance
                && pos.getZ() >= box.minZ() - distance && pos.getZ() <= box.maxZ() + distance;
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
            // First of all, so that nothing is asked of a chunk that is not there.
            if (!level.isPositionEntityTicking(pos) || !findFloor(level, type, pos, area.getYSpan())) {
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

    /** Moves a position up to the lowest place where one can stand, by fewer blocks than there are layers. */
    private static boolean findFloor(ServerLevel level, EntityType<?> type, BlockPos.MutableBlockPos pos, int layers) {
        int lowest = pos.getY();
        for (int y = lowest; y < lowest + Math.min(layers, GielinorStructure.Guards.HIGHEST); y++) {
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
        return level.getFluidState(pos).isEmpty() && level.noCollision(body)
                && !level.hasNearbyAlivePlayer(x, pos.getY(), z, SURPRISE);
    }
}
