package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Makes the part of a river of lava that lies in one chunk. What a column gets depends on its place beside the river and on
 * nothing in the columns around it, so chunks fit together in any order. The bed and the banks are solid whatever was there
 * before, a cave or a slope. So the lava, which is all still, has nowhere to run.
 */
final class LavaRiverFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;
    /** Columns this far from the lava are blackened, and cut back where they would hang over it. */
    private static final double BLACKENED = 13;
    private static final double BANK = 2.6;
    private static final int BED = 3;
    /** The most that is cut away over a river. */
    private static final int GORGE = 48;
    private static final double BRIDGES = 84;
    private static final double BRIDGE = 3.2;
    private static final double BRIDGE_SPAN = 5;

    LavaRiverFeature() {
        super(NoneFeatureConfiguration.CODEC);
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
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int x = minX; x < minX + CHUNK; x++) {
            for (int z = minZ; z < minZ + CHUNK; z++) {
                LavaRivers.Place place = atlas.lavaRivers().near(atlas.warpX(x, z), atlas.warpZ(x, z));
                if (place != null && place.edge() < BLACKENED) {
                    column(level, context.random(), pos.set(x, 0, z), place);
                    placed = true;
                }
            }
        }
        return placed;
    }

    private static void column(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, LavaRivers.Place place) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1;
        if (place.edge() < 0) {
            channel(level, pos, place, top);
        } else {
            bank(level, random, pos, place, top);
        }
    }

    private static void channel(WorldGenLevel level, BlockPos.MutableBlockPos pos, LavaRivers.Place place, int top) {
        int surface = place.surface();
        int depth = place.edge() < -1.5 ? 3 : 2;
        clear(level, pos, surface, top);
        fill(level, pos, surface - depth - BED + 1, surface - depth, Blocks.BASALT);
        for (int y = surface - depth + 1; y <= surface; y++) {
            level.setBlock(pos.setY(y), Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        double toBridge = Math.abs(Mth.positiveModulo(place.along(), BRIDGES) - BRIDGES / 2);
        if (toBridge < BRIDGE / 2 && place.half() < BRIDGE_SPAN) {
            level.setBlock(pos.setY(surface + 2), Blocks.BASALT.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void bank(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, LavaRivers.Place place, int top) {
        double edge = place.edge();
        int surface = place.surface();
        // Up to 2 blocks over the lava at its edge. Farther out, a dam falls off where the land is lower and a gorge
        // climbs where it is higher.
        int lowest = surface + 2 - Mth.ceil(Math.max(0, edge - BANK) * 0.8);
        int highest = surface + 2 + Mth.floor(edge * 1.15);
        int height = Mth.clamp(top, lowest, highest);
        clear(level, pos, height, top);
        if (edge < BANK) {
            fill(level, pos, surface - BED - 3, height, Blocks.BASALT);
        } else if (top < height) {
            fill(level, pos, top - 1, height, Blocks.BASALT);
        }
        BlockState ground = level.getBlockState(pos.setY(height));
        if (!ground.getFluidState().isEmpty() || ground.isAir()) {
            return;
        }
        double burnt = 1 - (edge - BANK) / (BLACKENED - BANK);
        if (edge < 1.1 && random.nextInt(100) < 72 || edge < 2.2 && random.nextInt(100) < 22) {
            level.setBlock(pos, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else if (random.nextDouble() < burnt) {
            Block block = GroundBlocks.scorched(random);
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Takes away everything over a height. */
    private static void clear(WorldGenLevel level, BlockPos.MutableBlockPos pos, int height, int top) {
        for (int y = Math.min(top, height + GORGE); y > height; y--) {
            level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Makes a column solid. */
    private static void fill(WorldGenLevel level, BlockPos.MutableBlockPos pos, int from, int to, Block block) {
        for (int y = from; y <= to; y++) {
            BlockState state = level.getBlockState(pos.setY(y));
            if (!GroundBlocks.isSolid(state)) {
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
