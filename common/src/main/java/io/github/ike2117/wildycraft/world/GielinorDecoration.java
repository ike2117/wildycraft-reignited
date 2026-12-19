package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.world.structure.GielinorStructures;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

final class GielinorDecoration {
    private final WorldGenLevel level;
    private final LegacyTerrain terrain;
    private final Random random;
    private final int x, z;

    GielinorDecoration(WorldGenLevel level, LegacyTerrain terrain, ChunkPos chunk) {
        this.terrain = terrain;
        long seed = terrain.seed;
        this.level = level;
        x = chunk.getMinBlockX();
        z = chunk.getMinBlockZ();
        random = new Random(seed);
        long k = random.nextLong() / 2 * 2 + 1;
        long l = random.nextLong() / 2 * 2 + 1;
        random.setSeed((x >> 4) * k + (z >> 4) * l ^ seed);
    }

    void populate() {
        if (random.nextInt(4) == 0) lake(Blocks.WATER);
        if (random.nextInt(8) == 0) lake(Blocks.LAVA);
        veins(Blocks.DIRT, 20, 256, 32);
        veins(Blocks.GRAVEL, 10, 256, 32);
        veins(Blocks.COAL_ORE, 20, 128, 16);
        veins(Blocks.IRON_ORE, 20, 64, 8);
        veins(Blocks.GOLD_ORE, 2, 32, 8);
        veins(Blocks.REDSTONE_ORE, 8, 16, 7);
        veins(Blocks.DIAMOND_ORE, 1, 16, 7);
        veins(Blocks.LAPIS_ORE, 1, 32, 6);
        veins(ModBlocks.ADAMANTITE_ORE.get(), 5, 40, -1);
        veins(ModBlocks.MITHRIL_ORE.get(), 7, 60, -1);
        veins(ModBlocks.RUNITE_ORE.get(), 3, 20, -1);
        // Use the same 1:1 Voronoi layer as the surface. Level.getBiome would jitter the
        // boundaries using the Overworld seed even when UseCustomSeed is enabled.
        terrain.selectArea(x + 8, z + 8);
        Block top = terrain.surface(8, 8).top();
        boolean forest = top == ModBlocks.GIELINOR_SOIL.get();
        boolean giant = top == ModBlocks.ASH.get() || top == ModBlocks.TAINTED_EARTH.get() || top == ModBlocks.BASALT.get();
        if (forest || giant) {
            int count = (forest ? 4 : 1) + (random.nextInt(10) == 0 ? 1 : 0);
            for (int i = 0; i < count; i++) {
                BlockPos p = surface();
                var tree = new GielinorTreeGen();
                if (forest) tree.generateRsTree(level, random, p);
                else tree.generateBloodwoodGiantTree(level, random, p.getX(), p.getY(), p.getZ());
            }
        }
        if (forest) {
            for (int i = 0; i < 32; i++) {
                //? if >=1.21 {
                Block grass = Blocks.SHORT_GRASS;
                //?} else {
                /*Block grass = Blocks.GRASS;
                *///?}
                BlockPos p = surface();
                if (level.getBlockState(p.below()).is(ModBlocks.GIELINOR_SOIL.get())) {
                    set(p, i == 0 ? Blocks.POPPY : i < 4 ? Blocks.DANDELION : grass);
                }
            }
        }
        for (int i = 0; i < 10; i++) {
            BlockPos p = surface();
            if (Blocks.SUGAR_CANE.defaultBlockState().canSurvive(level, p)) {
                int height = 2 + random.nextInt(random.nextInt(3) + 1);
                for (int h = 0; h < height; h++) set(p.above(h), Blocks.SUGAR_CANE);
            }
        }
        if (random.nextInt(4) == 0) {
            BlockPos p = surface();
            Block mushroom = random.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM;
            if (mushroom.defaultBlockState().canSurvive(level, p)) set(p, mushroom);
        }
        for (int i = 0; i < 70; i++) spring(i < 50 ? Blocks.WATER : Blocks.LAVA);
        for (int i = 8; i < 24; i++) {
            for (int j = 8; j < 24; j++) {
                if (terrain.surface(i - 8, j - 8).top() != Blocks.SNOW_BLOCK) continue;
                BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x + i, 0, z + j));
                if (level.getBlockState(p.below()).is(Blocks.WATER)) set(p.below(), Blocks.ICE);
                if (level.isEmptyBlock(p) && Blocks.SNOW.defaultBlockState().canSurvive(level, p)) set(p, Blocks.SNOW);
            }
        }
        // WorldGenHandler: the Wilderness ruins and the nine Gielinor structures, clipped to this chunk.
        GielinorStructures.decorateChunk(level, terrain, new ChunkPos(x >> 4, z >> 4));
    }

    private BlockPos surface() {
        return level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG,
                new BlockPos(x + 8 + random.nextInt(16), 0, z + 8 + random.nextInt(16)));
    }

    private void set(BlockPos p, Block block) {
        if (p.getY() >= 0 && p.getY() < 256 && p.getX() >= x - 16 && p.getX() < x + 32
                && p.getZ() >= z - 16 && p.getZ() < z + 32) {
            level.setBlock(p, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void veins(Block ore, int count, int limit, int size) {
        for (int i = 0; i < count; i++) {
            int px = x + random.nextInt(16) + 8;
            int py = ore == Blocks.LAPIS_ORE ? random.nextInt(16) + random.nextInt(16) : random.nextInt(limit);
            int pz = z + random.nextInt(16) + 8;
            int n = size < 0 ? random.nextInt(9) : size;
            float angle = random.nextFloat() * (float) Math.PI;
            double dx = Mth.sin(angle) * n / 8F, dz = Mth.cos(angle) * n / 8F;
            int y1 = py + random.nextInt(3) - 2, y2 = py + random.nextInt(3) - 2;
            for (int step = 0; step <= n; step++) {
                double width = random.nextDouble() * n / 16;
                if (n == 0) break;
                double radius = ((Mth.sin(step * (float) Math.PI / n) + 1) * width + 1) / 2;
                double cx = px + dx - 2 * dx * step / n;
                double cy = y1 + (y2 - y1) * (double) step / n;
                double cz = pz + dz - 2 * dz * step / n;
                for (int a = Mth.floor(cx - radius); a <= cx + radius; a++) {
                    for (int b = Math.max(1, Mth.floor(cy - radius)); b <= cy + radius && b < limit; b++) {
                        for (int c = Mth.floor(cz - radius); c <= cz + radius; c++) {
                            double u = a + 0.5 - cx, v = b + 0.5 - cy, w = c + 0.5 - cz;
                            if (u * u + v * v + w * w >= radius * radius) continue;
                            var p = new BlockPos(a, b, c);
                            if (level.getBlockState(p).is(Blocks.STONE)) set(p, ore);
                        }
                    }
                }
            }
        }
    }

    private void spring(Block fluid) {
        int px = x + 8 + random.nextInt(16);
        int y = fluid == Blocks.WATER ? random.nextInt(random.nextInt(248) + 8)
                : random.nextInt(random.nextInt(random.nextInt(240) + 8) + 8);
        var p = new BlockPos(px, y, z + 8 + random.nextInt(16));
        if (!level.getBlockState(p.above()).is(Blocks.STONE) || !level.getBlockState(p.below()).is(Blocks.STONE)
                || !(level.isEmptyBlock(p) || level.getBlockState(p).is(Blocks.STONE))) return;
        int air = 0, stone = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            var state = level.getBlockState(p.relative(dir));
            if (state.isAir()) air++;
            if (state.is(Blocks.STONE)) stone++;
        }
        if (air == 1 && stone == 3) {
            set(p, fluid);
            level.scheduleTick(p, fluid.defaultBlockState().getFluidState().getType(), 0);
        }
    }

    private void lake(Block fluid) {
        int px = x + random.nextInt(16);
        int y = fluid == Blocks.WATER ? random.nextInt(128) : random.nextInt(random.nextInt(120) + 8);
        int pz = z + random.nextInt(16);
        if (fluid == Blocks.LAVA && y >= 63 && random.nextInt(10) != 0) return;
        while (y > 5 && level.isEmptyBlock(new BlockPos(px, y, pz))) y--;
        if (y <= 5) return;
        boolean[] mask = new boolean[2048];
        int count = random.nextInt(4) + 4;
        for (int i = 0; i < count; i++) {
            double w = random.nextDouble() * 6 + 3, h = random.nextDouble() * 4 + 2, d = random.nextDouble() * 6 + 3;
            double cx = random.nextDouble() * (14 - w) + 1 + w / 2;
            double cy = random.nextDouble() * (4 - h) + 2 + h / 2;
            double cz = random.nextDouble() * (14 - d) + 1 + d / 2;
            for (int a = 1; a < 15; a++) for (int b = 1; b < 7; b++) for (int c = 1; c < 15; c++) {
                double u = (a - cx) * 2 / w, v = (b - cy) * 2 / h, t = (c - cz) * 2 / d;
                if (u * u + v * v + t * t < 1) mask[a * 128 + c * 8 + b] = true;
            }
        }
        for (int i = 0; i < mask.length; i++) {
            if (!mask[i]) continue;
            var p = new BlockPos(px + (i >> 7), y - 4 + (i & 7), pz + (i >> 3 & 15));
            for (Direction dir : Direction.values()) {
                if (mask[i + dir.getStepX() * 128 + dir.getStepZ() * 8 + dir.getStepY()]) continue;
                var state = level.getBlockState(p.relative(dir));
                if ((i & 7) + dir.getStepY() >= 4 ? !state.getFluidState().isEmpty() : !state.isSolid() && !state.is(fluid)) return;
            }
        }
        for (int i = 0; i < mask.length; i++) {
            if (mask[i]) set(new BlockPos(px + (i >> 7), y - 4 + (i & 7), pz + (i >> 3 & 15)), (i & 7) < 4 ? fluid : Blocks.AIR);
        }
    }
}
