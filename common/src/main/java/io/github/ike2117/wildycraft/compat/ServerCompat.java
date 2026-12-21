package io.github.ike2117.wildycraft.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=26.1 {
import net.minecraft.world.level.gamerules.GameRules;
//?} else {
/*import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
*///?}

/**
 * Server-side calls whose vanilla name or signature changed between the supported Minecraft versions. Each helper is
 * a thin pass-through, so callers read the same on every version.
 */
public final class ServerCompat {
    private ServerCompat() {
    }

    /** The level a server player is in. */
    public static ServerLevel level(ServerPlayer player) {
        //? if >=26.1 {
        return player.level();
        //?} else {
        /*return player.serverLevel();
        *///?}
    }

    /** Shows a message above the player's hotbar. */
    public static void overlay(ServerPlayer player, Component message) {
        //? if >=26.1 {
        player.sendOverlayMessage(message);
        //?} else {
        /*player.displayClientMessage(message, true);
        *///?}
    }

    /** Damages an entity on the server; true if it took the damage. */
    public static boolean hurt(LivingEntity target, ServerLevel level, DamageSource source, float amount) {
        //? if >=26.1 {
        return target.hurtServer(level, source, amount);
        //?} else {
        /*return target.hurt(source, amount);
        *///?}
    }

    /** Whether the natural regeneration game rule is on. */
    public static boolean naturalRegeneration(ServerLevel level) {
        //? if >=26.1 {
        return level.getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION);
        //?} else {
        /*return level.getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
        *///?}
    }

    /** Whether the mob loot game rule is on. */
    public static boolean mobDrops(ServerLevel level) {
        //? if >=26.1 {
        return level.getGameRules().get(GameRules.MOB_DROPS);
        //?} else {
        /*return level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
        *///?}
    }

    /** Vanilla's "cannot aim a crit" check (blindness before 26.1). */
    public static boolean isMobilityRestricted(Player player) {
        //? if >=26.1 {
        return player.isMobilityRestricted();
        //?} else {
        /*return player.hasEffect(MobEffects.BLINDNESS);
        *///?}
    }

    /** Uses up {@code count} of a stack unless the player is in creative mode. */
    public static void consume(ItemStack stack, int count, Player player) {
        //? if >=1.21 {
        stack.consume(count, player);
        //?} else {
        /*if (!player.getAbilities().instabuild) {
            stack.shrink(count);
        }
        *///?}
    }

    /** Whether an entity's type is in a tag. */
    public static boolean typeIs(LivingEntity entity, TagKey<EntityType<?>> tag) {
        //? if >=26.1 {
        return entity.typeHolder().is(tag);
        //?} else {
        /*return entity.getType().is(tag);
        *///?}
    }

    /** Drops one item at an entity's position. */
    public static void spawnDrop(LivingEntity entity, ServerLevel level, Item item) {
        //? if >=26.1 {
        entity.spawnAtLocation(level, item);
        //?} else {
        /*entity.spawnAtLocation(item);
        *///?}
    }
}
