package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.block.EncounterData;
import io.github.ike2117.wildycraft.combat.FishingBaitDrops;
import io.github.ike2117.wildycraft.entity.mob.*;
import io.github.ike2117.wildycraft.item.MonsterExamineBookItem;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class MonsterExamineSpellEntity extends LunarProjectile {
    public MonsterExamineSpellEntity(EntityType<? extends MonsterExamineSpellEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.MONSTER_EXAMINE_BOOK.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        if (hit instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity target
                && !(target instanceof Player) && getOwner() instanceof Player player) {
            var stack = player.getMainHandItem();
            if (!stack.is(getDefaultItem())) stack = player.getOffhandItem();
            if (stack.is(getDefaultItem())) MonsterExamineBookItem.record(stack, EncounterData.typeId(target), stats(target));
        }
        server.sendParticles(ParticleTypes.ITEM_SNOWBALL, getX(), getY(), getZ(), 8, .1, .1, .1, .1);
        discard();
    }

    private static String stats(LivingEntity target) {
        var damage = target.getAttribute(Attributes.ATTACK_DAMAGE);
        boolean ranged = target instanceof RangedAttackMob || target instanceof Ghast || target instanceof Blaze
                || target instanceof RSGhastEntity;
        return target.getType().getDescription().getString()
                + "\nMax Health: " + (int) target.getAttributeBaseValue(Attributes.MAX_HEALTH)
                + "\nBase Damage: " + (damage == null ? "N/A" : damage.getBaseValue())
                + "\nArmor: " + target.getArmorValue()
                + "\nSpeed: " + new java.text.DecimalFormat("0.00##").format(target.getAttributeBaseValue(Attributes.MOVEMENT_SPEED))
                + "\nUses range/magic? " + (ranged ? "Y" : "N")
                + "\nType: " + category(target);
    }

    private static String category(LivingEntity target) {
        if (FishingBaitDrops.isUndead(target)) return "Undead";
        //? if >=1.20.5 {
        if (target.getType().builtInRegistryHolder().is(net.minecraft.tags.EntityTypeTags.ARTHROPOD)) return "Arthopod";
        //?} else {
        /*if (target.getMobType() == net.minecraft.world.entity.MobType.ARTHROPOD) return "Arthopod";
        *///?}
        if (target instanceof WildyDemon) return "Demon";
        return target instanceof WildyFamiliar ? "Familiar" : "N/A";
    }
}
