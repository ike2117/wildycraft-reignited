package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A crag of the volcanic Wilderness: one high spire of basalt and a few lower ones that lean the same way, on a low terrace. */
public final class VolcanicSpiresFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 5;
    /** The most that the ground below may be higher or lower than in the middle. */
    private static final int UNEVEN = 4;
    private static final double OFF_LAVA = 2;
    private static final double SLOPE = 2.1;

    public VolcanicSpiresFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        Battlefield field = new Battlefield(context.level(), context.origin());
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        int x = origin.getX();
        int z = origin.getZ();
        int middle = field.ground.bare(x, z);
        if (middle == Ground.WET || !field.isUntouched(x, z) || field.lava.isNear(x, z, REACH, OFF_LAVA)) {
            return false;
        }
        double angle = random.nextDouble() * 2 * Math.PI;
        double[][] spires = new double[3 + random.nextInt(2)][];
        for (int i = 0; i < spires.length; i++) {
            double out = i == 0 ? 0 : 2 + random.nextDouble();
            double turned = angle + 1 + i * 2.1;
            spires[i] = new double[] {out * Math.cos(turned), out * Math.sin(turned), i == 0 ? 6.5 + random.nextInt(4) : 3.5 + random.nextInt(3)};
        }
        boolean placed = false;
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                int bare = field.ground.bare(x + dx, z + dz);
                if (bare != Ground.WET && Math.abs(bare - middle) <= UNEVEN) {
                    placed |= column(field, x + dx, z + dz, spires, dx, dz, 0.45 * (dx * Math.cos(angle) + dz * Math.sin(angle)));
                }
            }
        }
        return placed;
    }

    private static boolean column(Battlefield field, int x, int z, double[][] spires, int dx, int dz, double lean) {
        double highest = 0;
        for (double[] spire : spires) {
            highest = Math.max(highest, spire[2] - SLOPE * Math.hypot(dx - spire[0], dz - spire[1]) + lean);
        }
        // The terrace is two steps high, and has an uneven edge.
        double out = Math.hypot(dx, dz) + field.bends.getValue(x, 0, z);
        int terrace = out < REACH - 1.8 ? 2 : out < REACH - 0.5 ? 1 : 0;
        int spire = Mth.floor(highest);
        Block rock = spire > terrace ? Blocks.BASALT : GroundBlocks.SCORCHED;
        return field.raise(x, z, Math.max(spire, terrace), rock);
    }
}
