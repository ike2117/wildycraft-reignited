package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.combat.FishingBaitDrops;
import io.github.ike2117.wildycraft.combat.ProtectionHandler;
import io.github.ike2117.wildycraft.entity.mob.MorytaniaMob;
import io.github.ike2117.wildycraft.registry.ModDamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TaintedEarthBlock extends Block {
    private static final VoxelShape COLLISION = box(0, 0, 0, 16, 15, 16);

    public TaintedEarthBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity
            //? if >=26.1 {
            , net.minecraft.world.entity.InsideBlockEffectApplier effects, boolean intersects
            //?}
    ) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof LivingEntity living)) return;
        if (FishingBaitDrops.isUndead(living)) {
            if (level.getRandom().nextFloat() < 0.05F) living.heal(1.0F);
            living.clearFire();
        } else if (!isLivingMorytaniaMob(living)) {
            ProtectionHandler.onTaintAttack(living);
            //? if >=26.1 {
            living.hurtServer(server, ModDamageTypes.taint(level), 1.0F);
            //?} else {
            /*living.hurt(ModDamageTypes.taint(level), 1.0F);
            *///?}
        }
    }

    /** Wildycraft.isLivingMorytaniaMob: the Morytania creatures that live on Tainted Earth unharmed. */
    public static boolean isLivingMorytaniaMob(LivingEntity living) {
        return living instanceof MorytaniaMob;
    }
}
