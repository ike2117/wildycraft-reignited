package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.GroundBlocks;
//? if >=26.1
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
//? if <26.1
/*import net.minecraft.core.particles.ParticleTypes;*/
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
//? if >=26.1 {
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttributes;
//?} else {
/*import net.minecraft.world.level.biome.AmbientParticleSettings;
*///?}
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What hangs in the air of some lands and that a biome's file cannot ask for: the mist and the bubbles of Morytania. A biome also has
 * only one particle before 26.1: the second one of the Wilderness comes from here. And over the water, what hangs in the air and sounds
 * in the lands around it: see {@link GielinorAir}. Nothing is allocated for it but the particles and the sounds.
 */
public final class GielinorAmbience {
    //? if <26.1 {
    /*/^* Places to look at in one tick, half of them close by. For the Wilderness that makes about as many as the shares in biomes.py do. ^/
    private static final int TRIES = 8;
    *///?}
    private static final int NEAR = 16;
    private static final int FAR = 32;
    /** The same for the ground of Morytania, which is only found in a few of these. */
    private static final int LOW_TRIES = 12;
    private static final int AROUND = 22;
    /** How far below and above the feet that is. */
    private static final int BELOW = 5;
    private static final int HEIGHTS = 8;
    /** No mist rises this close to the player, as it would fill the screen. */
    private static final double CLEAR = 5;

    /** The game tries this many places within {@link #NEAR} and as many within {@link #FAR} for each particle of a biome in every tick. */
    private static final int GAME_TRIES = 667;

    private final GielinorAir air = new GielinorAir();
    private final ShoreSounds sounds = new ShoreSounds();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    /** Called once for every tick of the client. */
    public void clientTick(Minecraft mc) {
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null) {
            sounds.leave();
            return;
        }
        if (player == null || mc.isPaused()) {
            return;
        }
        RandomSource random = level.getRandom();
        if (level.dimension() != GielinorWorld.GIELINOR) {
            sounds.tick(mc, air, false, random);
            return;
        }
        air.lookAround(level, level.getGameTime(), GielinorAir.range(mc), player.getX(), player.getZ());
        sounds.tick(mc, air, air.isWater(level.getBiomeManager().getNoiseBiomeAtPosition(player.getX(), player.getY(), player.getZ())), random);
        if (air.isCoast() && air.strength() > 0) {
            drift(level, player, random, NEAR);
            drift(level, player, random, FAR);
        }
        //? if <26.1 {
        /*for (int i = 0; i < TRIES; i++) {
            int reach = i % 2 == 0 ? NEAR : FAR;
            pos.set(player.getBlockX() + random.nextInt(reach) - random.nextInt(reach),
                    player.getBlockY() + random.nextInt(reach) - random.nextInt(reach),
                    player.getBlockZ() + random.nextInt(reach) - random.nextInt(reach));
            hang(level, random);
        }
        *///?}
        for (int i = 0; i < LOW_TRIES; i++) {
            pos.set(player.getBlockX() + random.nextInt(2 * AROUND + 1) - AROUND, player.getBlockY() - BELOW + random.nextInt(HEIGHTS),
                    player.getBlockZ() + random.nextInt(2 * AROUND + 1) - AROUND);
            creep(level, player, random);
        }
    }

    /** The biome at the position, or for water that of a land around it. Far out at sea it is more and more often none. */
    @Nullable
    private Holder<Biome> land(ClientLevel level, RandomSource random) {
        Holder<Biome> biome = level.getBiome(pos);
        if (!air.isWater(biome)) {
            return biome;
        }
        int land = air.pick(random);
        return land < 0 ? null : air.biome(land);
    }

    /** The particles of the lands over the water around them, as many as the game has over the land. */
    private void drift(ClientLevel level, LocalPlayer player, RandomSource random, int reach) {
        int land = air.pick(random);
        if (land < 0) {
            return;
        }
        Biome biome = air.biome(land).value();
        //? if >=26.1 {
        List<AmbientParticle> all = biome.getAttributes().applyModifier(EnvironmentAttributes.AMBIENT_PARTICLES, List.of());
        for (int kind = 0; kind < all.size(); kind++) {
            AmbientParticle particle = all.get(kind);
            for (int i = 0; i < GAME_TRIES; i++) {
                if (particle.canSpawn(random)) {
                    drift(level, player, random, reach, particle.particle());
                }
            }
        }
        //?} else {
        /*AmbientParticleSettings particle = biome.getAmbientParticle().orElse(null);
        for (int i = 0; i < GAME_TRIES && particle != null; i++) {
            if (particle.canSpawn(random)) {
                drift(level, player, random, reach, particle.getOptions());
            }
        }
        *///?}
    }

    private void drift(ClientLevel level, LocalPlayer player, RandomSource random, int reach, ParticleOptions particle) {
        pos.set(player.getBlockX() + random.nextInt(reach) - random.nextInt(reach),
                player.getBlockY() + random.nextInt(reach) - random.nextInt(reach),
                player.getBlockZ() + random.nextInt(reach) - random.nextInt(reach));
        if (air.isWater(level.getBiome(pos)) && !level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
            level.addParticle(particle, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0, 0, 0);
        }
    }

    /** Mist right above the ground or water of Morytania, and in the swamp a bubble here and there. */
    private void creep(ClientLevel level, LocalPlayer player, RandomSource random) {
        if (!level.isEmptyBlock(pos)) {
            return;
        }
        BlockState below = level.getBlockState(pos.move(0, -1, 0));
        boolean water = below.is(Blocks.WATER);
        if (!water && !GroundBlocks.isSolid(below)) {
            return;
        }
        Holder<Biome> biome = land(level, random);
        if (biome == null) {
            return;
        }
        boolean swamp = biome.is(GielinorBiome.MORYTANIA_SWAMP.key());
        if (!swamp && !biome.is(GielinorBiome.MORYTANIA_FOREST.key())) {
            return;
        }
        double x = pos.getX() + random.nextDouble();
        double z = pos.getZ() + random.nextDouble();
        if (swamp && water && random.nextInt(3) == 0) {
            level.addParticle(GielinorWorld.SWAMP_BUBBLE.get(), x, pos.getY() + 0.92, z, 0, 0, 0);
        } else if (player.distanceToSqr(x, player.getY(), z) > CLEAR * CLEAR) {
            level.addParticle(GielinorWorld.MIRE_MIST.get(), x, pos.getY() + 1.7 + 0.5 * random.nextDouble(), z, 0, 0, 0);
        }
    }

    //? if <26.1 {
    /*private void hang(ClientLevel level, RandomSource random) {
        Holder<Biome> biome = land(level, random);
        if (biome == null) {
            return;
        }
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
