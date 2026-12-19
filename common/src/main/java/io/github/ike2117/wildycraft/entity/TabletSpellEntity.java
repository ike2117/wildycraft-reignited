package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.item.LunarTabletType;
import io.github.ike2117.wildycraft.item.LunarTabletItem;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public final class TabletSpellEntity extends LunarProjectile {
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(TabletSpellEntity.class, EntityDataSerializers.INT);

    public TabletSpellEntity(EntityType<? extends TabletSpellEntity> type, Level level) {
        super(type, level);
    }

    //? if >=1.20.5 {
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TYPE, 0);
    }
    //?} else {
    /*@Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(TYPE, 0);
    }
    *///?}

    public void setTablet(LunarTabletType type) {
        setItem(new ItemStack(type.item()));
        entityData.set(TYPE, type.ordinal());
    }

    @Override
    protected Item getDefaultItem() {
        return LunarTabletType.values()[entityData == null ? 0 : entityData.get(TYPE)].item();
    }

    private LunarTabletType tablet() {
        // Vanilla saves the projectile stack when the chunk unloads.
        return getItem().getItem() instanceof LunarTabletItem item ? item.type : LunarTabletType.CURE_OTHER;
    }

    private static void cure(LivingEntity target) {
        target.removeEffect(MobEffects.POISON);
        ModEffects.SUPER_POISON.removeFrom(target);
    }

    private static float transfer(Player caster) {
        float heal = caster.getHealth() * 0.75F;
        if (!caster.isCreative()) caster.setHealth(caster.getHealth() - heal);
        return heal;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide()) return;
        switch (tablet()) {
            case CURE_OTHER -> {
                if (hit.getEntity() instanceof LivingEntity target) cure(target);
            }
            case HEAL_OTHER -> {
                if (hit.getEntity() instanceof LivingEntity target && getOwner() instanceof Player caster) {
                    target.heal(transfer(caster) * 1.3F);
                }
            }
            case VENGEANCE_OTHER -> {
                if (hit.getEntity() instanceof Player target && getOwner() instanceof Player caster) {
                    WildyPlayerState.of(target).setVengeance(true);
                    WildyPlayerState.of(caster).setVengeanceCooldown(300);
                }
            }
            default -> { return; }
        }
        finish();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        if (getOwner() instanceof Player caster) {
            var state = WildyPlayerState.of(caster);
            switch (tablet()) {
                case CURE_ME -> cure(caster);
                case CURE_GROUP -> {
                    for (var target : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3))) {
                        cure(target);
                        server.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getEyeY(), target.getZ(), 8, .3, .3, .3, 0);
                    }
                }
                case FERTILE_SOIL, INSTANT_FARM -> farm(server, hit.getBlockPos(), tablet() == LunarTabletType.FERTILE_SOIL);
                case DISRUPTION_SHIELD -> {
                    state.setDisruptionShield(true);
                    state.setDisruptionCooldown(300);
                }
                case VENGEANCE -> {
                    state.setVengeance(true);
                    state.setVengeanceCooldown(300);
                }
                case VENGEANCE_GROUP -> {
                    state.setVengeanceCooldown(300);
                    for (var target : server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(4))) {
                        WildyPlayerState.of(target).setVengeance(true);
                        server.sendParticles(ParticleTypes.ANGRY_VILLAGER, target.getX(), target.getEyeY(), target.getZ(), 8, .3, .3, .3, 0);
                    }
                }
                case HEAL_GROUP -> {
                    var targets = server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(4), p -> p != caster);
                    if (!targets.isEmpty()) {
                        float heal = transfer(caster) / targets.size() * 1.3F;
                        targets.forEach(p -> p.heal(heal));
                    }
                }
            }
        }
        server.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 8, .2, .2, .2, .1);
        server.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY(), getZ(), 8, .2, .2, .2, .1);
        finish();
    }

    private void finish() {
        //? if >=26.1 {
        playSound(SoundEvents.ITEM_BREAK.value(), 1, 1);
        //?} else {
        /*playSound(SoundEvents.ITEM_BREAK, 1, 1);
        *///?}
        discard();
    }

    private void farm(ServerLevel server, BlockPos center, boolean till) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            var state = server.getBlockState(pos);
            if (till) {
                if (!server.isEmptyBlock(pos.above())) continue;
                if (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK)) {
                    server.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
                } else if (state.is(ModBlocks.GIELINOR_SOIL.get())) {
                    server.setBlockAndUpdate(pos, ModBlocks.GIELINOR_FARMLAND.get().defaultBlockState());
                }
            } else {
                BlockPos target = state.getBlock() instanceof BonemealableBlock ? pos : pos.below();
                var crop = server.getBlockState(target);
                if (!(crop.getBlock() instanceof BonemealableBlock growable)) continue;
                //? if >=1.21 {
                boolean valid = growable.isValidBonemealTarget(server, target, crop);
                //?} else {
                /*boolean valid = growable.isValidBonemealTarget(server, target, crop, false);
                *///?}
                if (valid && growable.isBonemealSuccess(server, random, target, crop)) {
                    growable.performBonemeal(server, random, target.immutable(), crop);
                }
            }
        }
    }
}
