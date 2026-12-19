package io.github.ike2117.wildycraft.combat;

import io.github.ike2117.wildycraft.item.WildyShieldItem;
import io.github.ike2117.wildycraft.item.WildySwordItem;
import io.github.ike2117.wildycraft.player.WildyExtendedInventory;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModDamageTypes;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.level.storage.LevelData;
//?}
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
//?}
//? if <1.21.2 {
/*import net.minecraft.world.item.SwordItem;
*///?}

/**
 * The worn effects of the Runescape inventory, from 1.7.10 {@code RSArmorEvent.onLivingHurt}. {@link EquipmentCombatHandler}
 * calls them on the server, once per hit, before armor:
 *
 * <ul>
 *     <li>{@link #attackBoost} and {@link #offHandSwordDamage} for an attacking player, summed into the attacker's
 *     damage multiplier like 1.7.10 {@code strboost}.</li>
 *     <li>{@link #defend} for a player being hit: the jewelry, shield and glove defence and the items that act near
 *     death.</li>
 * </ul>
 *
 * Every change to a slot marks the player's state dirty, so the new contents reach the player and those tracking them.
 */
public final class AccessoryCombatHandler {
    private static final int AMULET = WildyExtendedInventory.SLOT_AMULET;
    private static final int OFF_HAND = WildyExtendedInventory.SLOT_SHIELD;
    private static final int GLOVES = WildyExtendedInventory.SLOT_GLOVES;
    private static final int RING = WildyExtendedInventory.SLOT_RING;

    /** The amulets that add to all damage dealt and reduce all damage taken. */
    private static final Map<Supplier<? extends Item>, Double> AMULET_BONUS = Map.of(
            ModItems.AMULET_OF_POWER, 0.12, ModItems.AMULET_OF_GLORY, 0.15, ModItems.AMULET_OF_FURY, 0.18);

    private AccessoryCombatHandler() {
    }

    /**
     * The attacker's bonus from worn jewelry and gloves, added to the other bonuses of the hit.
     *
     * @param projectile whether the hit is a projectile
     * @param magic      whether the hit is magic in the 1.7.10 sense
     */
    public static double attackBoost(Player attacker, LivingEntity target, boolean projectile, boolean magic) {
        WildyPlayerState state = WildyPlayerState.of(attacker);
        ItemStack amulet = state.item(AMULET);
        ItemStack gloves = state.item(GLOVES);
        ItemStack ring = state.item(RING);
        boolean melee = !projectile && !magic;
        double boost = bonus(amulet, AMULET_BONUS);
        if (amulet.is(ModItems.SALVE_AMULET.get()) && FishingBaitDrops.isUndead(target)) {
            boost += 0.50;
        }
        if (gloves.is(ModItems.COMBAT_BRACELET.get())) {
            boost += 0.10;
        }
        if (projectile) {
            // 1.7.10 checked the green vambraces twice and never gave the blue and red ones their bonus; this follows
            // their tooltips.
            boost += when(gloves, ModItems.GREEN_DHIDE_VAMBRACES, 0.05) + when(gloves, ModItems.BLUE_DHIDE_VAMBRACES, 0.06)
                    + when(gloves, ModItems.RED_DHIDE_VAMBRACES, 0.08);
        }
        if (magic) {
            boost += when(gloves, ModItems.DARK_MYSTIC_GLOVES, 0.05) + when(gloves, ModItems.LIGHT_MYSTIC_GLOVES, 0.05)
                    + when(gloves, ModItems.LUNAR_GLOVES, 0.04);
            boost += when(amulet, ModItems.AMULET_OF_MAGIC, 0.20);
            boost += when(ring, ModItems.SEERS_RING, 0.10) + when(ring, ModItems.LUNAR_RING, 0.08);
        }
        if (projectile) {
            boost += when(ring, ModItems.RING_OF_RANGING, 0.08) + when(ring, ModItems.ARCHERS_RING, 0.10);
        }
        if (melee) {
            boost += when(amulet, ModItems.AMULET_OF_STRENGTH, 0.20);
            boost += when(ring, ModItems.RING_OF_STRENGTH, 0.08) + when(ring, ModItems.WARRIOR_RING, 0.10)
                    + when(ring, ModItems.BERSERKER_RING, 0.20);
        }
        return boost;
    }

    /**
     * Dual wielding: a sword in the off-hand slot adds a third of its damage to a melee hit, at most a third of the hit,
     * and wears by one point.
     *
     * @return the damage to add before the attacker's bonus multiplier
     */
    public static float offHandSwordDamage(Player attacker, float amount) {
        WildyPlayerState state = WildyPlayerState.of(attacker);
        ItemStack sword = state.item(OFF_HAND);
        if (!isSword(sword)) {
            return 0.0F;
        }
        float extra = Math.min(swordDamage(sword) / 3.0F, amount / 3.0F);
        wear(attacker, state, OFF_HAND, 1, null);
        return extra;
    }

    /**
     * The defender's side for a player: fire resistance of the Anti-Dragon Shield, defence bonuses, item wear and the
     * items that act near death.
     *
     * @return the damage to apply before armor
     */
    public static float defend(Player defender, DamageSource source, float amount) {
        WildyPlayerState state = WildyPlayerState.of(defender);
        double reduction = 0.0;
        if ((source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.IN_FIRE))
                && state.item(OFF_HAND).is(ModItems.ANTI_DRAGON_SHIELD.get())) {
            amount = amount * 0.1F;
        }
        float lethalBurn = 0.0F;
        if (source.is(ModDamageTypes.DRAGONFIRE)) {
            boolean shield = state.item(OFF_HAND).is(ModItems.ANTI_DRAGON_SHIELD.get());
            if (shield) {
                amount = 0.0F;
            }
            lethalBurn = dragonfireBurn(defender, shield, hasFireResistance(defender));
        }

        ItemStack amulet = state.item(AMULET);
        reduction += bonus(amulet, AMULET_BONUS) + when(amulet, ModItems.AMULET_OF_DEFENCE, 0.20);
        if (amulet.is(ModItems.PHOENIX_NECKLACE.get()) && defender.getHealth() <= defender.getMaxHealth() / 5.0F) {
            defender.heal(defender.getMaxHealth() - defender.getHealth());
            amount = 0.0F;
            state.inventory().setItem(AMULET, ItemStack.EMPTY);
            defender.sendSystemMessage(Component.literal("The Pheonix Necklace heals you and is destroyed in the process"));
        }

        ItemStack shield = state.item(OFF_HAND);
        if (shield.getItem() instanceof WildyShieldItem) {
            double shieldReduction = shieldDefence(shield);
            if (shieldReduction * amount > 1.0 && shield.isDamageableItem()) {
                // 1.7.10 capped the wear with (int) shieldReduction * 100, which is always 0; the cap meant here is
                // shieldReduction * 100.
                int wear = Math.min((int) (shieldReduction * amount), (int) (shieldReduction * 100.0));
                wear(defender, state, OFF_HAND, wear, "Your shield broke.");
            }
            reduction += shieldReduction;
        }

        ItemStack gloves = state.item(GLOVES);
        reduction += glovesDefence(gloves);
        if (gloves.is(ModItems.BRACELET_OF_INOCULATION.get()) && source.is(DamageTypes.WITHER)) {
            amount = 0.0F;
            int wear = 0;
            MobEffectInstance wither = defender.getEffect(MobEffects.WITHER);
            if (wither != null) {
                wear = 10 * (wither.getAmplifier() + 1);
                defender.removeEffect(MobEffects.WITHER);
            }
            wear(defender, state, GLOVES, wear, "Your Bracelet of Inoculation has disintegrated.");
        }

        if (state.vengeance() && amount > 0 && !ModDamageTypes.isReflected(source)
                && source.getEntity() instanceof LivingEntity attacker) {
            state.setVengeance(false);
            hurt(attacker, ModDamageTypes.vengeance(defender.level()), Math.max(1F, amount * 0.75F));
            Component message = Component.literal(defender.getName().getString() + ": Taste Vengeance!");
            defender.sendSystemMessage(message);
            if (attacker instanceof Player player && player != defender) player.sendSystemMessage(message);
            for (Player nearby : defender.level().getEntitiesOfClass(Player.class, defender.getBoundingBox().inflate(8))) {
                if (nearby != defender && nearby != attacker) nearby.sendSystemMessage(message);
            }
        }
        if (state.item(RING).is(ModItems.RING_OF_RECOIL.get()) && source.getEntity() instanceof LivingEntity attacker
                && !ModDamageTypes.isReflected(source) && amount > 0.0F) {
            recoil(defender, state, attacker, amount);
        }
        ItemStack ring = state.item(RING);
        if (ring.is(ModItems.RING_OF_LIFE.get())) {
            if (defender instanceof ServerPlayer player && player.getHealth() <= player.getMaxHealth() / 10.0F
                    && teleportToRespawn(player)) {
                amount = 0.0F;
                state.inventory().setItem(RING, ItemStack.EMPTY);
                player.sendSystemMessage(Component.literal("The Ring of Life saves you and is destroyed in the process"));
            }
        } else if (ring.is(ModItems.BERSERKER_RING.get())) {
            amount = amount * 1.25F;
        } else {
            reduction += when(ring, ModItems.RING_OF_STONE, 0.15) + when(ring, ModItems.WARRIOR_RING, 0.05)
                    + when(ring, ModItems.SEERS_RING, 0.05) + when(ring, ModItems.ARCHERS_RING, 0.05);
        }
        return Math.max(0.0F, (float) (amount * (1.0 - Math.min(reduction, 1.0)))) + lethalBurn;
    }

    /**
     * The burns of dragonfire on a player ({@code RSArmorEvent}), taken straight from health on top of the hit: none
     * with both an Anti-Dragon Shield and Fire Resistance; otherwise one of four burns, the heavier ones less likely with
     * Fire Resistance and only the lightest with the shield alone.
     *
     * @return the part of the burn that would kill, for the hit to deal instead, so the death is a dragonfire death
     */
    static float dragonfireBurn(Player defender, boolean shield, boolean potion) {
        if (shield && potion) {
            return 0.0F;
        }
        int roll = shield ? 0 : defender.getRandom().nextInt(potion ? 5 : 8);
        float health = defender.getHealth();
        float burn;
        String message;
        if (roll == 7) {
            burn = 2.0F * health / 3.0F;
            message = "You are horribly burned by the dragonfire";
        } else if (roll > 3) {
            burn = 6.0F;
            message = null;
        } else if (roll > 1) {
            burn = 2.0F;
            message = "You manage to resist some of the dragonfire";
        } else {
            burn = 1.0F;
            message = "You manage to resist most of the dragonfire";
        }
        if (message != null) {
            defender.sendSystemMessage(Component.literal(message));
        }
        if (health - burn > 0.0F) {
            defender.setHealth(health - burn);
            return 0.0F;
        }
        return burn;
    }

    private static boolean hasFireResistance(Player player) {
        return player.hasEffect(MobEffects.FIRE_RESISTANCE);
    }

    /** The defence of a worn square shield, from its tooltip. */
    public static double shieldDefence(ItemStack shield) {
        return when(shield, ModItems.RUNE_SHIELD, 0.33) + when(shield, ModItems.DIAMOND_SHIELD, 0.25)
                + when(shield, ModItems.ADAMANT_SHIELD, 0.20) + when(shield, ModItems.MITHRIL_SHIELD, 0.15)
                + when(shield, ModItems.IRON_SHIELD, 0.10) + when(shield, ModItems.WOODEN_SHIELD, 0.05)
                // 1.7.10 left the Anti-Dragon Shield out of the defence; this follows its tooltip.
                + when(shield, ModItems.ANTI_DRAGON_SHIELD, 0.05);
    }

    /** The defence of worn gloves or vambraces, from their tooltips. */
    public static double glovesDefence(ItemStack gloves) {
        return when(gloves, ModItems.RUNE_GLOVES, 0.08) + when(gloves, ModItems.DIAMOND_GLOVES, 0.06)
                + when(gloves, ModItems.LUNAR_GLOVES, 0.05) + when(gloves, ModItems.RED_DHIDE_VAMBRACES, 0.05)
                + when(gloves, ModItems.ADAMANT_GLOVES, 0.04)
                // 1.7.10 left the blue vambraces out of the defence; this follows their tooltip.
                + when(gloves, ModItems.BLUE_DHIDE_VAMBRACES, 0.04)
                + when(gloves, ModItems.MITHRIL_GLOVES, 0.03) + when(gloves, ModItems.GREEN_DHIDE_VAMBRACES, 0.03)
                + when(gloves, ModItems.DARK_MYSTIC_GLOVES, 0.03) + when(gloves, ModItems.LIGHT_MYSTIC_GLOVES, 0.03)
                + when(gloves, ModItems.IRON_GLOVES, 0.02);
    }

    /** Whether the off-hand slot holds a sword that dual wields. */
    public static boolean isSword(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        //? if >=1.21.2 {
        return stack.is(ItemTags.SWORDS) || stack.getItem() instanceof WildySwordItem;
        //?} else {
        /*return stack.is(ItemTags.SWORDS) || stack.getItem() instanceof SwordItem;
        *///?}
    }

    /**
     * The damage of a sword held in the main hand: its attack damage modifiers plus the player's base damage of 1. This
     * is the 1.7.10 material damage plus 4, so 7 for a diamond sword.
     */
    public static float swordDamage(ItemStack sword) {
        double[] damage = {1.0};
        //? if >=1.20.5 {
        sword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).forEach(EquipmentSlot.MAINHAND,
                (attribute, modifier) -> {
                    if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                        damage[0] += modifier.amount();
                    }
                });
        //?} else {
        /*for (AttributeModifier modifier : sword.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                damage[0] += modifier.getAmount();
            }
        }
        *///?}
        return (float) damage[0];
    }

    /**
     * 1.7.10 reflected the damage twice, once before and once after checking the ring's wear; it is reflected once here.
     * A ring that has not enough durability left reflects what it has left and disintegrates.
     */
    private static void recoil(Player defender, WildyPlayerState state, LivingEntity attacker, float amount) {
        ItemStack ring = state.item(RING);
        float recoil = Math.max(1.0F, amount / 10.0F);
        int remaining = ring.getMaxDamage() - ring.getDamageValue();
        if ((int) recoil >= remaining) {
            hurt(attacker, ModDamageTypes.recoil(attacker.level()), Math.max(1.0F, remaining));
            state.inventory().setItem(RING, ItemStack.EMPTY);
            defender.sendSystemMessage(Component.literal("Your Ring of Recoil has disintegrated."));
        } else {
            hurt(attacker, ModDamageTypes.recoil(attacker.level()), recoil);
            ring.setDamageValue(ring.getDamageValue() + (int) recoil);
            state.markDirty();
        }
    }

    /**
     * Ring of Life: moves the player to their bed or respawn anchor, in another dimension too. A player without one set
     * is not saved, as 1.7.10 only teleported to a bed.
     */
    private static boolean teleportToRespawn(ServerPlayer player) {
        //? if >=26.1 {
        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config == null) {
            return false;
        }
        LevelData.RespawnData data = config.respawnData();
        ResourceKey<Level> dimension = data.dimension();
        BlockPos pos = data.pos();
        //?} else {
        /*BlockPos pos = player.getRespawnPosition();
        if (pos == null) {
            return false;
        }
        ResourceKey<Level> dimension = player.getRespawnDimension();
        *///?}
        ServerLevel level = player.level().getServer().getLevel(dimension);
        if (level == null) {
            return false;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (level == player.level()) {
            player.teleportTo(x, y, z);
        } else {
            // Changing dimension replaces the player entity, which must not happen in the middle of its damage.
            level.getServer().execute(() -> {
                if (player.isAlive() && !player.isRemoved()) {
                    teleport(player, level, x, y, z);
                }
            });
        }
        return true;
    }

    private static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        //? if >=26.1 {
        player.teleportTo(level, x, y, z, java.util.Set.of(), player.getYRot(), player.getXRot(), true);
        //?} else {
        /*player.teleportTo(level, x, y, z, player.getYRot(), player.getXRot());
        *///?}
    }

    /**
     * Wears the item in {@code slot} by {@code amount}, emptying the slot instead when the wear would pass its max
     * damage, like 1.7.10 did before {@code damageItem}. Items without durability do not wear.
     *
     * @param brokenMessage the chat message when it breaks, or null for none
     */
    private static void wear(Player player, WildyPlayerState state, int slot, int amount, String brokenMessage) {
        ItemStack stack = state.item(slot);
        if (!stack.isDamageableItem()) {
            return;
        }
        if (stack.getDamageValue() + amount >= stack.getMaxDamage()) {
            state.inventory().setItem(slot, ItemStack.EMPTY);
            if (brokenMessage != null) {
                player.sendSystemMessage(Component.literal(brokenMessage));
            }
        } else if (amount > 0) {
            stack.setDamageValue(stack.getDamageValue() + amount);
            state.markDirty();
        }
    }

    private static void hurt(LivingEntity entity, DamageSource source, float amount) {
        //? if >=1.21.2 {
        if (entity.level() instanceof ServerLevel level) {
            entity.hurtServer(level, source, amount);
        }
        //?} else {
        /*entity.hurt(source, amount);
        *///?}
    }

    private static double bonus(ItemStack stack, Map<Supplier<? extends Item>, Double> bonuses) {
        for (Map.Entry<Supplier<? extends Item>, Double> entry : bonuses.entrySet()) {
            if (stack.is(entry.getKey().get())) {
                return entry.getValue();
            }
        }
        return 0.0;
    }

    private static double when(ItemStack stack, Supplier<? extends Item> item, double bonus) {
        return stack.is(item.get()) ? bonus : 0.0;
    }
}
