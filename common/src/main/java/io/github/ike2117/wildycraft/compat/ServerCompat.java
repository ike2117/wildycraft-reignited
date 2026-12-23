package io.github.ike2117.wildycraft.compat;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=26.1 {
import net.minecraft.server.permissions.Permissions;
//?}
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//? if <1.21 {
/*import net.minecraft.world.entity.MobType;
*///?}
//? if >=26.1 {
import net.minecraft.world.level.gamerules.GameRules;
//?} else {
/*import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
*///?}
import org.jetbrains.annotations.Nullable;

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

    /** The hotbar slot whose item the player holds. */
    public static int selectedSlot(Player player) {
        //? if >=26.1 {
        return player.getInventory().getSelectedSlot();
        //?} else {
        /*return player.getInventory().selected;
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
    public static boolean hurt(Entity target, ServerLevel level, DamageSource source, float amount) {
        //? if >=26.1 {
        return target.hurtServer(level, source, amount);
        //?} else {
        /*return target.hurt(source, amount);
        *///?}
    }

    /** Whether a tamed animal has an owner, even one who is offline or in another dimension. */
    public static boolean hasOwner(OwnableEntity pet) {
        //? if >=26.1 {
        return pet.getOwnerReference() != null;
        //?} else {
        /*return pet.getOwnerUUID() != null;
        *///?}
    }

    /**
     * The damage a weapon's enchantments add to a hit of {@code damage} on this target. Before 1.21, vanilla gives a
     * target that is no living entity (an Ender Dragon part) the bonus against mobs of no special type.
     */
    public static float enchantedDamageBonus(ServerLevel level, ItemStack weapon, Entity target, DamageSource source, float damage) {
        //? if >=1.21 {
        return EnchantmentHelper.modifyDamage(level, weapon, target, source, damage) - damage;
        //?} else {
        /*MobType type = target instanceof LivingEntity living ? living.getMobType() : MobType.UNDEFINED;
        return EnchantmentHelper.getDamageBonus(weapon, type);
        *///?}
    }

    /** What a weapon's enchantments do after a hit landed, such as Fire Aspect. */
    public static void postAttackEffects(ServerLevel level, Player attacker, Entity target, DamageSource source, ItemStack weapon) {
        //? if >=1.21 {
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, weapon);
        //?} else {
        /*EnchantmentHelper.doPostDamageEffects(attacker, target);
        int fireAspect = EnchantmentHelper.getFireAspect(attacker);
        if (fireAspect > 0) {
            target.setSecondsOnFire(fireAspect * 4);
        }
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

    /** Whether an entity type is in a tag. */
    public static boolean typeIs(EntityType<?> type, TagKey<EntityType<?>> tag) {
        return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(tag);
    }

    /** An entity type's id, such as "minecraft:pig". */
    public static String entityId(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }

    /** An id with its namespace spelled out, or null if it is not a valid one. */
    @Nullable
    public static String normalizedId(String id) {
        //? if >=26.1 {
        Identifier parsed = Identifier.tryParse(id);
        //?} else {
        /*ResourceLocation parsed = ResourceLocation.tryParse(id);
        *///?}
        // Minecraft accepts an empty path, as in "" or "minecraft:", but nothing can have one.
        return parsed == null || parsed.getPath().isEmpty() ? null : parsed.toString();
    }

    /** The entity type with this id, or null if the game has none. */
    @Nullable
    public static EntityType<?> entityType(String id) {
        //? if >=26.1 {
        Identifier parsed = Identifier.tryParse(id);
        //?} else {
        /*ResourceLocation parsed = ResourceLocation.tryParse(id);
        *///?}
        return parsed == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(parsed).orElse(null);
    }

    public static float width(EntityDimensions box) {
        //? if >=1.21 {
        return box.width();
        //?} else {
        /*return box.width;
        *///?}
    }

    public static float height(EntityDimensions box) {
        //? if >=1.21 {
        return box.height();
        //?} else {
        /*return box.height;
        *///?}
    }

    /** Whether a command source may change the game, like an operator of level 2. */
    public static boolean isGamemaster(CommandSourceStack source) {
        //? if >=26.1 {
        return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        //?} else {
        /*return source.hasPermission(2);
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
