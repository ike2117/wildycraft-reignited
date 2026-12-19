package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

public final class GielinorSleepHandler {
    private GielinorSleepHandler() {
    }

    public static boolean blocked(ResourceKey<Level> dimension) {
        return dimension == ModDimensions.GIELINOR && !WildycraftConfig.enableRunescapeSpawning();
    }

    public static boolean skipDisabled(ServerLevel level) {
        return level.dimension() == ModDimensions.GIELINOR && !WildycraftConfig.enableRunescapeSleeping();
    }

    public static boolean explodeBed(Level level, BlockPos pos) {
        if (!blocked(level.dimension())) return false;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) return false;
        if (level instanceof ServerLevel server) {
            var facing = state.getValue(BedBlock.FACING);
            var head = state.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(facing);
            var foot = head.relative(facing.getOpposite());
            server.removeBlock(head, false);
            if (server.getBlockState(foot).getBlock() instanceof BedBlock) server.removeBlock(foot, false);
            Vec3 center = Vec3.atCenterOf(head);
            server.explode(null, server.damageSources().badRespawnPointExplosion(center), null,
                    center.x, center.y, center.z, 5.0F, true, Level.ExplosionInteraction.BLOCK);
        }
        return true;
    }

    //? if <26.1 {
    /*public static void finishSleep(ServerLevel level) {
        if (level.dimension() != ModDimensions.GIELINOR || skipDisabled(level)) return;
        ServerLevel overworld = level.getServer().overworld();
        long next = overworld.getDayTime() + 24000L;
        overworld.setDayTime(next - next % 24000L);
        overworld.setWeatherParameters(0, 0, false, false);
    }
    *///?}
}
