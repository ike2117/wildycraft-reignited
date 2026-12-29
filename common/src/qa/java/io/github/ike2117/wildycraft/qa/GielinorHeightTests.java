package io.github.ike2117.wildycraft.qa;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.world.GielinorSky;
import net.minecraft.client.renderer.DimensionSpecialEffects;
*///?} else {
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
//?}

/** Gielinor's height bounds and cloud height (uses client sky check before 26.1). */
final class GielinorHeightTests {
    private static final int TOP = GielinorPeakHeightTests.TOP;
    private static final int CLOUDS = 256;

    private GielinorHeightTests() {
    }

    /** The bottom is at Y 0, blocks can be placed up to Y 383, and only the peaks reach the clouds. */
    static void bounds(QaContext q) {
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            QaContext.equal(level.dimensionType().minY(), 0, "the bottom of Gielinor");
            QaContext.equal(level.dimensionType().height(), TOP + 1, "the height of Gielinor");
            for (int y : new int[] {TOP, 340}) {
                BlockPos pos = new BlockPos(3, y, 3);
                QaContext.check(level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS)
                        && level.getBlockState(pos).is(Blocks.STONE), "no block can be placed at Y " + y);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            QaContext.check(!level.setBlock(new BlockPos(3, -1, 3), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS),
                    "a block can be placed below Y 0");
        });
        QaContext.equal(Math.round(clouds(q)), CLOUDS, "the height of the clouds");
    }

    private static float clouds(QaContext q) {
        //? if <26.1 {
        /*return q.client(() -> {
            DimensionSpecialEffects effects = DimensionSpecialEffects.forType(GielinorMap.level(q).dimensionType());
            QaContext.check(effects instanceof GielinorSky, "Gielinor's sky is " + effects);
            return effects.getCloudHeight();
        });
        *///?} else {
        return q.server(() -> GielinorMap.level(q).environmentAttributes()
                .getValue(EnvironmentAttributes.CLOUD_HEIGHT, new Vec3(0, CLOUDS, 0)));
        //?}
    }
}
