package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * The level ground at the origin that every world keeps free for Lumbridge Castle, on the bank of the {@link LumbridgeRiver Lum}.
 * The terrain is flat all over the square, dry and without caves, lakes and trees. Around it the ground goes over into the land
 * as that would be anyway. {@link LumbridgeCastleStructure} builds there.
 *
 * @param x the middle of the square, which is the lowest corner of the block there: it reaches from {@code x - HALF} to
 *        {@code x + HALF - 1}
 * @param z the same along Z
 * @param river which side of the square is at the water
 */
public record LumbridgeSite(int x, int z, Direction river) {
    /** Where it is in every world. The castle's court, where the Chronicle takes players, is on it at X 0 and Z 0. */
    static final LumbridgeSite HERE = new LumbridgeSite(-12, 0, Direction.EAST);
    /** Half the width of the square in blocks, so it is 56 x 56. A multiple of 4, as biomes and terrain are sampled every 4 blocks. */
    public static final int HALF = 28;
    /** The Y of the ground's highest block, about as high as the banks are anyway. The river's is 62. */
    public static final int SURFACE = 68;
    /** Caves below this Y are far enough down for foundations and cellars. */
    private static final int BOTTOM = 40;
    /** They also leave alone this many blocks beside the square, or a ravine would run along its walls. */
    private static final int CAVE_MARGIN = 6;
    /** Towards the river the castle stands on more than the square, up to the posts of its landing. */
    private static final int RIVER_CAVE_MARGIN = LumbridgeCastleStructure.FARTHEST - HALF + CAVE_MARGIN;
    /** The same along the river for what stands beside the castle, and for the path that leads there from its gate. */
    private static final int BRIDGE_FROM = LumbridgeBridgeLayout.MID - 14 - CAVE_MARGIN;
    private static final int BRIDGE_TO = LumbridgeBridgeLayout.MID + 30 + CAVE_MARGIN;
    private static final int PATH_FROM = -9 - CAVE_MARGIN;

    /** The planned height of the ground: halfway up the highest block, where rounding does not matter. */
    private static final double HEIGHT = SURFACE + 0.5;
    /** The ground goes over into the land's own within so many blocks of the square, and within fewer where that is under water. */
    static final int APRON = 28;
    private static final double SHORE_APRON = 14;
    /** Heights between which land becomes water in that respect. */
    private static final double WET = 60;
    private static final double DRY = 65.5;
    /**
     * One would see the square in the steps around it, so on land the level ground goes on for up to so many blocks beyond it, and the apron
     * is up to this part wider or narrower than usual. Both follow the noise that bends borders, but finer and at another height.
     */
    private static final double SPILL = 14;
    /** By the water it is no more than this, or the bank would be too steep and the river too narrow. */
    private static final double SHORE_SPILL = 3;
    /** That is so on land that is lower than the first of these. From the second, the level ground goes on as far as it may. */
    private static final double SPILL_FROM = 63.5;
    private static final double SPILL_TO = 67;
    private static final double RAGGED = 0.5;
    private static final double RAGGEDNESS = 1.8;
    private static final double RAGGED_AT = 160_000;
    private static final double FINER = 14;
    /** The same noise once more, for bends some 10 to 25 blocks long. The first has too few of them for a side of the square. */
    private static final double BENDS = 1.2;
    private static final double BENDS_AT = 170_000;
    private static final double FINEST = 34;
    /** How far the 3D noise may move the ground at the apron's edge, in blocks. There it begins to be free. */
    private static final double LEEWAY = 12;
    private static final double BLOCKS_PER_OFFSET = 128;
    /** So much that the noise is free anywhere, in units of the offset. No more than the terrain's functions may return. */
    static final double FREE = 4;

    /** The site in a level, or null if that is another dimension. */
    public static @Nullable LumbridgeSite find(ServerLevel level) {
        return GielinorLands.find(level) == null ? null : HERE;
    }

    /** The site in the world whose terrain a sampler belongs to, or null if that is not Gielinor's. No chunk has to be there. */
    public static @Nullable LumbridgeSite of(Climate.Sampler sampler) {
        return GielinorLands.ofTerrain(sampler) == null ? null : HERE;
    }

    /** The first free block above the middle of the ground. */
    public BlockPos middle() {
        return new BlockPos(x, SURFACE + 1, z);
    }

    /** Whether a column is in the square or no more than {@code margin} blocks beside it. */
    public boolean covers(int blockX, int blockZ, int margin) {
        return blockX >= x - HALF - margin && blockX < x + HALF + margin && blockZ >= z - HALF - margin && blockZ < z + HALF + margin;
    }

    /** Whether caves have to leave a block alone. */
    public boolean supports(int blockX, int blockY, int blockZ) {
        return blockY >= BOTTOM && carries(blockX, blockZ, 0);
    }

    /**
     * Whether caves have to leave a block alone for the sake of the bridge or the dock beside the castle. Only asked in chunks that have a part of that,
     * as this goes on over the river without an end.
     */
    public boolean supportsBridge(int blockX, int blockY, int blockZ) {
        if (blockY < BOTTOM) {
            return false;
        }
        Direction along = river.getClockWise();
        int out = (blockX - x) * river.getStepX() + (blockZ - z) * river.getStepZ();
        int aside = (blockX - x) * along.getStepX() + (blockZ - z) * along.getStepZ();
        return aside >= BRIDGE_FROM && aside <= BRIDGE_TO || out < 0 && aside >= PATH_FROM && aside <= BRIDGE_TO;
    }

    /** Whether a column is below the castle or so close to that that no cave may be there, or no more than {@code more} blocks beside such a one. */
    private boolean carries(int blockX, int blockZ, int more) {
        int beyond = RIVER_CAVE_MARGIN - CAVE_MARGIN;
        int west = river == Direction.WEST ? beyond : 0;
        int east = river == Direction.EAST ? beyond : 0;
        int north = river == Direction.NORTH ? beyond : 0;
        int south = river == Direction.SOUTH ? beyond : 0;
        int margin = HALF + CAVE_MARGIN + more;
        return blockX >= x - margin - west && blockX < x + margin + east && blockZ >= z - margin - north && blockZ < z + margin + south;
    }

    /** Whether any of a chunk's blocks may be ones that caves have to leave alone. */
    public boolean supportsChunk(int minBlockX, int minBlockZ) {
        return carries(minBlockX, minBlockZ, 15) && carries(minBlockX + 15, minBlockZ + 15, 15);
    }

    /** Whether this shapes the ground at a position at all. */
    boolean reaches(double blockX, double blockZ) {
        double most = HALF + SPILL + APRON * (1 + RAGGED);
        return Math.abs(blockX - x) < most && Math.abs(blockZ - z) < most;
    }

    /** How far out of the square a position is, from 0 to 1 at the end of the apron and beyond. {@code offset} is the land's own. */
    private double outside(NormalNoise borders, double blockX, double blockZ, double offset) {
        double dx = Math.max(0, Math.abs(blockX - x) - HALF);
        double dz = Math.max(0, Math.abs(blockZ - z) - HALF);
        if (dx == 0 && dz == 0) {
            return 0;
        }
        double ragged = folded(RAGGEDNESS * borders.getValue(blockX * FINER, RAGGED_AT, blockZ * FINER)
                + BENDS * borders.getValue(blockX * FINEST, BENDS_AT, blockZ * FINEST));
        double height = (offset + 1) * BLOCKS_PER_OFFSET;
        double land = GielinorClimate.smoothstep(WET, DRY, height);
        double spill = Mth.lerp(GielinorClimate.smoothstep(SPILL_FROM, SPILL_TO, height), SHORE_SPILL, SPILL) * (1 + ragged) / 2;
        // Short on the water's side, so that the river stays as wide as it is.
        double beyond = Math.sqrt(dx * dx + dz * dz) - spill;
        return Mth.clamp(beyond / Mth.lerp(land, SHORE_APRON, APRON * (1 + RAGGED * ragged)), 0, 1);
    }

    /** Turns back at -1 and 1. Cut off there instead, noise would stay the same for long stretches and leave straight steps along the square. */
    private static double folded(double noise) {
        double within = Mth.clamp(noise, -3, 3);
        return Math.abs(within) <= 1 ? within : Math.copySign(2, within) - within;
    }

    /** What makes the ground level: how much it adds to the terrain's height offset. */
    double level(NormalNoise borders, double blockX, double blockZ, double offset) {
        double own = 1 - GielinorClimate.smoothstep(0, 1, outside(borders, blockX, blockZ, offset));
        return own * (GielinorClimate.offsetOf(HEIGHT) - offset);
    }

    /** How far the 3D noise may move the ground from its planned height, up or down, in units of the offset. */
    double leeway(NormalNoise borders, double blockX, double blockZ, double offset) {
        double outside = outside(borders, blockX, blockZ, offset);
        return outside >= 1 ? FREE : outside * LEEWAY / BLOCKS_PER_OFFSET;
    }
}
