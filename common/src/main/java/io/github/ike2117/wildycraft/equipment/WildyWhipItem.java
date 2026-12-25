package io.github.ike2117.wildycraft.equipment;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.Whip;
//? if <1.21 {
/*import com.google.common.base.Suppliers;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import io.github.ike2117.wildycraft.equipment.platform.EquipmentPlatform;
import java.nio.charset.StandardCharsets;
*///?}
import java.util.List;
//? if <1.21 {
/*import java.util.UUID;
*///?}
import java.util.function.Consumer;
//? if <1.21 {
/*import java.util.function.Supplier;
*///?}
import net.minecraft.ChatFormatting;
//? if >=1.21 && <26.1 {
/*import net.minecraft.core.BlockPos;
*///?}
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.network.chat.Component;
//? if <26.1 {
/*import net.minecraft.world.entity.EquipmentSlot;
*///?}
//? if >=1.21 {
import net.minecraft.world.entity.EquipmentSlotGroup;
//?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.entity.LivingEntity;
*///?}
//? if <1.21 {
/*import net.minecraft.world.entity.ai.attributes.Attribute;
*///?}
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.entity.player.Player;
*///?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
//? if <1.21 {
/*import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
*///?}
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21 {
import net.minecraft.world.item.component.ItemAttributeModifiers;
//?}
//? if >=26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
//?}
//? if <1.21 {
/*import net.minecraft.world.item.crafting.Ingredient;
*///?}
//? if <26.1 {
/*import net.minecraft.world.level.Level;
*///?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.level.block.state.BlockState;
*///?}
//? if <1.21 {
/*import org.jetbrains.annotations.Nullable;
*///?}

/**
 * A one-handed weapon that reaches further than a sword and strikes one target. As with {@link ScytheOfViturItem}, it is
 * only a sword item on 1.20.1, where the mixins keep the sweep attack and Sweeping Edge off it.
 */
//? if >=1.21 {
public final class WildyWhipItem extends Item {
//?} else {
/*public final class WildyWhipItem extends SwordItem {
*///?}
    /** A player's own attack damage, which the item's modifier adds to. */
    private static final double BASE_DAMAGE = 1.0;
    private static final String REACH_MODIFIER = "whip_reach";

    private final Whip whip;

    //? if >=1.21 {
    public WildyWhipItem(Whip whip, Item.Properties properties) {
        super(weaponProperties(whip, properties));
        this.whip = whip;
    }
    //?}

    /** Whether a stack is a whip of any kind; null and empty stacks are not. */
    public static boolean isWhip(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof WildyWhipItem;
    }

    /** Whether hits with a stack can poison; those with null and empty stacks cannot. */
    public static boolean isPoisonous(ItemStack stack) {
        return isWhip(stack) && stack.getItem() instanceof WildyWhipItem item && item.whip.poisonous();
    }

    //? if >=1.21 {
    private static Item.Properties weaponProperties(Whip whip, Item.Properties properties) {
        Item.Properties weapon = properties.durability(whip.durability()).rarity(Rarity.RARE).fireResistant()
                .attributes(attributes(whip)).component(DataComponents.TOOL, ScytheOfViturItem.bladeTool());
        //? if >=26.1 {
        return weapon.enchantable(whip.enchantability()).component(DataComponents.WEAPON, new Weapon(1));
        //?} else {
        /*return weapon;
        *///?}
    }

    private static ItemAttributeModifiers attributes(Whip whip) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, whip.attackDamage() - BASE_DAMAGE,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, Whip.ATTACK_SPEED_BONUS,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(WildycraftMod.id(REACH_MODIFIER),
                        Whip.REACH_BONUS, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }
    //?}

    //? if >=1.21 && <26.1 {
    /*@Override
    public int getEnchantmentValue() {
        return whip.enchantability();
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
    }
    *///?}

    //? if >=26.1 {
    @Override
    @SuppressWarnings("deprecation") // The vanilla tooltip hook; Item#appendHoverText is the only per-item entry point.
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> builder, TooltipFlag flag) {
        tooltip(builder);
    }
    //?} elif >=1.21 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?}

    private void tooltip(Consumer<Component> builder) {
        if (whip.poisonous()) {
            builder.accept(Component.translatable("item.wildycraft.abyssal_tentacle.tooltip.poison",
                    Math.round(WhipPoison.CHANCE * 100.0F), WhipPoison.DURATION_TICKS / 20).withStyle(ChatFormatting.GOLD));
        }
    }

    //? if <1.21 {
    /*/^* Built when first asked for: Forge registers items before its reach attribute. ^/
    private final Supplier<Multimap<Attribute, AttributeModifier>> modifiers = Suppliers.memoize(this::attributes);

    public WildyWhipItem(Whip whip, Item.Properties properties) {
        super(new WhipTier(whip), (int) (whip.attackDamage() - BASE_DAMAGE), Whip.ATTACK_SPEED_BONUS,
                properties.rarity(Rarity.RARE).fireResistant());
        this.whip = whip;
    }

    private Multimap<Attribute, AttributeModifier> attributes() {
        String id = WildycraftMod.MOD_ID + ":" + REACH_MODIFIER;
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", getDamage(),
                        AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                        Whip.ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADDITION),
                EquipmentPlatform.entityReachAttribute(), new AttributeModifier(
                        UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)), "Whip reach", Whip.REACH_BONUS,
                        AttributeModifier.Operation.ADDITION));
    }

    /^* Fractional, which vanilla's constructor cannot take on 1.20.1. ^/
    @Override
    public float getDamage() {
        return (float) (whip.attackDamage() - BASE_DAMAGE);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers.get() : ImmutableMultimap.of();
    }

    /^* Netherite's speed and level; the item itself carries all of the attack damage. ^/
    private record WhipTier(Whip whip) implements Tier {
        @Override
        public int getUses() {
            return whip.durability();
        }

        @Override
        public float getSpeed() {
            return 9.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 0.0F;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return whip.enchantability();
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }
    }
    *///?}
}
