package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class SpiritWolfEntity extends WildyFamiliarEntity {
    public SpiritWolfEntity(EntityType<? extends SpiritWolfEntity> type, Level level) {
        super(type, level, ModItems.HOWL_SCROLL, 10, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(80, 12);
    }

    @Override
    protected boolean feed(ItemStack stack) {
        return stack.is(Items.BEEF) || stack.is(Items.COOKED_BEEF) || stack.is(Items.CHICKEN)
                || stack.is(Items.COOKED_CHICKEN) || stack.is(Items.PORKCHOP) || stack.is(Items.COOKED_PORKCHOP)
                || stack.is(Items.ROTTEN_FLESH);
    }

    @Override
    protected boolean cast(ServerLevel level, Player owner) {
        //? if >=26.1 {
        playSound(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                net.minecraft.resources.Identifier.withDefaultNamespace("entity.wolf.howl")), 1, 1);
        //?} else {
        /*playSound(net.minecraft.sounds.SoundEvents.WOLF_HOWL, 1, 1);
        *///?}
        for (var mob : level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, getBoundingBox().inflate(6))) {
            //? if >=1.21.2 {
            mob.hurtServer(level, damageSources().mobAttack(this), 2);
            //?} else {
            /*mob.hurt(damageSources().mobAttack(this), 2);
            *///?}
            var away = mob.position().subtract(position()).normalize().scale(8).add(mob.position());
            mob.getNavigation().moveTo(away.x, away.y, away.z, 1.2);
        }
        return true;
    }
}
