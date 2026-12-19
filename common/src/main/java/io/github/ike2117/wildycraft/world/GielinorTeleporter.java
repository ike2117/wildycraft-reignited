package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import io.github.ike2117.wildycraft.block.RsPortalBlock;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

public final class GielinorTeleporter {
    private GielinorTeleporter() {
    }

    public static void transferPlayer(ServerPlayer player) {
        var source = player.level();
        ServerLevel level = source.getServer().getLevel(source.dimension() == ModDimensions.GIELINOR
                ? Level.OVERWORLD : ModDimensions.GIELINOR);
        if (level == null) return;
        BlockPos pos = nearest(level, player.blockPosition());
        if (pos == null) pos = makePortal(level, player.blockPosition());
        WildyPlayerState.of(player).lockRsPortal();
        // BlockRSPortal awarded Traveler on every transfer, in either direction.
        WildyAdvancements.award(player, "traveler");
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        //? if >=26.1 {
        player.teleportTo(level, x, y, z, java.util.Set.of(), player.getYRot(), player.getXRot(), true);
        //?} else {
        /*player.teleportTo(level, x, y, z, player.getYRot(), player.getXRot());
        *///?}
        // Forge ticks the player inside the connection tick, which restores its saved position afterward.
        player.connection.resetPosition();
        player.setDeltaMovement(0, 0, 0);
    }

    private static BlockPos nearest(ServerLevel level, BlockPos origin) {
        BlockPos best = null;
        double distance = Double.MAX_VALUE;
        var block = ModBlocks.RS_PORTAL.get();
        for (BlockPos pos : GielinorPortalData.get(level).positions()) {
            if (Math.abs(pos.getX() - origin.getX()) > 128 || Math.abs(pos.getZ() - origin.getZ()) > 128) continue;
            if (pos.distSqr(origin) < distance && level.getBlockState(pos).is(block)) {
                best = pos;
                distance = pos.distSqr(origin);
            }
        }
        for (int cx = (origin.getX() >> 4) - 8; cx <= (origin.getX() >> 4) + 8; cx++) {
            for (int cz = (origin.getZ() >> 4) - 8; cz <= (origin.getZ() >> 4) + 8; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                var sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    if (!sections[i].maybeHas(state -> state.is(block))) continue;
                    for (int k = 0; k < 4096; k++) {
                        int x = k & 15, z = k >> 4 & 15, y = k >> 8;
                        if (!sections[i].getBlockState(x, y, z).is(block)) continue;
                        BlockPos pos = new BlockPos(cx * 16 + x, level.getSectionYFromSectionIndex(i) * 16 + y, cz * 16 + z);
                        if (Math.abs(pos.getX() - origin.getX()) <= 128 && Math.abs(pos.getZ() - origin.getZ()) <= 128
                                && pos.distSqr(origin) < distance && !level.getBlockState(pos.below()).is(block)) {
                            best = pos;
                            distance = pos.distSqr(origin);
                        }
                    }
                }
            }
        }
        return best;
    }

    private static BlockPos makePortal(ServerLevel level, BlockPos origin) {
        BlockPos best = null;
        Direction along = Direction.EAST;
        //? if >=26.1 {
        int min = level.getMinY(), max = level.getMaxY();
        //?} else {
        /*int min = level.getMinBuildHeight(), max = level.getMaxBuildHeight() - 1;
        *///?}
        for (int radius = 1; radius >= 0 && best == null; radius--) {
            for (int x = -16; x <= 16; x++) {
                for (int z = -16; z <= 16; z++) {
                    int px = origin.getX() + x, pz = origin.getZ() + z;
                    int top = Math.min(max - 3, level.getHeight(Heightmap.Types.WORLD_SURFACE, px, pz));
                    var column = new BlockPos.MutableBlockPos();
                    for (int y = top; y > min; y--) {
                        if (!level.isEmptyBlock(column.set(px, y, pz))) continue;
                        while (y > min && level.isEmptyBlock(column.set(px, y - 1, pz))) y--;
                        if (y <= min) break;
                        var p = new BlockPos(px, y, pz);
                        if (best != null && p.distSqr(origin) >= best.distSqr(origin)) continue;
                        for (Direction dir : new Direction[]{Direction.EAST, Direction.SOUTH}) {
                            if (clear(level, p, dir, radius)) {
                                best = p;
                                along = dir;
                                break;
                            }
                        }
                    }
                }
            }
        }
        if (best == null) {
            best = new BlockPos(origin.getX(), Math.max(70, Math.min(max - 10, origin.getY())), origin.getZ());
            for (int i = 0; i < 2; i++) {
                for (int z = -1; z <= 1; z++) {
                    level.setBlockAndUpdate(best.offset(i, -1, z), ModBlocks.DENSE_STONE.get().defaultBlockState());
                    for (int y = 0; y < 4; y++) level.setBlockAndUpdate(best.offset(i, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int i = -1; i <= 2; i++) {
            for (int y = -1; y <= 3; y++) {
                if (i < 0 || i > 1 || y < 0 || y > 2) {
                    level.setBlockAndUpdate(best.relative(along, i).above(y), ModBlocks.DENSE_STONE.get().defaultBlockState());
                }
            }
        }
        RsPortalBlock.tryToCreatePortal(level, best);
        return best;
    }

    private static boolean clear(ServerLevel level, BlockPos base, Direction along, int radius) {
        for (int i = -1; i <= 2; i++) {
            for (int j = -radius; j <= radius; j++) {
                var pos = base.relative(along, i).relative(along.getClockWise(), j);
                if (!level.getBlockState(pos.below()).isSolid()) return false;
                for (int y = 0; y < 4; y++) if (!level.isEmptyBlock(pos.above(y))) return false;
            }
        }
        return true;
    }
}
