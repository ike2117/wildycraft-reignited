package io.github.ike2117.wildycraft.world.teleport;

import io.github.ike2117.wildycraft.compat.ServerCompat;
//? if >=1.21 {
import io.github.ike2117.wildycraft.mixin.RespawnPosAngleAccessor;
import io.github.ike2117.wildycraft.mixin.ServerPlayerInvoker;
//?}
import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.LumbridgeCastleStructure;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import io.github.ike2117.wildycraft.world.carver.ArrivalArea;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Finds where a home teleport ends: the court of Lumbridge Castle in Gielinor, or the place the player left from. */
final class HomeTeleportSpots {
    record Destination(ServerLevel level, double x, double y, double z, float yaw, float pitch) {
    }

    /** The room somebody takes up standing, whatever pose they are in now. Attributes and other mods change it. */
    record Body(double width, double height) {
        static Body of(ServerPlayer player) {
            if (player.getPose() == Pose.STANDING) {
                return new Body(player.getBbWidth(), player.getBbHeight());
            }
            EntityDimensions standing = player.getDimensions(Pose.STANDING);
            return new Body(ServerCompat.width(standing), ServerCompat.height(standing));
        }

        AABB at(double x, double y, double z) {
            return new AABB(x - width / 2, y, z - width / 2, x + width / 2, y + height, z + width / 2);
        }
    }

    /** What a place to arrive at is like. */
    private enum Pick {
        /** Flat, with nobody near and nothing growing where the circle comes to lie or right beside it, which would hang into it. */
        CLEAR,
        /** Flat, with nobody near and nothing growing where the circle comes to lie. */
        BARE,
        /** Flat, with nobody near. */
        ROOMY,
        /** Safe. */
        ANY
    }

    /** Those with room for the circle, the best first. */
    private static final List<Pick> FLOOR_PICKS = List.of(Pick.CLEAR, Pick.BARE, Pick.ROOMY);
    /** How far from a place that is no longer safe to look for one that is, sideways and up and down. */
    private static final int RADIUS = 8;
    private static final int HEIGHT = 16;
    private static final int CHUNK = 16;
    /** Ground this far below the feet still carries them, as after leaving from a slab or a path. */
    private static final double SUPPORT = 0.25;
    /** Whoever stood right against a wall still fits there, however the numbers were rounded. */
    private static final double TOUCH = 1.0E-5;
    /** People who arrive together do not land in each other's circle, if there is room. */
    private static final double APART = 3;

    private HomeTeleportSpots() {
    }

    /**
     * The court of Lumbridge Castle, or the closest safe ground to it that is left. Without a castle or anything safe around it, safe ground around
     * Gielinor's origin. Bare, flat and away from other players if there is any; null if none is safe.
     */
    @Nullable
    static Destination arrival(ServerLevel gielinor, Body body, float yaw, float pitch) {
        LumbridgeSite site = siteInBounds(gielinor);
        Destination court = site == null ? null : castleArrival(gielinor, site, body, yaw, pitch);
        return court != null ? court : openGround(gielinor, BlockPos.ZERO, body, yaw, pitch);
    }

    /** The ground for the castle; null if there is none or the world's border leaves it out. */
    @Nullable
    private static LumbridgeSite siteInBounds(ServerLevel gielinor) {
        LumbridgeSite site = LumbridgeSite.find(gielinor);
        return site == null || !isBlockInBounds(gielinor, site.middle()) ? null : site;
    }

    /** Around the middle of the court. Those who land on that very floor look at the keep. In a world without the castle, on the ground for it. */
    @Nullable
    private static Destination castleArrival(ServerLevel gielinor, LumbridgeSite site, Body body, float yaw, float pitch) {
        BlockPos court = LumbridgeCastleStructure.arrival(gielinor, site);
        if (court == null) {
            // That may be a hill with caves, if it is older than the level ground.
            return openGround(gielinor, site.middle(), body, yaw, pitch);
        }
        // On this floor first, or whoever built a roof over it would arrive on top of that.
        BlockPos feet = onFloor(gielinor, court, body);
        if (feet != null) {
            return at(gielinor, feet, site.river().toYRot(), pitch);
        }
        feet = nearby(gielinor, court, body);
        feet = feet != null ? feet : onSurface(gielinor, court, body);
        return feet == null ? null : at(gielinor, feet, yaw, pitch);
    }

    /** A place at the height of another with room for the circle, the closest to that; null if there is none. */
    @Nullable
    private static BlockPos onFloor(ServerLevel level, BlockPos middle, Body body) {
        for (Pick pick : FLOOR_PICKS) {
            for (int i = 0; i < columns(RADIUS); i++) {
                BlockPos feet = middle.offset(column(i, false), 0, column(i, true));
                if (isWithin(level.getWorldBorder(), standing(feet.getX(), 0, feet.getZ(), body)) && isPick(level, feet, body, pick)) {
                    return feet;
                }
            }
        }
        return null;
    }

    /** Safe ground under the open sky; null if there is none. */
    @Nullable
    private static BlockPos onSurface(ServerLevel level, BlockPos middle, Body body) {
        for (int i = 0; i < columns(HEIGHT); i++) {
            int x = middle.getX() + column(i, false);
            int z = middle.getZ() + column(i, true);
            if (!isWithin(level.getWorldBorder(), standing(x, 0, z, body))) {
                continue;
            }
            BlockPos feet = surface(level, x, z);
            if (isSafe(level, feet, body)) {
                return feet;
            }
        }
        return null;
    }

    /** What to load for an arrival in Gielinor: a place close to where that will be. */
    static BlockPos aroundArrival(ServerLevel gielinor) {
        LumbridgeSite site = siteInBounds(gielinor);
        return site == null ? BlockPos.ZERO : LumbridgeCastleStructure.aroundArrival(site);
    }

    /** The best place under the open sky, no more than {@link ArrivalArea#RADIUS} blocks from a column; null if none is safe. */
    @Nullable
    private static Destination openGround(ServerLevel gielinor, BlockPos middle, Body body, float yaw, float pitch) {
        for (Pick pick : Pick.values()) {
            for (int i = 0; i < columns(ArrivalArea.RADIUS); i++) {
                int x = middle.getX() + column(i, false);
                int z = middle.getZ() + column(i, true);
                if (!isWithin(gielinor.getWorldBorder(), standing(x, 0, z, body))) {
                    continue;
                }
                BlockPos feet = surface(gielinor, x, z);
                if (isPick(gielinor, feet, body, pick)) {
                    return at(gielinor, feet, yaw, pitch);
                }
            }
        }
        return null;
    }

    private static boolean isPick(ServerLevel level, BlockPos feet, Body body, Pick pick) {
        return switch (pick) {
            case CLEAR -> isBare(level, feet, 2) && isRoomy(level, feet, body);
            case BARE -> isBare(level, feet, 1) && isRoomy(level, feet, body);
            case ROOMY -> isRoomy(level, feet, body);
            case ANY -> isSafe(level, feet, body);
        };
    }

    /**
     * Back to where the player came from, or to the closest thing to it that is left. Never in Gielinor or a barred
     * dimension. Null if none of these places is safe.
     */
    @Nullable
    static Destination back(ServerPlayer player, @Nullable HomeTeleportData.SavedReturn saved, Set<String> barred) {
        MinecraftServer server = player.level().getServer();
        Body body = Body.of(player);
        Destination found = saved == null ? null : returnTo(saved, savedLevel(server, saved, barred), body);
        if (found == null) {
            found = respawn(player, body, barred);
        }
        return found != null ? found : worldSpawn(server, body, player.getYRot(), player.getXRot(), barred);
    }

    /** The level a saved spot is in; null if it is gone or barred by now. */
    @Nullable
    static ServerLevel savedLevel(MinecraftServer server, HomeTeleportData.SavedReturn saved, Set<String> barred) {
        for (ServerLevel level : server.getAllLevels()) {
            if (id(level).equals(saved.dimension())) {
                return isUsable(level, barred) ? level : null;
            }
        }
        return null;
    }

    private static boolean isUsable(ServerLevel level, Set<String> barred) {
        return level.dimension() != GielinorWorld.GIELINOR && !isBarred(level, barred);
    }

    /** Whether the way from a level to Gielinor is barred at either end. The way out of Gielinor never is, or people would be stuck. */
    static boolean isWayBarred(ServerLevel from, ServerLevel gielinor, Set<String> barred) {
        return from.dimension() != GielinorWorld.GIELINOR && (isBarred(from, barred) || isBarred(gielinor, barred));
    }

    /** Whether the book does not work in a dimension, by the data packs' tag or the server's settings. */
    static boolean isBarred(ServerLevel level, Set<String> barred) {
        return level.dimensionTypeRegistration().is(HomeTeleportContent.BLOCKED) || barred.contains(id(level));
    }

    static String id(ServerLevel level) {
        ResourceKey<Level> key = level.dimension();
        //? if >=26.1 {
        return key.identifier().toString();
        //?} else {
        /*return key.location().toString();
        *///?}
    }

    @Nullable
    private static Destination returnTo(HomeTeleportData.SavedReturn saved, @Nullable ServerLevel level, Body body) {
        if (level == null) {
            return null;
        }
        if (isSafe(level, saved.x(), saved.y(), saved.z(), body)) {
            return new Destination(level, saved.x(), saved.y(), saved.z(), saved.yaw(), saved.pitch());
        }
        BlockPos near = nearby(level, BlockPos.containing(saved.x(), saved.y(), saved.z()), body);
        return near == null ? null : at(level, near, saved.yaw(), saved.pitch());
    }

    /** The player's bed or respawn anchor, whose charge this does not use up; null without one that works outside Gielinor. */
    @Nullable
    private static Destination respawn(ServerPlayer player, Body body, Set<String> barred) {
        MinecraftServer server = player.level().getServer();
        //? if >=26.1 {
        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config == null) {
            return null;
        }
        BlockPos block = config.respawnData().pos();
        ServerLevel level = server.getLevel(config.respawnData().dimension());
        if (level == null || !isUsable(level, barred) || !isBlockInBounds(level, block)) {
            return null;
        }
        Vec3 spot = (BorderBed.isAt(level, block) ? BorderBed.standUp(level, block, config.respawnData().yaw(), config.forced())
                : ServerPlayerInvoker.wildycraft$findRespawn(level, config, false)
                        .map(found -> ((RespawnPosAngleAccessor) found).wildycraft$position())).orElse(null);
        //?} else {
        /*BlockPos block = player.getRespawnPosition();
        ServerLevel level = server.getLevel(player.getRespawnDimension());
        if (block == null || level == null || !isUsable(level, barred) || !isBlockInBounds(level, block)) {
            return null;
        }
        *///?}
        //? if >=1.21 && <26.1 {
        /*// True as for a player who comes back from the End, for whom no charge is used.
        Vec3 spot = (BorderBed.isAt(level, block) ? BorderBed.standUp(level, block, player.getRespawnAngle(), player.isRespawnForced())
                : ServerPlayerInvoker.wildycraft$findRespawn(level, block, player.getRespawnAngle(), player.isRespawnForced(), true)
                        .map(found -> ((RespawnPosAngleAccessor) found).wildycraft$position())).orElse(null);
        *///?}
        //? if <1.21 {
        /*Vec3 spot = (BorderBed.isAt(level, block) ? BorderBed.standUp(level, block, player.getRespawnAngle(), player.isRespawnForced())
                : net.minecraft.world.entity.player.Player.findRespawnPositionAndUseSpawnBlock(level, block,
                        player.getRespawnAngle(), player.isRespawnForced(), true)).orElse(null);
        *///?}
        return spot == null || !isSafe(level, spot.x, spot.y, spot.z, body) ? null
                : new Destination(level, spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
    }

    /** Safe ground at the world's spawn or near it; null if there is none, as in lava or the void, or if it is barred. */
    @Nullable
    private static Destination worldSpawn(MinecraftServer server, Body body, float yaw, float pitch, Set<String> barred) {
        //? if >=26.1 {
        // Not findRespawnDimension, which says the overworld for a dimension that is gone, as after its mod was removed.
        ServerLevel level = server.getLevel(server.getRespawnData().dimension());
        BlockPos spawn = server.getRespawnData().pos();
        if (level == null || !isUsable(level, barred)) {
            // Those coordinates mean nothing in the overworld, whose middle is as good a place as any.
            level = server.overworld();
            spawn = BlockPos.ZERO;
        }
        //?} else {
        /*ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        *///?}
        // The game moves the spawn within the border, but from 26.1 only once a tick.
        if (!isUsable(level, barred) || !isBlockInBounds(level, spawn)) {
            return null;
        }
        // Below a ceiling, as in the Nether, the surface would be on top of the ceiling.
        BlockPos middle = level.dimensionType().hasCeiling() ? spawn : surface(level, spawn.getX(), spawn.getZ());
        BlockPos near = nearby(level, middle, body);
        return near == null ? null : at(level, near, yaw, pitch);
    }

    private static Destination at(ServerLevel level, BlockPos feet, float yaw, float pitch) {
        return new Destination(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, yaw, pitch);
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        // The heights of a chunk are only known once it is there.
        level.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    /** The safe place closest to one that is not, column by column outwards; null if there is none. */
    @Nullable
    private static BlockPos nearby(ServerLevel level, BlockPos middle, Body body) {
        for (int i = 0; i < columns(RADIUS); i++) {
            BlockPos column = middle.offset(column(i, false), 0, column(i, true));
            for (int step = 0; step <= 2 * HEIGHT; step++) {
                BlockPos feet = column.above(step % 2 == 0 ? -step / 2 : (step + 1) / 2);
                if (isSafe(level, feet, body)) {
                    return feet;
                }
            }
        }
        return null;
    }

    private static int columns(int radius) {
        return (2 * radius + 1) * (2 * radius + 1);
    }

    /** Where column {@code index} of a square spiral is, along x or z. Every square of odd size is full before the next begins. */
    private static int column(int index, boolean z) {
        if (index == 0) {
            return 0;
        }
        int ring = Mth.ceil(Math.sqrt(index + 1)) / 2;
        int side = 2 * ring;
        int along = index - (side - 1) * (side - 1);
        int step = along % side;
        return switch (along / side) {
            case 0 -> z ? -ring : step - ring;
            case 1 -> z ? step - ring : ring;
            case 2 -> z ? ring : ring - step;
            default -> z ? ring - step : -ring;
        };
    }

    /** Flat and open enough for the circle, with nobody there. */
    private static boolean isRoomy(ServerLevel level, BlockPos feet, Body body) {
        for (BlockPos around : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 1))) {
            if (!isSafe(level, around, body)) {
                return false;
            }
        }
        return level.getNearestPlayer(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, APART, false) == null;
    }

    /**
     * Whether no grass, flower or other thing that one walks through stands within so many blocks. A step or a wall may,
     * and what stands in a chunk beyond the border does not count.
     */
    private static boolean isBare(ServerLevel level, BlockPos feet, int far) {
        for (BlockPos around : BlockPos.betweenClosed(feet.offset(-far, 0, -far), feet.offset(far, 1, far))) {
            if (!isChunkInBounds(level, around.getX() >> 4, around.getZ() >> 4)) {
                continue;
            }
            BlockState state = level.getBlockState(around);
            if (!state.isAir() && state.getCollisionShape(level, around).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Whether somebody can stand on top of the whole block below. */
    private static boolean isSafe(ServerLevel level, BlockPos feet, Body body) {
        if (!isWithin(level.getWorldBorder(), standing(feet.getX(), feet.getY(), feet.getZ(), body))) {
            // Before the ground is read, which would load its chunk.
            return false;
        }
        BlockPos ground = feet.below();
        return level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                && isSafe(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, body);
    }

    /** Whether somebody can stand at exactly this place: ground below them, room for them, and nothing that harms or takes them. */
    static boolean isSafe(ServerLevel level, double x, double y, double z, Body body) {
        AABB box = room(x, y, z, body);
        // Any height will do: one can stand on the highest block there may be, and beyond it and below the lowest there is only air.
        if (!isWithin(level.getWorldBorder(), box)) {
            return false;
        }
        // Only now, as no chunk is worth loading for a place that is out of bounds anyway.
        load(level, box);
        if (!level.noCollision(box) || level.noCollision(box.move(0, -SUPPORT, 0))) {
            return false;
        }
        BlockPos low = BlockPos.containing(box.minX, y - SUPPORT, box.minZ);
        BlockPos high = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos touched : BlockPos.betweenClosed(low, high)) {
            BlockState state = level.getBlockState(touched);
            if (isHarmful(state) || !state.getFluidState().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static AABB room(double x, double y, double z, Body body) {
        return body.at(x, y, z).deflate(TOUCH);
    }

    /** The room somebody needs in the middle of a block. */
    private static AABB standing(int x, int y, int z, Body body) {
        return room(x + 0.5, y, z + 0.5, body);
    }

    /** Whether any part of a chunk lies within the world's border. Others are not worth loading. */
    static boolean isChunkInBounds(ServerLevel level, int chunkX, int chunkZ) {
        WorldBorder border = level.getWorldBorder();
        int west = chunkX << 4;
        int north = chunkZ << 4;
        return west < border.getMaxX() && west + CHUNK > border.getMinX() && north < border.getMaxZ() && north + CHUNK > border.getMinZ();
    }

    /** The same for all chunks between two corners, as every border is a rectangle. */
    static boolean areChunksInBounds(ServerLevel level, int west, int north, int east, int south) {
        return isChunkInBounds(level, west, north) && isChunkInBounds(level, east, south);
    }

    static boolean isBlockInBounds(ServerLevel level, BlockPos block) {
        return isChunkInBounds(level, block.getX() >> 4, block.getZ() >> 4);
    }

    /** All of a body. The border's own check for boxes was content with a part of it before 1.21. What ends right on the far side is in the next block. */
    private static boolean isWithin(WorldBorder border, AABB box) {
        return box.minX >= border.getMinX() && box.maxX < border.getMaxX() && box.minZ >= border.getMinZ() && box.maxZ < border.getMaxZ();
    }

    /** The game takes chunks that are not there for empty air. A body is narrower than a chunk, so it is in one at each corner. */
    private static void load(ServerLevel level, AABB box) {
        int west = Mth.floor(box.minX) >> 4;
        int east = Mth.floor(box.maxX) >> 4;
        int north = Mth.floor(box.minZ) >> 4;
        int south = Mth.floor(box.maxZ) >> 4;
        level.getChunk(west, north);
        if (east != west || south != north) {
            level.getChunk(east, north);
            level.getChunk(west, south);
            level.getChunk(east, south);
        }
    }

    private static boolean isHarmful(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(BlockTags.PORTALS) || state.is(Blocks.END_GATEWAY)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.COBWEB)
                || state.is(Blocks.POINTED_DRIPSTONE);
    }
}
