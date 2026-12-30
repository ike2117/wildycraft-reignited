package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.Fluids;

/**
 * The banks at the bridge or the dock beside Lumbridge Castle, while one of their chunks is generated: which columns are in the river, and how high the
 * ground is to be. The answers do not depend on which of the chunks around are finished.
 */
final class LumbridgeBank {
    /** How far the shore is looked for. */
    private static final int SHORE = 4;
    /** So many blocks at most does the land rise with each from the shore, where it is raised. */
    private static final double STEEPEST = 1.2;

    private final WorldGenLevel level;
    private final LevelHeightAccessor heightAccessor;
    private final ChunkGenerator generator;
    private final RandomState random;
    private final LumbridgeBridgePlan plan;
    private final LumbridgeBridgeLayout layout;
    private final Long2ObjectMap<Boolean> wet = new Long2ObjectOpenHashMap<>();

    LumbridgeBank(WorldGenLevel level, ChunkGenerator generator, LumbridgeBridgePlan plan, LumbridgeBridgeLayout layout) {
        this.level = level;
        this.heightAccessor = LumbridgeCastleStructure.aboveWater(level);
        this.generator = generator;
        this.random = level.getLevel().getChunkSource().randomState();
        this.plan = plan;
        this.layout = layout;
    }

    /** Whether the river is in a column, or was before anything was built there. No more than {@link #SHORE} blocks from the chunk. */
    boolean isWet(int x, int z) {
        long column = LumbridgeBridgeLayout.column(x, z);
        Boolean known = wet.get(column);
        if (known == null) {
            known = look(x, z);
            wet.put(column, known);
        }
        return known;
    }

    private boolean look(int x, int z) {
        BlockPos pos = plan.at(x, LumbridgeBridgeLayout.WATER, z);
        if (!isBuilt(x, z)) {
            return level.getFluidState(pos).is(Fluids.WATER);
        }
        // The chunk over there may have it already or not. So this asks the terrain, which takes longer.
        return generator.getFirstOccupiedHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, random) < pos.getY();
    }

    /** Whether the bridge, what it stands on or the castle may be in the water of a column. */
    private boolean isBuilt(int x, int z) {
        return layout.cell(x, LumbridgeBridgeLayout.WATER, z) != null || layout.root(x, z) != null
                || x >= LumbridgeBridgePlan.CASTLE_WEST && x <= LumbridgeBridgePlan.CASTLE_EAST && z <= LumbridgeBridgePlan.CASTLE_SOUTH;
    }

    boolean isAtShore(int x, int z) {
        return isWet(x + 1, z) || isWet(x - 1, z) || isWet(x, z + 1) || isWet(x, z - 1);
    }

    boolean isNearLand(int x, int z) {
        return away(x, z, false) <= SHORE;
    }

    /** How far it is to the closest column in the river, or to the closest on land. */
    private double away(int x, int z, boolean isWet) {
        double least = 2 * SHORE + 1;
        for (int dx = -SHORE; dx <= SHORE; dx++) {
            for (int dz = -SHORE; dz <= SHORE; dz++) {
                double away = Math.hypot(dx, dz);
                if (away < least && isWet(x + dx, z + dz) == isWet) {
                    least = away;
                }
            }
        }
        return least;
    }

    /** How high the ground of a column on land is to be, if its highest block is at y {@code top} now. */
    int ground(int x, int z, int top) {
        int ground = top;
        for (LumbridgeBridgeLayout.Ground each : layout.grounds()) {
            int height = ground(each, x, z, top);
            ground = height == top ? ground : height;
        }
        return ground;
    }

    private int ground(LumbridgeBridgeLayout.Ground ground, int x, int z, int top) {
        Long2IntMap wanted = ground.wanted();
        long here = LumbridgeBridgeLayout.column(x, z);
        if (wanted.containsKey(here)) {
            return wanted.get(here);
        }
        double least = ground.reach();
        int height = top;
        for (int dx = -ground.reach(); dx <= ground.reach(); dx++) {
            for (int dz = -ground.reach(); dz <= ground.reach(); dz++) {
                long column = LumbridgeBridgeLayout.column(x + dx, z + dz);
                double away = Math.hypot(dx, dz);
                if (away <= least && away < ground.reach() && wanted.containsKey(column)) {
                    height = away < least ? wanted.get(column) : Math.min(height, wanted.get(column));
                    least = away;
                }
            }
        }
        // Less and less with the distance.
        int moved = (int) Math.round(height + (top - height) * GielinorClimate.smoothstep(0, 1, least / ground.reach()));
        if (moved <= top) {
            return moved;
        }
        // Down at the water, the bank stays a bank.
        return Math.min(moved, Math.max(top, LumbridgeBridgeLayout.WATER + (int) Math.round(STEEPEST * away(x, z, true))));
    }
}
