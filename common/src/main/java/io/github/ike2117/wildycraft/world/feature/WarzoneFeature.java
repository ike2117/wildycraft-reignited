package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * What makes the Wilderness hard to cross, once for each chunk: trenches along the front lines, chasms and ridges in the
 * badlands, and vents of magma. Here and there lies the skeleton of something huge. {@link WarCratersFeature} adds the craters,
 * and {@link Battlefield} says where each of these is.
 */
public final class WarzoneFeature extends Feature<NoneFeatureConfiguration> {
    private static final long SALT = 0x424F4E4553303031L;
    private static final int BONES_CELL = 128;
    private static final double OFF_LAVA = 2;
    /** The most that a skeleton reaches from its middle. */
    private static final int BONES_REACH = 9;

    public WarzoneFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        Battlefield field = new Battlefield(context.level(), context.origin());
        FaultChasms chasms = new FaultChasms(field);
        BasaltRidges ridges = new BasaltRidges(field);
        boolean placed = false;
        for (int i = 0; i < Battlefield.CHUNK * Battlefield.CHUNK; i++) {
            int x = field.minX + i % Battlefield.CHUNK;
            int z = field.minZ + i / Battlefield.CHUNK;
            double scar = field.scar(x, z);
            if (field.isWild(x, z)) {
                placed |= WarTrenches.column(field, scar, x, z) || chasms.column(scar, x, z) || ridges.column(x, z);
            }
        }
        return placed | new MagmaVents(field).place() | new Pits(field.ground).fill(field) | bones(field);
    }

    /** One skeleton for each cell of a wide grid, in the chunk that has its middle. */
    private static boolean bones(Battlefield field) {
        int cellX = Math.floorDiv(field.minX, BONES_CELL);
        int cellZ = Math.floorDiv(field.minZ, BONES_CELL);
        RandomSource random = field.random(SALT, cellX, cellZ);
        int x = cellX * BONES_CELL + random.nextInt(BONES_CELL);
        int z = cellZ * BONES_CELL + random.nextInt(BONES_CELL);
        return field.contains(x, z) && field.isWild(x, z) && !field.structures.isNear(x, z, BONES_REACH) && field.ground.isEven(x, z, 4, 2) && !field.lava.isNear(x, z, 8, OFF_LAVA)
                && Ribs.place(field.ground, random, x, z, 6 + random.nextInt(3), 4);
    }
}
