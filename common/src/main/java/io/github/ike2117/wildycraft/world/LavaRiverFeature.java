package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * Makes the part of a river of lava that lies in one chunk. What a column gets depends on its place beside the river and on
 * those of the four columns next to it, never on their blocks, so chunks fit together in any order. The bed and the banks
 * are solid whatever was there before, a cave or a slope. Where the river goes down a step, a sill of magma holds the lava
 * above it back. So the lava, which is all still, has nowhere to run.
 */
final class LavaRiverFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;
    /** The chunk and one column to each side. */
    private static final int WIDTH = CHUNK + 2;
    /** Columns this far from the lava are cut back where they would hang over it, and raised where it would run out. */
    private static final double SHAPED = 13;
    /** The burnt ground along the lava is this wide, and wider or narrower by the other. */
    private static final double BLACKENED = 5;
    private static final double RAGGED = 2.5;
    private static final double GLOWING = 1.1;
    private static final double BANK = 2.6;
    /** How far a bank stands over the lava at its edge. */
    private static final int BRIM = 2;
    /** How many blocks below the top of burnt ground are burnt as well. */
    private static final int SIDE = 3;
    private static final int BED = 3;
    private static final int DEEPEST = 3;
    /** The most that is cut away over a river. */
    private static final int GORGE = 48;

    LavaRiverFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /**
     * What a column and the four beside it have to do with each other.
     *
     * @param lowest  the lowest surface of lava among them, down to whose bed the column has to be solid
     * @param highest the highest lava that all of the four hold back
     */
    private record Column(LavaRivers.Place place, int lowest, int highest) {
        static Column of(LavaRivers.Place[] places, LavaRivers.Place place, int index) {
            int lowest = place.surface();
            int highest = place.surface();
            for (int i = 0; i < 4; i++) {
                LavaRivers.Place beside = places[index + (i < 2 ? 1 : WIDTH) * (i % 2 == 0 ? 1 : -1)];
                if (beside != null && beside.edge() < BANK) {
                    lowest = Math.min(lowest, beside.surface());
                    highest = Math.min(highest, beside.surface() + (beside.edge() < 0 ? 0 : BRIM));
                }
            }
            return new Column(place, lowest, highest);
        }

        int foot() {
            return lowest - DEEPEST - BED + 1;
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        GielinorAtlas atlas = GielinorAtlas.find(level.getLevel().getChunkSource().randomState().sampler());
        if (atlas == null) {
            return false;
        }
        BlockPos origin = context.origin();
        int minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
        int minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
        LavaRivers.Place[] places = places(atlas, minX - 1, minZ - 1);
        NormalNoise bends = LavaCracks.of(level).bends();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < CHUNK * CHUNK; i++) {
            int index = (i / CHUNK + 1) * WIDTH + i % CHUNK + 1;
            LavaRivers.Place place = places[index];
            if (place != null) {
                pos.set(minX + i % CHUNK, 0, minZ + i / CHUNK);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1;
                Column column = Column.of(places, place, index);
                placed |= place.edge() < 0 ? channel(level, pos, column, top) : bank(level, bends, pos, column, top);
            }
        }
        return placed;
    }

    /** The columns of a chunk and those around it, row by row. Those too far from a river are null. */
    private static LavaRivers.Place[] places(GielinorAtlas atlas, int minX, int minZ) {
        LavaRivers.Place[] places = new LavaRivers.Place[WIDTH * WIDTH];
        for (int i = 0; i < places.length; i++) {
            int x = minX + i % WIDTH;
            int z = minZ + i / WIDTH;
            LavaRivers.Place place = atlas.lavaRivers().near(atlas.warpX(x, z), atlas.warpZ(x, z));
            places[i] = place != null && place.edge() < SHAPED ? place : null;
        }
        return places;
    }

    private static boolean channel(WorldGenLevel level, BlockPos.MutableBlockPos pos, Column column, int top) {
        int surface = column.place().surface();
        int bed = surface - (column.place().edge() < -1.5 ? DEEPEST : 2);
        boolean placed = clear(level, pos, surface, top);
        placed |= fill(level, pos, column.foot(), bed);
        for (int y = bed + 1; y <= surface; y++) {
            Block block = y <= column.highest() ? Blocks.LAVA : Blocks.MAGMA_BLOCK;
            placed |= level.setBlock(pos.setY(y), block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return placed;
    }

    private static boolean bank(WorldGenLevel level, NormalNoise bends, BlockPos.MutableBlockPos pos, Column column, int top) {
        double edge = column.place().edge();
        int brim = column.place().surface() + BRIM;
        // Farther out than the bank, a dam falls off where the land is lower and a gorge climbs where it is higher.
        int lowest = brim - Mth.ceil(Math.max(0, edge - BANK) * 0.8);
        int highest = brim + Mth.floor(edge * 1.15);
        int height = Mth.clamp(top, lowest, highest);
        boolean placed = clear(level, pos, height, top);
        if (edge < BANK) {
            placed |= fill(level, pos, column.foot(), height);
        } else if (top < height) {
            placed |= fill(level, pos, top - 1, height);
        }
        if (!GroundBlocks.isEarth(level.getBlockState(pos.setY(height)))) {
            return placed;
        }
        if (edge < BLACKENED + RAGGED * bends.getValue(pos.getX(), 0, pos.getZ())) {
            Block burnt = edge < GLOWING ? Blocks.MAGMA_BLOCK : GroundBlocks.SCORCHED;
            placed |= level.setBlock(pos, burnt.defaultBlockState(), Block.UPDATE_CLIENTS);
            placed |= blackenSide(level, pos, height);
        }
        return placed;
    }

    /** Blackens the rock below the top of a bank too, as its side can be seen from the river. */
    private static boolean blackenSide(WorldGenLevel level, BlockPos.MutableBlockPos pos, int height) {
        boolean placed = false;
        for (int y = height - SIDE; y < height; y++) {
            if (GroundBlocks.isEarth(level.getBlockState(pos.setY(y)))) {
                placed |= level.setBlock(pos, GroundBlocks.SCORCHED.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }

    /** Takes away everything over a height. */
    private static boolean clear(WorldGenLevel level, BlockPos.MutableBlockPos pos, int height, int top) {
        boolean placed = false;
        for (int y = Math.min(top, height + GORGE); y > height; y--) {
            placed |= level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return placed;
    }

    /** Makes a column solid. Trees that reach over from the next chunk would burn or rot away, so they do not count. */
    private static boolean fill(WorldGenLevel level, BlockPos.MutableBlockPos pos, int from, int to) {
        boolean placed = false;
        for (int y = from; y <= to; y++) {
            if (!GroundBlocks.isEarth(level.getBlockState(pos.setY(y)))) {
                placed |= level.setBlock(pos, Blocks.BASALT.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return placed;
    }
}
