package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.world.GielinorBiome;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.biome.Biome;
*///?}
import net.minecraft.util.RandomSource;

/**
 * What hangs in the air of some lands and that a biome's file cannot ask for. A biome has only one particle before 26.1: the second
 * one of the Wilderness comes from here. Nothing is allocated for it but the particles.
 */
public final class GielinorAmbience {
    /** Places to look at in one tick, half of them close by. That makes about as many as the shares in biomes.py do. */
    private static final int TRIES = 8;
    private static final int NEAR = 16;
    private static final int FAR = 32;

    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    /** Called once for every tick of the client. */
    public void clientTick(Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null || mc.isPaused() || level.dimension() != GielinorWorld.GIELINOR) {
            return;
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i < TRIES; i++) {
            int reach = i % 2 == 0 ? NEAR : FAR;
            pos.set(player.getBlockX() + random.nextInt(reach) - random.nextInt(reach),
                    player.getBlockY() + random.nextInt(reach) - random.nextInt(reach),
                    player.getBlockZ() + random.nextInt(reach) - random.nextInt(reach));
            //? if <26.1
            /*hang(level, random);*/
        }
    }

    //? if <26.1 {
    /*private void hang(ClientLevel level, RandomSource random) {
        Holder<Biome> biome = level.getBiome(pos);
        boolean burnt = biome.is(GielinorBiome.WILDERNESS.key());
        // Half as many embers as there is smoke.
        boolean volcanic = biome.is(GielinorBiome.WILDERNESS_VOLCANIC.key()) && random.nextBoolean();
        if ((burnt || volcanic) && level.isEmptyBlock(pos)) {
            level.addParticle(burnt ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME, pos.getX() + random.nextDouble(),
                    pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0, 0);
        }
    }
    *///?}
}
