package io.github.ike2117.wildycraft.world.teleport;

import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.carver.ArrivalArea;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
//? if >=26.1 {
import net.minecraft.world.level.portal.TeleportTransition;
//?} elif >=1.21 {
/*import net.minecraft.world.level.portal.DimensionTransition;
*///?}
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Finds where a home teleport ends: safe ground in the middle of Gielinor, or the place the player left from. */
final class HomeTeleportSpots {
    record Destination(ServerLevel level, double x, double y, double z, float yaw, float pitch) {
    }

    /** How far from a place that is no longer safe to look for one that is, sideways and up and down. */
    private static final int RADIUS = 8;
    private static final int HEIGHT = 16;
    private static final double HALF_WIDTH = 0.3;
    private static final double TALL = 1.8;
    /** Ground this far below the feet still carries them, as after leaving from a slab or a path. */
    private static final double SUPPORT = 0.25;
    /** People who arrive together do not land in each other's circle, if there is room. */
    private static final double APART = 3;

    private HomeTeleportSpots() {
    }

    /** Safe ground around Gielinor's origin, flat and away from other players if there is any; null if none is safe. */
    @Nullable
    static Destination arrival(ServerLevel gielinor, float yaw, float pitch) {
        for (boolean choosy : new boolean[]{true, false}) {
            for (int i = 0; i < columns(ArrivalArea.RADIUS); i++) {
                int x = column(i, false);
                int z = column(i, true);
                BlockPos feet = surface(gielinor, x, z);
                if (isSafe(gielinor, feet) && (!choosy || isRoomy(gielinor, feet))) {
                    return at(gielinor, feet, yaw, pitch);
                }
            }
        }
        return null;
    }

    /** Back to where the player came from, or to the closest thing to it that is left. Never in Gielinor. */
    static Destination back(ServerPlayer player, @Nullable HomeTeleportData.SavedReturn saved, Set<String> barred) {
        MinecraftServer server = player.level().getServer();
        Destination found = saved == null ? null : returnTo(saved, savedLevel(server, saved, barred));
        if (found == null) {
            found = respawn(player, barred);
        }
        return found == null ? worldSpawn(server.overworld(), player.getYRot(), player.getXRot()) : found;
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
    private static Destination returnTo(HomeTeleportData.SavedReturn saved, @Nullable ServerLevel level) {
        if (level == null) {
            return null;
        }
        if (isSafe(level, saved.x(), saved.y(), saved.z())) {
            return new Destination(level, saved.x(), saved.y(), saved.z(), saved.yaw(), saved.pitch());
        }
        BlockPos near = nearby(level, BlockPos.containing(saved.x(), saved.y(), saved.z()));
        return near == null ? null : at(level, near, saved.yaw(), saved.pitch());
    }

    /** The player's bed or respawn anchor, whose charge this does not use up; null without one that works outside Gielinor. */
    @Nullable
    private static Destination respawn(ServerPlayer player, Set<String> barred) {
        MinecraftServer server = player.level().getServer();
        //? if >=26.1 {
        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config == null) {
            return null;
        }
        ServerLevel level = server.getLevel(config.respawnData().dimension());
        if (level == null || !isUsable(level, barred)) {
            return null;
        }
        TeleportTransition found = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
        Vec3 spot = found.missingRespawnBlock() ? null : found.position();
        //?} else {
        /*BlockPos block = player.getRespawnPosition();
        ServerLevel level = server.getLevel(player.getRespawnDimension());
        if (block == null || level == null || !isUsable(level, barred)) {
            return null;
        }
        *///?}
        //? if >=1.21 && <26.1 {
        /*// True as for a player who comes back from the End, for whom no charge is used.
        DimensionTransition found = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
        Vec3 spot = found.missingRespawnBlock() ? null : found.pos();
        *///?}
        //? if <1.21 {
        /*Vec3 spot = net.minecraft.world.entity.player.Player.findRespawnPositionAndUseSpawnBlock(level, block,
                player.getRespawnAngle(), player.isRespawnForced(), true).orElse(null);
        *///?}
        return spot == null || !isSafe(level, spot.x, spot.y, spot.z) ? null
                : new Destination(level, spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
    }

    /** The overworld's spawn, whatever it is like if nothing safe is around it. */
    private static Destination worldSpawn(ServerLevel overworld, float yaw, float pitch) {
        //? if >=26.1 {
        BlockPos spawn = overworld.getRespawnData().pos();
        //?} else {
        /*BlockPos spawn = overworld.getSharedSpawnPos();
        *///?}
        BlockPos top = surface(overworld, spawn.getX(), spawn.getZ());
        BlockPos near = nearby(overworld, top);
        return at(overworld, near == null ? top : near, yaw, pitch);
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
    private static BlockPos nearby(ServerLevel level, BlockPos middle) {
        for (int i = 0; i < columns(RADIUS); i++) {
            BlockPos column = middle.offset(column(i, false), 0, column(i, true));
            for (int step = 0; step <= 2 * HEIGHT; step++) {
                BlockPos feet = column.above(step % 2 == 0 ? -step / 2 : (step + 1) / 2);
                if (isSafe(level, feet)) {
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
    private static boolean isRoomy(ServerLevel level, BlockPos feet) {
        for (BlockPos around : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 1))) {
            if (!isSafe(level, around)) {
                return false;
            }
        }
        return level.getNearestPlayer(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, APART, false) == null;
    }

    /** Whether somebody can stand on top of the whole block below. */
    private static boolean isSafe(ServerLevel level, BlockPos feet) {
        BlockPos ground = feet.below();
        return level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                && isSafe(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
    }

    /** Whether somebody can stand at exactly this place: ground below them, room for them, and nothing that harms or takes them. */
    static boolean isSafe(ServerLevel level, double x, double y, double z) {
        BlockPos feet = BlockPos.containing(x, y, z);
        if (level.isOutsideBuildHeight(feet.below()) || level.isOutsideBuildHeight(feet.above())
                || !level.getWorldBorder().isWithinBounds(feet)) {
            return false;
        }
        AABB body = new AABB(x - HALF_WIDTH, y, z - HALF_WIDTH, x + HALF_WIDTH, y + TALL, z + HALF_WIDTH);
        if (!level.noCollision(body) || level.noCollision(body.move(0, -SUPPORT, 0))) {
            return false;
        }
        BlockPos low = BlockPos.containing(body.minX, y - SUPPORT, body.minZ);
        BlockPos high = BlockPos.containing(body.maxX, body.maxY, body.maxZ);
        for (BlockPos touched : BlockPos.betweenClosed(low, high)) {
            BlockState state = level.getBlockState(touched);
            if (isHarmful(state) || !state.getFluidState().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isHarmful(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(BlockTags.PORTALS) || state.is(Blocks.END_GATEWAY)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.COBWEB)
                || state.is(Blocks.POINTED_DRIPSTONE);
    }
}
